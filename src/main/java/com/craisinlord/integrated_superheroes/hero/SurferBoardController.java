package com.craisinlord.integrated_superheroes.hero;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.villain.VillainWorld;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SurferBoardController {
    static final ResourceLocation FLIGHT_ID = ResourceLocation.fromNamespaceAndPath(IntegratedSuperheroes.MODID, "silver_surfer_board");
    private static final float DEFAULT_FLY_SPEED = 0.05F;
    private static final int BOARD_COLOR = 0xE6EEF8;
    private static final double LONG_RIDE = 300.0D;
    private static final double TELEPORT_JUMP = 8.0D;
    private static final double ALLOWANCE_DECAY = 0.93D;
    private static final Map<UUID, Ride> RIDES = ServerState.map(new HashMap<>());
    private static final Map<UUID, Long> GRACE = ServerState.map(new HashMap<>());
    private static final Map<UUID, Integer> GEARS = ServerState.map(new HashMap<>());

    private SurferBoardController() {
    }

    private static final class Ride {
        ResourceKey<Level> level;
        Vec3 last;
        int overspeed;
        double airDistance;
        boolean longRideAwarded;
        int sentFlags = -1;
        int sentGear = -1;
        double allowance;
        double speed;
        boolean boomed;
        final Map<UUID, Long> rammed = new HashMap<>();
    }

    static boolean riding(ServerPlayer player) {
        return RIDES.containsKey(player.getUUID());
    }

    static int gear(ServerPlayer player) {
        Integer gear = GEARS.get(player.getUUID());
        int count = SilverSurferConfig.gearCount();
        return Math.max(1, Math.min(count, gear == null ? SilverSurferConfig.DEFAULT_GEAR.get() : gear));
    }

    static void selectGear(ServerPlayer player, int gear) {
        GEARS.put(player.getUUID(), Math.max(1, Math.min(SilverSurferConfig.gearCount(), gear)));
        Ride ride = RIDES.get(player.getUUID());
        if (ride != null) {
            sync(player, ride, false);
        }
    }

    static double press(ServerPlayer player) {
        if (riding(player)) {
            dismount(player, false);
            return SilverSurferConfig.SUMMON_COOLDOWN.get();
        }
        if (blocked(player)) {
            player.displayClientMessage(Component.literal("§7You can't call your board right now."), true);
            return 0.0D;
        }
        if (blockedDimension(player)) {
            player.displayClientMessage(Component.literal("§7Your board won't answer here."), true);
            return 0.0D;
        }
        Ride ride = new Ride();
        ride.level = player.level().dimension();
        ride.last = player.position();
        ride.allowance = SilverSurferConfig.gearSpeed(gear(player));
        RIDES.put(player.getUUID(), ride);
        GRACE.remove(player.getUUID());
        applyFlight(player, true);
        player.fallDistance = 0.0F;
        HeroAbilities.setActive(player, SilverSurferPower.BOARD, true);
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position();
        SerumKit.ring(level, feet.add(0.0D, 0.1D, 0.0D), SerumKit.glow(player, BOARD_COLOR, 1.0F), 1.1D, 18);
        level.sendParticles(ParticleTypes.END_ROD, feet.x, feet.y + 0.2D, feet.z, 10, 0.5D, 0.05D, 0.5D, 0.02D);
        HeroFx.play(player, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.8F);
        sync(player, ride, true);
        return 0.0D;
    }

    static void tick(ServerPlayer player) {
        Ride ride = RIDES.get(player.getUUID());
        if (ride == null) {
            return;
        }
        if (ride.level != player.level().dimension()) {
            dismount(player, true);
            return;
        }
        if (blocked(player) || blockedDimension(player)) {
            dismount(player, true);
            player.displayClientMessage(Component.literal("§7Your board slips out from under you."), true);
            return;
        }
        applyFlight(player, true);
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.fallDistance = 0.0F;
        if (SilverSurferConfig.RIDING_FIRE_IMMUNITY.get() && player.isOnFire()) {
            player.clearFire();
        }
        Vec3 position = player.position();
        Vec3 moved = ride.last == null ? Vec3.ZERO : position.subtract(ride.last);
        ride.last = position;
        double distance = moved.length();
        int gear = gear(player);
        double gearSpeed = SilverSurferConfig.gearSpeed(gear);
        ride.allowance = Math.max(gearSpeed, ride.allowance * ALLOWANCE_DECAY);
        if (distance < TELEPORT_JUMP) {
            double allowed = ride.allowance * 1.5D + 0.35D;
            ride.overspeed = distance > allowed ? ride.overspeed + 1 : 0;
            if (ride.overspeed >= SilverSurferConfig.OVERSPEED_TICKS.get()) {
                dismount(player, true);
                return;
            }
            ride.speed = ride.speed * 0.5D + distance * 0.5D;
            if (player.onGround()) {
                ride.airDistance = 0.0D;
            } else {
                ride.airDistance += Math.sqrt(moved.x * moved.x + moved.z * moved.z);
                if (!ride.longRideAwarded && ride.airDistance >= LONG_RIDE) {
                    ride.longRideAwarded = true;
                    HeroAdvancements.award(player, "fantastic_four/silver_surfer/long_ride");
                }
            }
            ram(player, ride, moved, gear);
            boom(player, ride, gear);
        }
        sync(player, ride, false);
    }

    private static void ram(ServerPlayer player, Ride ride, Vec3 moved, int gear) {
        int minGear = SilverSurferConfig.RAM_MIN_GEAR.get();
        int count = SilverSurferConfig.gearCount();
        if (gear < minGear || minGear > count) {
            return;
        }
        double low = SilverSurferConfig.gearSpeed(minGear);
        double high = SilverSurferConfig.gearSpeed(count);
        if (ride.speed < low * 0.8D) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        ride.rammed.values().removeIf(until -> until <= now);
        AABB swept = player.getBoundingBox().expandTowards(moved.scale(-1.0D)).inflate(0.4D);
        double share = high > low ? Math.max(0.0D, Math.min(1.0D, (ride.speed - low) / (high - low))) : 1.0D;
        double multiplier = SilverSurferConfig.RAM_MIN_MULTIPLIER.get()
                + (SilverSurferConfig.RAM_MAX_MULTIPLIER.get() - SilverSurferConfig.RAM_MIN_MULTIPLIER.get()) * share;
        float damage = (float) (MarvelBalanceConfig.PHOTON_BLAST_DAMAGE.get() * multiplier);
        Vec3 direction = moved.lengthSqr() < 1.0E-6D ? player.getLookAngle() : moved.normalize();
        double knockback = SilverSurferConfig.RAM_KNOCKBACK.get() * (0.6D + 0.4D * share);
        ServerLevel level = player.serverLevel();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, swept, entity -> KineticBurst.affects(player, entity))) {
            if (ride.rammed.containsKey(target.getUUID())) {
                continue;
            }
            ride.rammed.put(target.getUUID(), now + SilverSurferConfig.RAM_TARGET_COOLDOWN_TICKS.get());
            HeroAbilities.runAsAbilityDamage(() -> target.hurt(player.damageSources().mobAttack(player), damage));
            if (knockback > 0.0D) {
                target.knockback(knockback, -direction.x, -direction.z);
                target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.25D, 0.0D));
                target.hurtMarked = true;
            }
            Vec3 center = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 12, 0.3D, 0.3D, 0.3D, 0.3D);
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 6, 0.2D, 0.2D, 0.2D, 0.08D);
            HeroFx.play(target, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.8F);
        }
    }

    private static void boom(ServerPlayer player, Ride ride, int gear) {
        int count = SilverSurferConfig.gearCount();
        double top = SilverSurferConfig.gearSpeed(count);
        if (gear < count || count < 2 || ride.speed < top * 0.6D) {
            ride.boomed = false;
            return;
        }
        if (ride.boomed || ride.speed < top * 0.9D) {
            return;
        }
        ride.boomed = true;
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position().add(0.0D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        SerumKit.ring(level, center, ParticleTypes.END_ROD, 1.6D, 20);
        SerumKit.ring(level, center, SerumKit.glow(player, BOARD_COLOR, 1.2F), 2.6D, 28);
        HeroFx.play(player, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 0.7F);
    }

    static void dismount(ServerPlayer player, boolean forced) {
        Ride ride = RIDES.remove(player.getUUID());
        if (ride == null) {
            return;
        }
        applyFlight(player, false);
        player.fallDistance = 0.0F;
        HeroAbilities.setActive(player, SilverSurferPower.BOARD, false);
        if (forced) {
            int grace = SilverSurferConfig.LANDING_GRACE_TICKS.get();
            if (grace > 0) {
                GRACE.put(player.getUUID(), player.serverLevel().getGameTime() + grace);
            }
            HeroAbilities.setCooldown(player, SilverSurferPower.BOARD, SilverSurferConfig.FORCED_COOLDOWN.get());
        }
        if (player.isAlive()) {
            ServerLevel level = player.serverLevel();
            Vec3 feet = player.position();
            level.sendParticles(ParticleTypes.END_ROD, feet.x, feet.y + 0.1D, feet.z, 12, 0.5D, 0.05D, 0.5D, 0.04D);
            HeroFx.play(player, SoundEvents.BEACON_DEACTIVATE, 0.6F, 1.8F);
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, SurferBoardPayload.off(player.getId()));
    }

    static void incomingDamage(ServerPlayer player, LivingIncomingDamageEvent event) {
        if (riding(player) && SilverSurferConfig.RIDING_FIRE_IMMUNITY.get() && event.getSource().is(DamageTypeTags.IS_FIRE)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        if (!event.getSource().is(DamageTypeTags.IS_FALL)) {
            return;
        }
        if (riding(player)) {
            event.setCanceled(true);
            return;
        }
        Long until = GRACE.remove(player.getUUID());
        if (until != null && player.serverLevel().getGameTime() <= until) {
            event.setCanceled(true);
        }
    }

    static void clear(ServerPlayer player) {
        dismount(player, false);
        GRACE.remove(player.getUUID());
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null && flight.hasModifier(FLIGHT_ID)) {
            applyFlight(player, false);
        }
    }

    static void logout(ServerPlayer player) {
        RIDES.remove(player.getUUID());
        GRACE.remove(player.getUUID());
        GEARS.remove(player.getUUID());
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null) {
            flight.removeModifier(FLIGHT_ID);
        }
    }

    static void sendTo(ServerPlayer surfer, ServerPlayer viewer) {
        if (riding(surfer)) {
            PacketDistributor.sendToPlayer(viewer, payload(surfer));
        }
    }

    static void forget(ServerPlayer surfer, ServerPlayer viewer) {
        PacketDistributor.sendToPlayer(viewer, SurferBoardPayload.off(surfer.getId()));
    }

    private static int flags(ServerPlayer player) {
        int flags = SurferBoardPayload.RIDING;
        if (HeroToggles.isOn(player, SilverSurferPower.PRECISION)) {
            flags |= SurferBoardPayload.PRECISION;
        }
        if (HeroToggles.isOn(player, SilverSurferPower.TRAIL)) {
            flags |= SurferBoardPayload.TRAIL;
        }
        return flags;
    }

    private static SurferBoardPayload payload(ServerPlayer player) {
        int flags = flags(player);
        boolean precision = (flags & SurferBoardPayload.PRECISION) != 0;
        int gear = gear(player);
        double speed = SilverSurferConfig.gearSpeed(gear);
        double acceleration = speed / (SilverSurferConfig.SECONDS_TO_TOP_SPEED.get() * 20.0D);
        double turn = precision ? SilverSurferConfig.PRECISION_TURN_DEGREES.get() : SilverSurferConfig.CRUISE_TURN_DEGREES.get();
        return new SurferBoardPayload(player.getId(), flags, (float) speed, (float) acceleration, (float) turn,
                SurferBoardPayload.gearInfo(gear, SilverSurferConfig.gearCount()));
    }

    private static void sync(ServerPlayer player, Ride ride, boolean force) {
        int flags = flags(player);
        int gear = gear(player);
        if (force || flags != ride.sentFlags || gear != ride.sentGear || player.tickCount % 200 == 0) {
            ride.sentFlags = flags;
            ride.sentGear = gear;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload(player));
        }
    }

    private static boolean blocked(ServerPlayer player) {
        return !player.isAlive() || player.isPassenger() || player.isSpectator() || player.isFallFlying() || player.isSleeping()
                || HealingFactor.isDowned(player) || VillainWorld.suppressed(player);
    }

    private static boolean blockedDimension(ServerPlayer player) {
        return SilverSurferConfig.BLOCKED_DIMENSIONS.get().contains(player.level().dimension().location().toString());
    }

    private static boolean otherFlight(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            return true;
        }
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) {
            return player.getAbilities().mayfly;
        }
        return flight.getValue() - (flight.hasModifier(FLIGHT_ID) ? 1.0D : 0.0D) > 0.0D;
    }

    private static void applyFlight(ServerPlayer player, boolean enabled) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) {
            return;
        }
        if (enabled) {
            if (!flight.hasModifier(FLIGHT_ID)) {
                flight.addTransientModifier(new AttributeModifier(FLIGHT_ID, 1.0D, AttributeModifier.Operation.ADD_VALUE));
            }
            return;
        }
        if (!flight.hasModifier(FLIGHT_ID)) {
            return;
        }
        flight.removeModifier(FLIGHT_ID);
        if (!otherFlight(player)) {
            player.getAbilities().flying = false;
            player.getAbilities().setFlyingSpeed(DEFAULT_FLY_SPEED);
            player.onUpdateAbilities();
        }
    }
}
