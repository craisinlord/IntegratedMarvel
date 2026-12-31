package com.craisinlord.integrated_superheroes.compat.thematic;

import bond.thematic.api.content.ability.state.NumberSpec;
import bond.thematic.api.content.action.ActionContext;
import bond.thematic.api.content.action.Actions;
import bond.thematic.api.content.action.ContentAction;
import bond.thematic.api.util.AbilityUtils;
import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.gauntlet.GauntletFx;
import com.craisinlord.integrated_superheroes.hero.HeroAbilities;
import com.craisinlord.integrated_superheroes.hero.HeroFx;
import com.craisinlord.integrated_superheroes.hero.HeroTeleportSafety;
import com.craisinlord.integrated_superheroes.suit.SuitMissileEntity;
import com.craisinlord.integrated_superheroes.suit.SuitTargeting;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.tintankgames.marvel.core.particles.EmissiveDustParticleOptions;
import org.joml.Vector3f;

public final class DoomActions {
    private static final TagKey<Item> SUITS = TagKey.create(Registries.ITEM, IntegratedSuperheroes.id("thematic_skin/dr_doom"));
    private static final String GATE = "integrated_superheroes:doom_";
    private static final String REPAIR_AT = GATE + "repair_at";
    private static final String BEAM_FLAG = "doom_plasma";
    private static final List<String> SPELLS = List.of("volley", "cage", "aegis");
    private static final int GREEN_RGB = 0x3DFF5A;
    private static final int GREEN_ARGB = 0xFF3DFF5A;
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.15F, 1.0F, 0.25F), 1.2F);
    private static final EmissiveDustParticleOptions GLOW = new EmissiveDustParticleOptions(GREEN_RGB, 1.0F);
    private static final EmissiveDustParticleOptions SPARK = new EmissiveDustParticleOptions(GREEN_RGB, 0.45F);
    private static final HeroTeleportSafety.Policy BLINK = new HeroTeleportSafety.Policy(24, 2, 2, true, true, 1.5, 0);
    private static final float PUNCH_DAMAGE = 40;
    private static final float PUNCH_ARC_SHARE = 0.5F;
    private static final double PUNCH_ARC_RANGE = 4;
    private static final double DIVE_SPEED = 2.4;
    private static final double DIVE_RADIUS = 4;
    private static final int DIVE_TICKS = 60;
    private static final int DIVE_GRACE = 8;
    private static final int DIVE_COOLDOWN = 60;
    private static final Map<UUID, Systems> SYSTEMS = new HashMap<>();
    private static boolean registered;

    private record Gauntlet(float bolt, int boltEvery, double boltSplash, float beam, double beamRange, int beamCharge, int beamCooldown,
                            int sigilTicks, float sigilDamage, double sigilRadius) {
    }

    private record Held(LivingEntity victim, Vec3 anchor, boolean heavy, long until) {
    }

    private static final class Systems {
        ResourceKey<Level> dimension;
        Gauntlet firing;
        int charge;
        Vec3 sigil;
        long sigilUntil;
        float sigilDamage;
        double sigilRadius;
        double sigilBonus = 1.5;
        final List<Held> caged = new ArrayList<>();
        float cageDamage;
        int cageEvery;
        long wardUntil;
        float shield;
        float projectileCost;
        long wardCooldown;
        float burstDamage;
        double burstRadius;
        long ascendantUntil;
        float stormDamage;
        double stormRadius;
        int stormTargets;
        double beamMultiplier;
        long ascendantCooldown;
        long fastUntil;
        double diveFrom;
        long diveUntil;
        long noFallUntil;
        float punch;
        UUID punched;
    }

    private DoomActions() {
    }

    static void register() {
        if (registered) {
            return;
        }
        registered = true;
        action("doom_gauntlet", DoomActions::gauntlet);
        action("doom_gauntlet_stop", json -> context -> {
            Systems systems = existing(context);
            if (systems != null) {
                systems.firing = null;
                systems.charge = 0;
            }
        });
        action("doom_cast", DoomActions::cast);
        action("doom_ascendant", DoomActions::ascendant);
        action("doom_end_ascendant", json -> context -> {
            Systems systems = existing(context);
            if (systems != null) {
                endAscendant((ServerPlayer) context.owner(), systems);
            }
        });
        NeoForge.EVENT_BUS.addListener(DoomActions::beforeTick);
        NeoForge.EVENT_BUS.addListener(DoomActions::onTick);
        NeoForge.EVENT_BUS.addListener(DoomActions::onAttack);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, DoomActions::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(DoomActions::onDamageDealt);
        NeoForge.EVENT_BUS.addListener(DoomActions::onLogout);
        NeoForge.EVENT_BUS.addListener(DoomActions::onDimension);
        NeoForge.EVENT_BUS.addListener(DoomActions::onDeath);
        NeoForge.EVENT_BUS.addListener(DoomActions::onClone);
        NeoForge.EVENT_BUS.addListener(DoomActions::onStop);
    }

    private static void action(String name, Function<JsonObject, ContentAction> factory) {
        ResourceLocation id = IntegratedSuperheroes.id(name);
        if (!Actions.TYPES.has(id)) {
            Actions.TYPES.register(id, factory::apply);
        }
    }

    private static double number(ActionContext context, JsonObject json, String key, double fallback) {
        return NumberSpec.parse(json, key, NumberSpec.constant(fallback)).resolve(context.inputs());
    }

    private static int ticks(double seconds) {
        return (int) Math.max(1, Math.round(seconds * 20));
    }

    private static double cooldown(ActionContext context, double fallback) {
        return context.ability() == null ? fallback : context.ability().cooldown(context.owner()) / 20.0;
    }

    private static boolean equipped(ServerPlayer player) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(SUITS) && player.isAlive() && !player.isSpectator() && SuitPieces.complete(player, chest.getItem());
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    private static Systems existing(ActionContext context) {
        return !context.isClient() && context.owner() instanceof ServerPlayer player ? SYSTEMS.get(player.getUUID()) : null;
    }

    private static Systems systems(ServerPlayer player) {
        Systems current = SYSTEMS.get(player.getUUID());
        if (current == null || current.dimension != player.level().dimension()) {
            current = new Systems();
            current.dimension = player.level().dimension();
            SYSTEMS.put(player.getUUID(), current);
        }
        return current;
    }

    private static long readyAt(ServerPlayer player, String move) {
        return player.getPersistentData().getLong(GATE + move);
    }

    private static void readyAt(ServerPlayer player, String move, long time) {
        player.getPersistentData().putLong(GATE + move, time);
    }

    private static boolean ready(ServerPlayer player, String move) {
        long left = readyAt(player, move) - now(player);
        if (left > 0) {
            player.displayClientMessage(Component.translatable("message.integrated_superheroes.doom_recharging",
                    Component.translatable("ability.thematic.doom_" + move), (left + 19) / 20), true);
            return false;
        }
        return true;
    }

    private static void inCombat(ServerPlayer player) {
        readyAt(player, "repair_at", now(player) + 200);
    }

    private static boolean inSigil(ServerPlayer player, Systems systems, LivingEntity target) {
        return systems.sigil != null && systems.sigilUntil > now(player) && target.level() == player.level()
                && target.getBoundingBox().getCenter().distanceToSqr(systems.sigil) <= (systems.sigilRadius + 1) * (systems.sigilRadius + 1);
    }

    private static double spellBonus(ServerPlayer player, LivingEntity target) {
        Systems systems = SYSTEMS.get(player.getUUID());
        return systems != null && inSigil(player, systems, target) ? systems.sigilBonus : 1;
    }

    private static void spell(ServerPlayer player, LivingEntity target, float damage) {
        SuitTargeting.pulse(player, target, (float) (damage * spellBonus(player, target)));
    }

    private static Vec3 hand(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, player.getYRot() + 90) : right.normalize();
        return player.getEyePosition().add(look.scale(0.6)).add(right.scale(0.3)).add(0, -0.25, 0);
    }

    private static Vec3 aim(ServerPlayer player, double range) {
        LivingEntity target = SuitTargeting.crosshair(player, range);
        Vec3 eye = player.getEyePosition();
        if (target != null) {
            return target.getBoundingBox().clip(eye, eye.add(player.getLookAngle().scale(range))).orElse(target.getBoundingBox().getCenter());
        }
        return blockAim(player, range);
    }

    private static Vec3 blockAim(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        HitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    private static ContentAction gauntlet(JsonObject json) {
        return context -> {
            if (context.isClient() || !(context.owner() instanceof ServerPlayer player) || !equipped(player)) {
                return;
            }
            Systems systems = systems(player);
            systems.firing = new Gauntlet((float) number(context, json, "damage", 65),
                    (int) Math.max(1, number(context, json, "bolt_every", 8)),
                    Math.clamp(number(context, json, "bolt_splash", 2.5), 0, 6),
                    (float) number(context, json, "beam_damage", 320),
                    Math.clamp(number(context, json, "range", 48), 1, 64),
                    ticks(number(context, json, "beam_charge", 1.5)),
                    ticks(number(context, json, "beam_cooldown", 6)),
                    ticks(number(context, json, "sigil_duration", 6)),
                    (float) number(context, json, "sigil_damage", 20),
                    Math.clamp(number(context, json, "sigil_radius", 5), 1, 8));
            systems.sigilBonus = Math.clamp(number(context, json, "sigil_bonus", 1.5), 1, 5);
            systems.charge = 0;
            bolt(player, systems);
        };
    }

    private static void tickGauntlet(ServerPlayer player, Systems systems, long time) {
        Gauntlet gauntlet = systems.firing;
        if (readyAt(player, "beam") > time) {
            systems.charge = 0;
            bolt(player, systems);
            return;
        }
        systems.charge++;
        Vec3 hand = hand(player);
        ServerLevel level = player.serverLevel();
        if (systems.charge % 2 == 0) {
            double spread = 0.35 * (1 - systems.charge / (double) gauntlet.beamCharge) + 0.05;
            level.sendParticles(GLOW, hand.x, hand.y, hand.z, 3, spread, spread, spread, 0);
        }
        if (systems.charge % 10 == 5) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.8F, 1 + systems.charge / (float) gauntlet.beamCharge);
        }
        if (systems.charge >= gauntlet.beamCharge) {
            systems.charge = 0;
            readyAt(player, "beam", time + gauntlet.beamCooldown);
            plasma(player, systems, gauntlet);
        }
    }

    private static float overcharge(ServerPlayer player, Systems systems) {
        return systems.ascendantUntil > now(player) ? (float) systems.beamMultiplier : 1;
    }

    private static void bolt(ServerPlayer player, Systems systems) {
        Gauntlet gauntlet = systems.firing;
        long time = now(player);
        if (readyAt(player, "bolt") > time) {
            return;
        }
        readyAt(player, "bolt", time + gauntlet.boltEvery);
        Vec3 hand = hand(player);
        Vec3 aim = aim(player, gauntlet.beamRange).subtract(hand);
        if (aim.dot(player.getLookAngle()) <= 0.2) {
            hand = player.getEyePosition();
            aim = player.getLookAngle();
        }
        SuitMissileEntity.launch(player, SuitMissileEntity.Kind.DOOM_BOLT, hand, aim, gauntlet.bolt * overcharge(player, systems), 1.1F)
                .splash(gauntlet.boltSplash, 0.5F)
                .spawn();
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.8F, 1.7F);
        inCombat(player);
    }

    private static void plasma(ServerPlayer player, Systems systems, Gauntlet gauntlet) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 end = blockAim(player, gauntlet.beamRange);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1.5),
                target -> !ThematicTargets.spared(player, target) && target.getBoundingBox().inflate(0.6).clip(start, end).isPresent());
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
        float damage = gauntlet.beam * overcharge(player, systems);
        Vec3 mark = targets.isEmpty() ? end : targets.getFirst().position();
        for (LivingEntity target : targets.stream().limit(8).toList()) {
            SuitTargeting.pulse(player, target, damage);
            level.sendParticles(GREEN, target.getX(), target.getY(0.5), target.getZ(), 20, 0.4, 0.6, 0.4, 0);
        }
        Vec3 hand = hand(player);
        GauntletFx.line(level, new EmissiveDustParticleOptions(GREEN_RGB, 2.0F), hand, end, Math.min(400, (int) (hand.distanceTo(end) * 6)), 0.06F);
        GauntletFx.line(level, new EmissiveDustParticleOptions(0xE8FFEC, 0.9F), hand, end, Math.min(400, (int) (hand.distanceTo(end) * 6)), 0.0F);
        HeroFx.vfx(level, end, "impact_starburst", GREEN_ARGB, 2.5F);
        AbilityUtils.storeBoolean(player, BEAM_FLAG, true);
        systems.sigil = mark;
        systems.sigilUntil = now(player) + gauntlet.sigilTicks;
        systems.sigilDamage = gauntlet.sigilDamage;
        systems.sigilRadius = gauntlet.sigilRadius;
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, 0.6F);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5F, 1.5F);
        HeroFx.shake(level, player.position(), 8, 0.6F, 6);
        inCombat(player);
    }

    private static String selected(ServerPlayer player) {
        for (String spell : SPELLS) {
            if (AbilityUtils.getBoolean(player, "doom_selected_" + spell)) {
                return spell;
            }
        }
        return SPELLS.getFirst();
    }

    private static ContentAction cast(JsonObject json) {
        return context -> {
            if (context.isClient() || !(context.owner() instanceof ServerPlayer player) || !equipped(player)) {
                return;
            }
            Systems systems = systems(player);
            switch (selected(player)) {
                case "cage" -> cage(context, json, player, systems);
                case "aegis" -> aegis(context, json, player, systems);
                default -> volley(context, json, player);
            }
        };
    }

    private static void volley(ActionContext context, JsonObject json, ServerPlayer player) {
        if (!ready(player, "volley")) {
            return;
        }
        readyAt(player, "volley", now(player) + ticks(number(context, json, "volley_cooldown", 8)));
        int count = (int) Math.clamp(number(context, json, "volley_count", 8), 1, 24);
        float damage = (float) number(context, json, "volley_damage", 45);
        double splash = Math.clamp(number(context, json, "volley_splash", 2), 0, 6);
        List<LivingEntity> targets = SuitTargeting.volley(player, count);
        Vec3 look = player.getLookAngle();
        Vec3 center = player.getEyePosition().add(0, 0.5, 0);
        Vec3 right = Vec3.directionFromRotation(0, player.getYRot() + 90);
        for (int i = 0; i < count; i++) {
            double spread = count == 1 ? 0 : i / (double) (count - 1) - 0.5;
            Vec3 direction = look.add(right.scale(spread * 1.6)).add(0, 0.45 - Math.abs(spread) * 0.5, 0);
            SuitMissileEntity.launch(player, SuitMissileEntity.Kind.DOOM_HEX, center.add(right.scale(spread * 1.8)), direction, damage, 1.4F)
                    .target(targets.isEmpty() ? null : targets.get(i % targets.size()))
                    .splash(splash, 0.5F)
                    .straightFor(3 + player.getRandom().nextInt(4))
                    .damageScale(target -> spellBonus(player, target))
                    .spawn();
        }
        AbilityUtils.triggerAnimation(player, "unleash");
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.8F);
        inCombat(player);
    }

    private static void cage(ActionContext context, JsonObject json, ServerPlayer player, Systems systems) {
        if (!systems.caged.isEmpty()) {
            systems.caged.clear();
            return;
        }
        if (!ready(player, "cage")) {
            return;
        }
        double range = Math.clamp(number(context, json, "cage_range", 20), 1, 32);
        double arc = Math.cos(Math.toRadians(number(context, json, "cage_arc", 35)));
        int limit = (int) Math.clamp(number(context, json, "cage_targets", 4), 1, 12);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        List<LivingEntity> targets = new ArrayList<>(player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                target -> {
                    Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
                    return !ThematicTargets.spared(player, target) && to.lengthSqr() <= range * range && to.normalize().dot(look) >= arc
                            && player.hasLineOfSight(target);
                }));
        if (targets.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.integrated_superheroes.doom_no_target"), true);
            return;
        }
        targets.sort(Comparator.comparingDouble(target -> -target.getBoundingBox().getCenter().subtract(eye).normalize().dot(look)));
        long time = now(player);
        int duration = ticks(number(context, json, "cage_duration", 4));
        int playerDuration = Math.min(duration, ticks(number(context, json, "cage_player_duration", 2)));
        for (LivingEntity target : targets.stream().limit(limit).toList()) {
            boolean heavy = ThematicTargets.boss(target) || !HeroAbilities.canControl(target);
            systems.caged.add(new Held(target, target.position(), heavy, time + (target instanceof Player ? playerDuration : duration)));
        }
        systems.cageDamage = (float) number(context, json, "cage_damage", 20);
        systems.cageEvery = (int) Math.max(1, number(context, json, "cage_every", 5));
        readyAt(player, "cage", time + ticks(number(context, json, "cage_cooldown", 14)));
        AbilityUtils.triggerAnimation(player, "thunderclap");
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7F, 1.5F);
        inCombat(player);
    }

    private static void tickCage(ServerPlayer player, Systems systems, long time) {
        ServerLevel level = player.serverLevel();
        Vec3 hand = hand(player).add(player.getLookAngle().scale(1.2));
        for (Iterator<Held> iterator = systems.caged.iterator(); iterator.hasNext(); ) {
            Held held = iterator.next();
            LivingEntity victim = held.victim;
            if (time >= held.until || !victim.isAlive() || victim.isRemoved() || victim.level() != level || ThematicTargets.spared(player, victim)
                    || victim.distanceToSqr(player) > 40 * 40) {
                iterator.remove();
                continue;
            }
            if (held.heavy) {
                if (player.tickCount % 10 == 0) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, false), player);
                }
            } else {
                Vec3 back = held.anchor.subtract(victim.position());
                victim.setDeltaMovement(back.lengthSqr() > 0.16 ? back.normalize().scale(0.4) : back);
                victim.hurtMarked = true;
                victim.fallDistance = 0;
            }
            if (player.tickCount % 4 == 0) {
                lightning(player, hand, victim.getBoundingBox().getCenter());
            }
        }
        if (player.tickCount % systems.cageEvery == 0) {
            for (Held held : List.copyOf(systems.caged)) {
                spell(player, held.victim, systems.cageDamage);
            }
            inCombat(player);
        }
        if (player.tickCount % 8 == 0 && !systems.caged.isEmpty()) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.PLAYERS, 0.5F, 0.6F);
        }
    }

    private static void lightning(ServerPlayer player, Vec3 from, Vec3 to) {
        int bends = Math.clamp((int) (from.distanceTo(to) / 2.5), 2, 10);
        Vec3 last = from;
        for (int i = 1; i <= bends; i++) {
            Vec3 next = from.lerp(to, i / (double) bends);
            if (i < bends) {
                next = next.add((player.getRandom().nextDouble() - 0.5) * 0.9, (player.getRandom().nextDouble() - 0.5) * 0.9,
                        (player.getRandom().nextDouble() - 0.5) * 0.9);
            }
            GauntletFx.line(player.serverLevel(), SPARK, last, next, Math.max(4, (int) (last.distanceTo(next) * 6)), 0.0F);
            last = next;
        }
    }

    private static void aegis(ActionContext context, JsonObject json, ServerPlayer player, Systems systems) {
        long time = now(player);
        if (systems.wardUntil > time) {
            blink(player, systems);
            return;
        }
        if (!ready(player, "aegis")) {
            return;
        }
        int duration = ticks(number(context, json, "aegis_duration", 8));
        systems.wardCooldown = ticks(number(context, json, "aegis_cooldown", 25));
        systems.wardUntil = time + duration;
        systems.shield = (float) Math.clamp(number(context, json, "shield", 300), 1, 5000);
        systems.projectileCost = (float) Math.max(1, number(context, json, "projectile_cost", 8));
        systems.burstDamage = (float) number(context, json, "burst_damage", 80);
        systems.burstRadius = Math.clamp(number(context, json, "burst_radius", 5), 1, 10);
        readyAt(player, "aegis", systems.wardUntil + systems.wardCooldown);
        player.displayClientMessage(Component.translatable("message.integrated_superheroes.doom_aegis"), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 0.7F);
    }

    private static void blink(ServerPlayer player, Systems systems) {
        Vec3 from = player.position();
        Optional<Vec3> spot = HeroTeleportSafety.canStart(player) ? HeroTeleportSafety.aimed(player, BLINK) : Optional.empty();
        LivingEntity target = SuitTargeting.crosshair(player, BLINK.range());
        if (target != null && spot.isPresent()) {
            Vec3 back = from.subtract(target.position()).multiply(1, 0, 1);
            if (back.lengthSqr() > 4) {
                spot = Optional.of(target.position().add(back.normalize().scale(target.getBbWidth() / 2 + 1.5)));
            }
        }
        if (spot.isEmpty() || !HeroTeleportSafety.move(player, spot.get(), player.getYRot(), player.getXRot(), BLINK)) {
            player.displayClientMessage(Component.translatable("message.integrated_superheroes.doom_blink_failed"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        player.fallDistance = 0;
        Vec3 center = player.position().add(0, 1, 0);
        for (LivingEntity struck : targets(player, center, systems.burstRadius, 12)) {
            spell(player, struck, systems.burstDamage);
            Vec3 push = struck.position().subtract(player.position());
            struck.knockback(0.8, -push.x, -push.z);
        }
        lightning(player, from.add(0, 1, 0), center);
        ring(level, player.position(), systems.burstRadius, 40);
        HeroFx.vfx(level, center, "air_burst_ring", GREEN_ARGB, (float) systems.burstRadius);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 0.7F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1, 1.3F);
        endWard(player, systems);
        inCombat(player);
    }

    private static void endWard(ServerPlayer player, Systems systems) {
        if (systems.wardUntil > 0) {
            readyAt(player, "aegis", now(player) + systems.wardCooldown);
        }
        systems.wardUntil = 0;
        systems.shield = 0;
    }

    private static ContentAction ascendant(JsonObject json) {
        return context -> {
            if (context.isClient() || !(context.owner() instanceof ServerPlayer player) || !equipped(player) || !ready(player, "ascendant")) {
                return;
            }
            Systems systems = systems(player);
            long time = now(player);
            systems.ascendantUntil = time + ticks(number(context, json, "duration", 10));
            systems.ascendantCooldown = ticks(cooldown(context, 90));
            systems.stormDamage = (float) number(context, json, "damage", 80);
            systems.stormRadius = Math.clamp(number(context, json, "range", 20), 1, 32);
            systems.stormTargets = (int) Math.clamp(number(context, json, "max_targets", 12), 1, 24);
            systems.beamMultiplier = Math.clamp(number(context, json, "beam_multiplier", 1.5), 1, 3);
            readyAt(player, "ascendant", systems.ascendantUntil + systems.ascendantCooldown);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1, 0.6F);
            inCombat(player);
        };
    }

    private static void endAscendant(ServerPlayer player, Systems systems) {
        if (systems.ascendantUntil > 0) {
            readyAt(player, "ascendant", now(player) + systems.ascendantCooldown);
        }
        systems.ascendantUntil = 0;
    }

    private static List<LivingEntity> targets(ServerPlayer player, Vec3 center, double radius, int maximum) {
        List<LivingEntity> targets = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), target -> !ThematicTargets.spared(player, target)
                        && target.getBoundingBox().getCenter().distanceToSqr(center) <= radius * radius && reaches(player, center, target));
        targets.sort(Comparator.comparingDouble(target -> target.position().distanceToSqr(center)));
        return targets.stream().limit(maximum).toList();
    }

    private static boolean reaches(ServerPlayer player, Vec3 center, LivingEntity target) {
        return player.level().clip(new ClipContext(center, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static void storm(ServerPlayer player, Systems systems) {
        ServerLevel level = player.serverLevel();
        for (LivingEntity target : targets(player, player.getEyePosition(), systems.stormRadius, systems.stormTargets)) {
            spell(player, target, systems.stormDamage);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false), player);
            Vec3 at = target.getBoundingBox().getCenter();
            lightning(player, at.add(0, 6, 0), at);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.6F, 1.3F);
    }

    private static void ring(ServerLevel level, Vec3 center, double radius, int count) {
        GauntletFx.ring(level, GREEN, center.add(0, 0.1, 0), radius, count);
    }

    private static void intercept(ServerPlayer player, Systems systems) {
        for (Projectile projectile : player.serverLevel().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(2.2))
                .stream().limit(16).toList()) {
            if (systems.shield <= 0) {
                break;
            }
            if (projectile.getOwner() == player || projectile.getOwner() instanceof LivingEntity owner
                    && ThematicTargets.spared(player, owner)
                    || projectile.getDeltaMovement().dot(projectile.position().subtract(player.getBoundingBox().getCenter())) >= 0) {
                continue;
            }
            systems.shield = Math.max(0, systems.shield - systems.projectileCost);
            player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, projectile.getX(), projectile.getY(), projectile.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
            projectile.discard();
            if (systems.shield <= 0) {
                shieldBroken(player);
            }
        }
    }

    private static boolean wantsDive(ServerPlayer player, Systems systems, long time) {
        return systems.fastUntil > time && !player.onGround() && player.isShiftKeyDown() && player.getXRot() > 30 && readyAt(player, "dive") <= time;
    }

    private static void startDive(ServerPlayer player, Systems systems, long time) {
        systems.diveFrom = player.getY();
        systems.diveUntil = time + DIVE_TICKS;
        systems.fastUntil = 0;
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 1, 0.8F);
    }

    private static void tickDive(ServerPlayer player, Systems systems, long time) {
        systems.noFallUntil = time + 40;
        player.fallDistance = 0;
        if (time >= systems.diveUntil || !player.isShiftKeyDown() || player.isInWater() || player.isPassenger()) {
            systems.diveUntil = 0;
            return;
        }
        AbilityUtils.setLaunchLock(player, 10);
        player.stopFallFlying();
        if (player.getAbilities().flying && !player.isCreative()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        Vec3 look = player.getLookAngle();
        Vec3 motion = new Vec3(look.x, Math.min(look.y, -0.4), look.z).normalize().scale(DIVE_SPEED);
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position();
        boolean ground = player.onGround() || level.clip(new ClipContext(feet.add(0, 0.5, 0), feet.add(motion), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS;
        boolean body = !ground && !level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().expandTowards(motion).inflate(0.4),
                target -> !ThematicTargets.spared(player, target)).isEmpty();
        if (ground || body) {
            slam(player, systems, time);
            return;
        }
        player.setDeltaMovement(motion);
        player.hurtMarked = true;
        level.sendParticles(GLOW, feet.x, feet.y + 1, feet.z, 6, 0.3, 0.6, 0.3, 0);
    }

    private static void slam(ServerPlayer player, Systems systems, long time) {
        systems.diveUntil = 0;
        readyAt(player, "dive", time + DIVE_COOLDOWN);
        ServerLevel level = player.serverLevel();
        float damage = (float) Math.clamp(60 + (systems.diveFrom - player.getY()) * 4, 60, 180);
        Vec3 center = player.position().add(0, 0.5, 0);
        for (LivingEntity target : targets(player, center, DIVE_RADIUS, 12)) {
            SuitTargeting.pulse(player, target, damage);
            Vec3 push = target.position().subtract(player.position());
            target.knockback(1, -push.x, -push.z);
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        ring(level, player.position(), DIVE_RADIUS, 32);
        HeroFx.vfx(level, player.position(), "slam_dust_large", 0);
        HeroFx.shake(level, player.position(), 12, 0.8F, 8);
        level.playSound(null, player.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1, 0.8F);
        inCombat(player);
    }

    private static void beforeTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isFallFlying() && equipped(player)) {
            systems(player).fastUntil = now(player) + DIVE_GRACE;
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!equipped(player)) {
            clear(player);
            return;
        }
        long time = now(player);
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 30, 0, false, false));
            player.removeEffect(MobEffects.POISON);
            if (player.tickCount % 40 == 0 && time >= player.getPersistentData().getLong(REPAIR_AT)) {
                player.heal(1);
            }
        }
        Systems systems = SYSTEMS.get(player.getUUID());
        if (systems == null) {
            return;
        }
        if (systems.dimension != player.level().dimension()) {
            clear(player);
            return;
        }
        if (systems.diveUntil <= 0 && wantsDive(player, systems, time)) {
            startDive(player, systems, time);
        }
        if (systems.diveUntil > 0) {
            tickDive(player, systems, time);
        }
        if (AbilityUtils.getBoolean(player, BEAM_FLAG) && readyAt(player, "beam") - time < 112) {
            AbilityUtils.storeBoolean(player, BEAM_FLAG, false);
        }
        if (systems.firing != null) {
            tickGauntlet(player, systems, time);
        }
        if (!systems.caged.isEmpty()) {
            tickCage(player, systems, time);
        }
        tickWard(player, systems, time);
        tickSigil(player, systems, time);
        tickAscendant(player, systems, time);
    }

    private static void tickWard(ServerPlayer player, Systems systems, long time) {
        if (systems.wardUntil <= 0) {
            return;
        }
        if (systems.wardUntil <= time) {
            endWard(player, systems);
            return;
        }
        if (systems.shield <= 0) {
            return;
        }
        if (player.tickCount % 2 == 0) {
            intercept(player, systems);
        }
        if (player.tickCount % 5 == 0) {
            for (double height : new double[]{0.2, 1.0, 1.8}) {
                ring(player.serverLevel(), player.position().add(0, height, 0), height == 1.0 ? 1.4 : 1.0, 16);
            }
        }
    }

    private static void tickSigil(ServerPlayer player, Systems systems, long time) {
        if (systems.sigil == null || systems.sigilUntil <= time || !player.serverLevel().hasChunkAt(BlockPos.containing(systems.sigil))) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            for (LivingEntity target : targets(player, systems.sigil.add(0, 0.6, 0), systems.sigilRadius, 12)) {
                SuitTargeting.pulse(player, target, systems.sigilDamage);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false), player);
            }
        }
        if (player.tickCount % 10 == 0) {
            ring(player.serverLevel(), systems.sigil, systems.sigilRadius, 40);
            ring(player.serverLevel(), systems.sigil, systems.sigilRadius * 0.5, 20);
        }
    }

    private static void tickAscendant(ServerPlayer player, Systems systems, long time) {
        if (systems.ascendantUntil <= 0) {
            return;
        }
        if (systems.ascendantUntil <= time) {
            endAscendant(player, systems);
            return;
        }
        for (String spell : SPELLS) {
            long at = readyAt(player, spell);
            if (at > time && !("aegis".equals(spell) && systems.wardUntil > 0)) {
                readyAt(player, spell, at - 1);
            }
        }
        if ((systems.ascendantUntil - time) % 20 == 0) {
            storm(player, systems);
            inCombat(player);
        }
        MobEffectInstance resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (resistance == null || resistance.getAmplifier() < 1 || resistance.endsWithin(2)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, (int) Math.min(22L, systems.ascendantUntil - time + 2L), 1, false, false));
        }
    }

    private static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getMainHandItem().isEmpty() && equipped(player)) {
            Systems systems = systems(player);
            systems.punch = player.getAttackStrengthScale(0.5F);
            systems.punched = event.getTarget().getUUID();
        }
    }

    private static boolean punch(ServerPlayer player, DamageSource source, LivingEntity target, Systems systems) {
        return systems != null && systems.punch > 0 && target.getUUID().equals(systems.punched) && source.getDirectEntity() == player
                && source.is(DamageTypes.PLAYER_ATTACK) && !HeroAbilities.isAbilityDamage() && player.getMainHandItem().isEmpty();
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && equipped(player) && event.getAmount() > 0) {
            Systems systems = SYSTEMS.get(player.getUUID());
            if (punch(player, event.getSource(), event.getEntity(), systems)) {
                event.setAmount(event.getAmount() + PUNCH_DAMAGE * systems.punch);
            }
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !equipped(player) || event.getAmount() <= 0) {
            return;
        }
        Systems systems = SYSTEMS.get(player.getUUID());
        if (systems != null && systems.noFallUntil > now(player) && event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
            return;
        }
        inCombat(player);
        if (systems == null || systems.dimension != player.level().dimension() || systems.wardUntil <= now(player)
                || systems.shield <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float absorbed = Math.min(systems.shield, event.getAmount());
        systems.shield -= absorbed;
        event.setAmount(event.getAmount() - absorbed);
        if (event.getAmount() <= 0) {
            event.setCanceled(true);
        }
        if (systems.shield <= 0) {
            shieldBroken(player);
        }
    }

    private static void shieldBroken(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.integrated_superheroes.doom_ward_broken"), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.6F);
    }

    private static void onDamageDealt(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !equipped(player) || event.getNewDamage() <= 0) {
            return;
        }
        inCombat(player);
        Systems systems = SYSTEMS.get(player.getUUID());
        if (!punch(player, event.getSource(), event.getEntity(), systems)) {
            return;
        }
        float arc = PUNCH_DAMAGE * PUNCH_ARC_SHARE * systems.punch;
        systems.punch = 0;
        LivingEntity struck = event.getEntity();
        Vec3 at = struck.getBoundingBox().getCenter();
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.3, 0.4, 0.3, 0.1);
        level.sendParticles(GLOW, at.x, at.y, at.z, 6, 0.3, 0.4, 0.3, 0);
        level.playSound(null, struck.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.5F, 1.8F);
        targets(player, at, PUNCH_ARC_RANGE, 2).stream().filter(target -> target != struck).findFirst().ifPresent(next -> {
            lightning(player, at, next.getBoundingBox().getCenter());
            SuitTargeting.pulse(player, next, arc);
        });
    }

    private static void clear(ServerPlayer player) {
        Systems systems = SYSTEMS.remove(player.getUUID());
        if (systems == null) {
            return;
        }
        endWard(player, systems);
        endAscendant(player, systems);
        AbilityUtils.storeBoolean(player, BEAM_FLAG, false);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    private static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    private static void onClone(PlayerEvent.Clone event) {
        for (String move : List.of("bolt", "beam", "volley", "cage", "aegis", "ascendant", "dive", "repair_at")) {
            String key = GATE + move;
            event.getEntity().getPersistentData().putLong(key, event.getOriginal().getPersistentData().getLong(key));
        }
    }

    private static void onStop(ServerStoppedEvent event) {
        SYSTEMS.clear();
    }
}
