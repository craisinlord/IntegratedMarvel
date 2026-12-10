package com.craisinlord.integrated_superheroes.compat.thematic;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.gauntlet.InfinityGauntletStones;
import com.craisinlord.integrated_superheroes.villain.Loadout;
import com.craisinlord.integrated_superheroes.villain.VillainConfig;
import com.craisinlord.integrated_superheroes.villain.VillainFx;
import com.craisinlord.integrated_superheroes.villain.VillainItems;
import com.craisinlord.integrated_superheroes.villain.VillainWorld;
import com.craisinlord.integrated_superheroes.villain.Villains;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class VaderBoss {
    static final String VADER = "thematic:villain_vader";
    static final String TROOPER = "thematic:villain_stormtrooper";
    private static final String KEY = "integrated_superheroes_vader";
    private static final String TROOPER_OF = "integrated_superheroes_vader_trooper_of";
    private static final String NEXT_SHOT = "integrated_superheroes_vader_next_shot";
    private static final String PENDING = "integrated_superheroes_vader_pending";
    private static final String BEATEN = "integrated_superheroes_vader_beaten";
    private static final String COVER = "integrated_superheroes_vader_cover";
    private static final String SABER = "thematic:vader_saber";
    private static final ResourceLocation PARTY_HEALTH = IntegratedSuperheroes.id("vader_party_health");
    private static final Vector3f RED_RGB = new Vector3f(0.9F, 0.05F, 0.05F);
    private static final DustParticleOptions RED = new DustParticleOptions(RED_RGB, 1.2F);
    private static final DustParticleOptions BLADE = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.12F), 0.8F);
    private static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.25F, 0.0F, 0.0F), 1.6F);
    private static final Map<Entity, Fight> FIGHTS = new WeakHashMap<>();
    private static final Set<UUID> ARRIVING = new HashSet<>();

    private VaderBoss() {
    }

    private enum Kind {
        CHOKE, GRIP
    }

    private record Later(long at, Runnable run) {
    }

    private static final class Channel {
        final Kind kind;
        final UUID target;
        final long start;
        final long until;
        final float needed;
        final Vec3 anchor;
        float dealt;

        Channel(Kind kind, UUID target, long start, long until, float needed, Vec3 anchor) {
            this.kind = kind;
            this.target = target;
            this.start = start;
            this.until = until;
            this.needed = needed;
            this.anchor = anchor;
        }
    }

    private static final class Throw {
        final Vec3 from;
        final Vec3 dir;
        long start;
        final Set<UUID> out = new HashSet<>();
        final Set<UUID> back = new HashSet<>();

        Throw(Vec3 from, Vec3 dir, long start) {
            this.from = from;
            this.dir = dir;
            this.start = start;
        }
    }

    private static final class Fight {
        final Mob mob;
        final ArrayDeque<long[]> hits = new ArrayDeque<>();
        final Set<UUID> participants = new HashSet<>();
        final List<Later> later = new ArrayList<>();
        final Map<UUID, Long> chokeImmune = new HashMap<>();
        int phase;
        boolean asc25;
        boolean asc8;
        boolean half;
        boolean scaled;
        boolean started;
        long busyUntil;
        long openUntil;
        long staggerUntil;
        long nextStringAt;
        long nextForceAt;
        long throwReadyAt;
        long pushReadyAt;
        long pullReadyAt;
        long troopsAt;
        int towerTicks;
        int forceStep;
        Channel channel;
        Throw saber;

        Fight(Mob mob) {
            this.mob = mob;
            CompoundTag tag = data(mob);
            phase = tag.getInt("Phase");
            asc25 = tag.getBoolean("Asc25");
            asc8 = tag.getBoolean("Asc8");
            half = tag.getBoolean("Half");
            scaled = tag.getBoolean("Scaled");
            BossKit.readUuids(tag, "Participants", participants);
        }

        void save() {
            CompoundTag tag = data(mob);
            tag.putInt("Phase", phase);
            tag.putBoolean("Asc25", asc25);
            tag.putBoolean("Asc8", asc8);
            tag.putBoolean("Half", half);
            tag.putBoolean("Scaled", scaled);
            BossKit.writeUuids(tag, "Participants", participants);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VaderBoss::onAdvancement);
        NeoForge.EVENT_BUS.addListener(VaderBoss::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(VaderBoss::onProjectileImpact);
    }

    static boolean on() {
        return VillainConfig.SPEC.isLoaded() && VillainConfig.THEMATIC_VILLAINS.get() && VillainConfig.VADER_ENABLED.get();
    }

    public static boolean isVader(Entity entity) {
        return VADER.equals(ThematicVillains.typeId(entity));
    }

    static boolean isVaderType(String type) {
        return VADER.equals(type);
    }

    static boolean isTrooper(Entity entity) {
        return entity.getPersistentData().hasUUID(TROOPER_OF);
    }

    private static CompoundTag data(Entity entity) {
        CompoundTag root = entity.getPersistentData();
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) {
            root.put(KEY, new CompoundTag());
        }
        return root.getCompound(KEY);
    }

    private static Fight fight(Mob mob) {
        return FIGHTS.computeIfAbsent(mob, entity -> new Fight(mob));
    }

    private static float dmg(float amount) {
        return (float) (amount * VillainConfig.VADER_DAMAGE_MULTIPLIER.get());
    }

    private static boolean foe(Mob vader, LivingEntity entity) {
        if (entity == vader || !entity.isAlive() || isVader(entity) || isTrooper(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return entity instanceof Mob mob && mob.getTarget() != null && (mob.getTarget() == vader || isTrooper(mob.getTarget()));
    }

    private static List<LivingEntity> foes(ServerLevel level, Mob vader, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                entity -> foe(vader, entity) && entity.position().distanceToSqr(at) <= radius * radius);
    }

    private static List<Mob> troopers(ServerLevel level, Mob vader) {
        UUID id = vader.getUUID();
        return level.getEntitiesOfClass(Mob.class, vader.getBoundingBox().inflate(64.0D),
                entity -> entity.isAlive() && entity.getPersistentData().hasUUID(TROOPER_OF)
                        && id.equals(entity.getPersistentData().getUUID(TROOPER_OF)));
    }

    private static void later(Fight f, long at, Runnable run) {
        f.later.add(new Later(at, run));
    }

    private static SoundEvent sound(String id, SoundEvent fallback) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.parse(id)).orElse(fallback);
    }

    private static boolean inFront(Mob mob, Vec3 pos) {
        Vec3 to = pos.subtract(mob.position()).multiply(1.0D, 0.0D, 1.0D);
        if (to.lengthSqr() < 1.0E-4D) {
            return true;
        }
        float yaw = mob.yBodyRot * ((float) Math.PI / 180.0F);
        Vec3 facing = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        return facing.dot(to.normalize()) > 0.34D;
    }

    private static boolean guarding(Fight f, long now) {
        if (f.saber != null || f.channel != null || now < f.busyUntil || now < f.openUntil || now < f.staggerUntil) {
            return false;
        }
        return f.phase < 2 || now % 60L < 20L;
    }

    static void tick(ServerLevel level, Mob mob, long now) {
        if (!on()) {
            return;
        }
        Fight f = fight(mob);
        if (!f.scaled) {
            scaleHealth(level, f);
        }
        if (mob.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty() && f.saber == null) {
            Item saber = BossKit.item(SABER);
            if (saber != Items.AIR) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(saber));
                mob.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            }
        }
        runLater(f, now);
        tickSaber(level, f, now);
        if (now % 5L == 0L) {
            tickTroopers(level, f, now);
        }
        if (now < f.staggerUntil && now % 4L == 0L) {
            level.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + 1.6D, mob.getZ(), 4, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        if (guarding(f, now) && now % 8L == 0L) {
            Vec3 front = mob.position().add(mob.getLookAngle().multiply(0.8D, 0.0D, 0.8D)).add(0.0D, 1.3D, 0.0D);
            level.sendParticles(BLADE, front.x, front.y, front.z, 4, 0.05D, 0.4D, 0.05D, 0.0D);
        }
        LivingEntity target = target(level, mob);
        if (f.channel != null) {
            mob.getNavigation().stop();
            tickChannel(level, f, now);
            return;
        }
        if (target == null) {
            return;
        }
        if (!f.started) {
            f.started = true;
            f.nextStringAt = now + 40L;
            f.nextForceAt = now + 100L;
            f.troopsAt = now + 600L;
            f.throwReadyAt = now + 100L;
        }
        if (phaseCheck(level, f, now)) {
            return;
        }
        if (now < f.staggerUntil || now < f.busyUntil) {
            return;
        }
        if (f.phase < 2 && now >= f.troopsAt) {
            f.troopsAt = now + 600L;
            int alive = troopers(level, mob).size();
            int want = Math.min(f.phase == 0 ? 2 : 3, 6 - alive);
            for (int i = 0; i < want; i++) {
                spawnTrooper(level, f, target, true);
            }
        }
        double dist = target.distanceTo(mob);
        if (towered(f, mob, target, dist) && now >= f.pullReadyAt) {
            f.towerTicks = 0;
            f.pullReadyAt = now + 60L;
            pull(level, f, target, now, false);
            return;
        }
        if (f.phase == 1 && dist > 4.0D) {
            mob.getNavigation().stop();
        }
        if (dist <= 4.0D && now >= f.nextStringAt && f.saber == null) {
            string(level, f, target, now);
            return;
        }
        if (foes(level, mob, mob.position(), 4.0D).size() >= 3 && now >= f.pushReadyAt) {
            push(level, f, now);
            return;
        }
        if (f.phase == 0) {
            if (dist > 10.0D && now >= f.throwReadyAt && f.saber == null && mob.hasLineOfSight(target)) {
                throwSaber(level, f, target, now);
            }
            return;
        }
        if (now >= f.nextForceAt) {
            f.nextForceAt = now + (f.phase == 1 ? 50L : 35L);
            forceMove(level, f, target, now);
        }
    }

    private static boolean towered(Fight f, Mob mob, LivingEntity target, double dist) {
        if (target.getY() - mob.getY() > 5.0D) {
            return true;
        }
        if (dist > 4.0D && mob.getNavigation().isDone() && f.phase != 1) {
            f.towerTicks++;
        } else {
            f.towerTicks = 0;
        }
        return f.towerTicks > 60;
    }

    private static LivingEntity target(ServerLevel level, Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive() && foe(mob, target)) {
            return target;
        }
        Player near = level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 40.0D,
                entity -> entity instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive());
        if (near != null) {
            mob.setTarget(near);
        }
        return near;
    }

    private static void scaleHealth(ServerLevel level, Fight f) {
        f.scaled = true;
        int nearby = level.getEntitiesOfClass(Player.class, f.mob.getBoundingBox().inflate(32.0D),
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative()).size();
        double bonus = VillainConfig.VADER_HEALTH_PER_EXTRA_PLAYER.get() * Math.max(0, nearby - 1);
        AttributeInstance health = f.mob.getAttribute(Attributes.MAX_HEALTH);
        if (bonus > 0.0D && health != null && !health.hasModifier(PARTY_HEALTH)) {
            health.addPermanentModifier(new AttributeModifier(PARTY_HEALTH, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            f.mob.setHealth(f.mob.getMaxHealth());
        }
        f.save();
    }

    private static void runLater(Fight f, long now) {
        if (f.later.isEmpty()) {
            return;
        }
        List<Later> due = new ArrayList<>();
        f.later.removeIf(entry -> {
            if (entry.at() <= now) {
                due.add(entry);
                return true;
            }
            return false;
        });
        for (Later entry : due) {
            if (f.mob.isAlive()) {
                entry.run().run();
            }
        }
    }

    private static boolean phaseCheck(ServerLevel level, Fight f, long now) {
        Mob mob = f.mob;
        float ratio = mob.getHealth() / mob.getMaxHealth();
        if (f.phase == 0 && ratio <= 0.6F) {
            f.phase = 1;
            f.save();
            VillainFx.title(level, mob.position(), 48.0D, Component.translatable("integrated_superheroes.villains.vader.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                    Component.translatable("integrated_superheroes.villains.vader.subtitle.fist").withStyle(ChatFormatting.GRAY));
            VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.phase2", ChatFormatting.RED);
            VillainFx.sound(level, mob.position(), SoundEvents.WARDEN_HEARTBEAT, 3.0F, 0.5F);
            f.nextForceAt = now + 20L;
            return false;
        }
        if (f.phase == 1 && ratio <= 0.3F) {
            f.phase = 2;
            f.save();
            VillainFx.title(level, mob.position(), 48.0D, Component.translatable("integrated_superheroes.villains.vader.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                    Component.translatable("integrated_superheroes.villains.vader.subtitle.rage").withStyle(ChatFormatting.GRAY));
            VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.phase3", ChatFormatting.RED);
            VillainFx.sound(level, mob.position(), SoundEvents.WARDEN_ROAR, 1.5F, 0.6F);
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 0, false, false));
            return false;
        }
        if (!f.half && ratio <= 0.5F) {
            f.half = true;
            f.save();
            choiceLines(level, mob);
        }
        if (!f.asc25 && ratio <= 0.25F) {
            f.asc25 = true;
            f.save();
            startGrip(level, f, now);
            return true;
        }
        if (!f.asc8 && ratio <= 0.08F) {
            f.asc8 = true;
            f.save();
            startGrip(level, f, now);
            return true;
        }
        return false;
    }

    private static void choiceLines(ServerLevel level, Mob mob) {
        List<? extends String> pairs = VillainConfig.VADER_CHOICE_ADVANCEMENTS.get();
        if (pairs.isEmpty()) {
            return;
        }
        for (ServerPlayer player : VillainFx.near(level, mob.position(), 48.0D)) {
            for (String pair : pairs) {
                int split = pair.lastIndexOf('=');
                if (split <= 0) {
                    continue;
                }
                ResourceLocation id = ResourceLocation.tryParse(pair.substring(0, split).trim());
                var holder = id == null ? null : player.server.getAdvancements().get(id);
                if (holder != null && player.getAdvancements().getOrStartProgress(holder).isDone()) {
                    VillainFx.line(player, "integrated_superheroes.villains.vader.line.choice." + pair.substring(split + 1).trim(), ChatFormatting.RED);
                    break;
                }
            }
        }
    }

    static void intro(ServerLevel level, Mob mob, Player target) {
        if (!on()) {
            return;
        }
        String chest = BuiltInRegistries.ITEM.getKey(target.getItemBySlot(EquipmentSlot.CHEST).getItem()).toString();
        String line = switch (chest) {
            case "thematic:darth_vader" -> "vader_suit";
            case "thematic:darth_maul" -> "maul";
            case "thematic:kylo_ren" -> "kylo";
            case "thematic:stormtrooper" -> "deserter";
            case "thematic:clone_trooper", "thematic:mandolorian" -> "clone";
            case "thematic:dr_doom" -> "doom_suit";
            default -> Loadout.suit(target) ? "iron_man" : Loadout.kind(target) == Loadout.Kind.SERUM ? "serum" : "engage";
        };
        VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line." + line, ChatFormatting.RED);
        if (!InfinityGauntletStones.equippedGauntlet(target).isEmpty()) {
            VillainWorld.later(level, 80, () -> {
                if (mob.isAlive()) {
                    VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.stones", ChatFormatting.RED);
                }
            });
        }
    }

    private static void string(ServerLevel level, Fight f, LivingEntity target, long now) {
        long windup = f.phase == 2 ? 8L : 12L;
        long heavy = now + 14L + windup;
        f.busyUntil = heavy;
        f.openUntil = heavy + (f.phase == 2 ? 30L : 40L);
        f.nextStringAt = heavy + (f.phase == 2 ? 40L : 60L);
        swing(level, f, 1.0F, false);
        later(f, now + 10L, () -> swing(level, f, 1.0F, false));
        for (long t = now + 14L; t < heavy; t += 2L) {
            later(f, t, () -> {
                Mob mob = f.mob;
                Vec3 tip = mob.position().add(0.0D, 2.6D, 0.0D);
                level.sendParticles(RED, tip.x, tip.y, tip.z, 6, 0.15D, 0.3D, 0.15D, 0.0D);
            });
        }
        later(f, now + 14L, () -> VillainFx.sound(level, f.mob.position(), SoundEvents.BEACON_AMBIENT, 1.4F, 0.5F));
        later(f, heavy, () -> swing(level, f, 1.5F, true));
    }

    private static void swing(ServerLevel level, Fight f, float scale, boolean heavy) {
        Mob mob = f.mob;
        LivingEntity target = mob.getTarget();
        if (target != null) {
            mob.lookAt(target, 60.0F, 60.0F);
        }
        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        Vec3 look = mob.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize();
        Vec3 center = mob.position().add(look.scale(1.6D)).add(0.0D, 1.1D, 0.0D);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, heavy ? 3 : 1, 0.4D, 0.2D, 0.4D, 0.0D);
        level.sendParticles(BLADE, center.x, center.y, center.z, 14, 0.8D, 0.3D, 0.8D, 0.0D);
        VillainFx.sound(level, mob.position(), sound("opposing_force:laser_blade_swing", SoundEvents.PLAYER_ATTACK_SWEEP), 1.2F, heavy ? 0.6F : 0.9F);
        float base = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (LivingEntity victim : foes(level, mob, mob.position(), 3.8D)) {
            if (!inFront(mob, victim.position())) {
                continue;
            }
            victim.invulnerableTime = 0;
            if (victim.hurt(level.damageSources().mobAttack(mob), dmg(base * scale)) && heavy) {
                victim.knockback(1.4D, mob.getX() - victim.getX(), mob.getZ() - victim.getZ());
                victim.hurtMarked = true;
            }
        }
        if (heavy) {
            VillainFx.sound(level, mob.position(), SoundEvents.ANVIL_LAND, 0.6F, 0.5F);
        }
    }

    private static void push(ServerLevel level, Fight f, long now) {
        Mob mob = f.mob;
        f.pushReadyAt = now + 160L;
        f.busyUntil = now + 10L;
        VillainFx.ring(level, mob.position().add(0.0D, 1.0D, 0.0D), 3.0D, RED_RGB);
        level.sendParticles(ParticleTypes.GUST, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 6, 2.0D, 0.5D, 2.0D, 0.0D);
        VillainFx.sound(level, mob.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.5F, 0.6F);
        for (LivingEntity victim : foes(level, mob, mob.position(), 8.0D)) {
            Vec3 away = victim.position().subtract(mob.position()).multiply(1.0D, 0.0D, 1.0D);
            if (away.lengthSqr() < 1.0E-4D) {
                away = mob.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
            }
            away = away.normalize();
            victim.hurt(level.damageSources().mobAttack(mob), dmg(8.0F));
            victim.setDeltaMovement(away.x * 2.2D, 0.5D, away.z * 2.2D);
            victim.hurtMarked = true;
            later(f, now + 6L, () -> {
                if (victim.isAlive() && victim.horizontalCollision) {
                    victim.invulnerableTime = 0;
                    victim.hurt(level.damageSources().mobAttack(mob), dmg(12.0F));
                    level.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    VillainFx.sound(level, victim.position(), SoundEvents.ANVIL_LAND, 0.8F, 0.5F);
                }
            });
        }
    }

    private static void pull(ServerLevel level, Fight f, LivingEntity target, long now, boolean strike) {
        Mob mob = f.mob;
        Vec3 to = mob.position().add(0.0D, 0.5D, 0.0D).subtract(target.position());
        double distance = to.length();
        Vec3 dir = to.normalize();
        double speed = Math.min(2.8D, distance * 0.28D);
        target.setDeltaMovement(dir.x * speed, Math.max(0.35D, dir.y * speed), dir.z * speed);
        target.hurtMarked = true;
        target.resetFallDistance();
        VillainFx.lineBetween(level, mob.position().add(0.0D, 1.4D, 0.0D), target.position().add(0.0D, 1.0D, 0.0D), RED_RGB);
        VillainFx.sound(level, target.position(), SoundEvents.ENDER_EYE_LAUNCH, 1.2F, 0.5F);
        if (target instanceof Player) {
            target.stopRiding();
        }
        if (strike) {
            f.busyUntil = now + 12L;
            later(f, now + 10L, () -> {
                if (target.isAlive() && target.distanceTo(mob) < 4.5D) {
                    mob.lookAt(target, 180.0F, 180.0F);
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().mobAttack(mob), dmg((float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.5F));
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0D, target.getZ(), 2, 0.3D, 0.2D, 0.3D, 0.0D);
                    VillainFx.sound(level, mob.position(), sound("opposing_force:laser_blade_swing", SoundEvents.PLAYER_ATTACK_SWEEP), 1.3F, 0.6F);
                }
            });
        }
    }

    private static void throwSaber(ServerLevel level, Fight f, LivingEntity target, long now) {
        Mob mob = f.mob;
        Vec3 from = mob.position().add(0.0D, 1.3D, 0.0D);
        Vec3 dir = target.position().add(0.0D, 1.0D, 0.0D).subtract(from).normalize();
        f.saber = new Throw(from, dir, now);
        f.throwReadyAt = now + 200L;
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        VillainFx.sound(level, mob.position(), sound("opposing_force:laser_blade_swing", SoundEvents.TRIDENT_THROW.value()), 1.4F, 0.7F);
    }

    private static void tickSaber(ServerLevel level, Fight f, long now) {
        Throw saber = f.saber;
        if (saber == null) {
            return;
        }
        long t = now - saber.start;
        if (t > 24L) {
            f.saber = null;
            VillainFx.sound(level, f.mob.position(), SoundEvents.ITEM_PICKUP, 1.0F, 0.6F);
            return;
        }
        boolean out = t <= 12L;
        double reach = (out ? t : 24L - t) * 1.2D;
        Vec3 pos = saber.from.add(saber.dir.scale(reach));
        if (out && t > 0L) {
            HitResult wall = level.clip(new ClipContext(saber.from.add(saber.dir.scale(reach - 1.2D)), pos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f.mob));
            if (wall.getType() != HitResult.Type.MISS) {
                saber.start = now - (24L - t);
            }
        }
        double spin = now * 0.9D;
        for (int i = -3; i <= 3; i++) {
            double off = i * 0.18D;
            level.sendParticles(BLADE, pos.x + Math.cos(spin) * off, pos.y + Math.sin(spin * 0.5D) * off * 0.4D, pos.z + Math.sin(spin) * off, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (now % 4L == 0L) {
            VillainFx.sound(level, pos, sound("opposing_force:laser_blade_swing", SoundEvents.PLAYER_ATTACK_SWEEP), 0.6F, 1.2F);
        }
        Set<UUID> done = out ? saber.out : saber.back;
        for (LivingEntity victim : foes(level, f.mob, pos, 1.4D)) {
            if (done.add(victim.getUUID())) {
                victim.invulnerableTime = 0;
                victim.hurt(level.damageSources().mobAttack(f.mob), dmg(22.0F));
            }
        }
    }

    private static void forceMove(ServerLevel level, Fight f, LivingEntity target, long now) {
        int moves = f.phase == 2 ? 5 : 4;
        for (int attempt = 0; attempt < moves; attempt++) {
            int step = f.forceStep++ % moves;
            boolean done = switch (step) {
                case 0 -> choke(level, f, target, now);
                case 1 -> {
                    if (target.distanceTo(f.mob) > 3.0D && f.mob.hasLineOfSight(target)) {
                        pull(level, f, target, now, true);
                        yield true;
                    }
                    yield false;
                }
                case 2 -> hurl(level, f, target, now);
                case 3 -> {
                    debris(level, f, now);
                    yield true;
                }
                default -> {
                    push(level, f, now);
                    yield true;
                }
            };
            if (done) {
                return;
            }
        }
    }

    private static boolean choke(ServerLevel level, Fight f, LivingEntity target, long now) {
        Mob mob = f.mob;
        if (target.distanceTo(mob) > 16.0D || !mob.hasLineOfSight(target) || f.chokeImmune.getOrDefault(target.getUUID(), 0L) > now) {
            return false;
        }
        f.channel = new Channel(Kind.CHOKE, target.getUUID(), now, now + 40L, 80.0F, target.position().add(0.0D, 1.6D, 0.0D));
        target.stopRiding();
        VillainFx.sound(level, target.position(), SoundEvents.PLAYER_HURT_DROWN, 1.2F, 0.6F);
        return true;
    }

    private static boolean hurl(ServerLevel level, Fight f, LivingEntity target, long now) {
        Mob mob = f.mob;
        Mob ammo = null;
        double best = 144.0D;
        for (Mob other : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(12.0D),
                m -> m.isAlive() && m != mob && !isVader(m) && m != target && (isTrooper(m) || !com.craisinlord.integrated_superheroes.hero.HeroAbilities.isBoss(m)))) {
            double d = other.distanceToSqr(mob);
            if (d < best) {
                best = d;
                ammo = other;
            }
        }
        if (ammo == null || !mob.hasLineOfSight(target)) {
            return false;
        }
        Mob thrown = ammo;
        boolean trooper = isTrooper(thrown);
        f.busyUntil = now + 15L;
        Vec3 hold = mob.position().add(0.0D, 3.5D, 0.0D);
        for (long t = 0L; t < 15L; t++) {
            later(f, now + t, () -> {
                if (thrown.isAlive()) {
                    thrown.setDeltaMovement(hold.subtract(thrown.position()).scale(0.4D));
                    thrown.hurtMarked = true;
                    thrown.resetFallDistance();
                    level.sendParticles(RED, thrown.getX(), thrown.getY() + 1.0D, thrown.getZ(), 2, 0.3D, 0.5D, 0.3D, 0.0D);
                }
            });
        }
        later(f, now + 15L, () -> {
            if (!thrown.isAlive() || !target.isAlive()) {
                return;
            }
            Vec3 dir = target.position().add(0.0D, 1.0D, 0.0D).subtract(thrown.position()).normalize();
            thrown.setDeltaMovement(dir.scale(1.8D));
            thrown.hurtMarked = true;
            VillainFx.sound(level, thrown.position(), SoundEvents.ENDER_EYE_LAUNCH, 1.2F, 0.4F);
            if (trooper && level.random.nextFloat() < 0.4F) {
                VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.thrown", ChatFormatting.RED);
            }
        });
        Set<UUID> struck = new HashSet<>();
        for (long t = 16L; t < 40L; t++) {
            long at = t;
            later(f, now + t, () -> {
                if (!thrown.isAlive() || struck.contains(thrown.getUUID())) {
                    return;
                }
                for (LivingEntity victim : foes(level, mob, thrown.position(), 1.8D)) {
                    struck.add(thrown.getUUID());
                    victim.invulnerableTime = 0;
                    victim.hurt(level.damageSources().mobAttack(mob), dmg(14.0F));
                    Vec3 push = thrown.getDeltaMovement().normalize();
                    victim.setDeltaMovement(push.x * 1.2D, 0.4D, push.z * 1.2D);
                    victim.hurtMarked = true;
                    level.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    if (trooper) {
                        thrown.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                    } else {
                        thrown.hurt(level.damageSources().mobAttack(mob), 10.0F);
                    }
                    return;
                }
                if (at > 20L && thrown.onGround() && trooper) {
                    struck.add(thrown.getUUID());
                    thrown.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                }
            });
        }
        return true;
    }

    private static void debris(ServerLevel level, Fight f, long now) {
        Mob mob = f.mob;
        BlockState ground = level.getBlockState(mob.blockPosition().below());
        if (ground.isAir()) {
            ground = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        }
        BlockParticleOption chunk = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        f.busyUntil = now + 60L;
        VillainFx.sound(level, mob.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.0F, 0.6F);
        for (long t = 0L; t < 60L; t += 2L) {
            long step = t;
            later(f, now + t, () -> {
                for (int i = 0; i < 8; i++) {
                    double a = step * 0.25D + i * Math.PI / 4.0D;
                    double r = 3.0D;
                    level.sendParticles(chunk, mob.getX() + Math.cos(a) * r, mob.getY() + 1.0D + Math.sin(step * 0.2D + i) * 0.5D,
                            mob.getZ() + Math.sin(a) * r, 3, 0.15D, 0.15D, 0.15D, 0.0D);
                }
            });
        }
        later(f, now + 60L, () -> {
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16.0D;
                level.sendParticles(chunk, mob.getX() + Math.cos(a) * 3.0D, mob.getY() + 1.0D, mob.getZ() + Math.sin(a) * 3.0D,
                        6, Math.cos(a) * 2.0D, 0.2D, Math.sin(a) * 2.0D, 0.6D);
            }
            VillainFx.sound(level, mob.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.7F);
            for (LivingEntity victim : foes(level, mob, mob.position(), 8.0D)) {
                if (!mob.hasLineOfSight(victim)) {
                    continue;
                }
                victim.invulnerableTime = 0;
                victim.hurt(level.damageSources().mobAttack(mob), dmg(10.0F));
                Vec3 away = victim.position().subtract(mob.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                victim.setDeltaMovement(away.x * 1.0D, 0.4D, away.z * 1.0D);
                victim.hurtMarked = true;
            }
        });
    }

    private static void startGrip(ServerLevel level, Fight f, long now) {
        f.channel = new Channel(Kind.GRIP, null, now, now + 60L, 120.0F, f.mob.position());
        f.saber = null;
        VillainFx.title(level, f.mob.position(), 48.0D, Component.empty(),
                Component.translatable("integrated_superheroes.villains.vader.subtitle.grip").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        VillainFx.sound(level, f.mob.position(), SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.4F);
    }

    private static void tickChannel(ServerLevel level, Fight f, long now) {
        Channel channel = f.channel;
        Mob mob = f.mob;
        if (channel.dealt >= channel.needed) {
            f.channel = null;
            f.staggerUntil = now + (channel.kind == Kind.GRIP ? 80L : 40L);
            f.nextForceAt = Math.max(f.nextForceAt, f.staggerUntil + 20L);
            if (channel.target != null) {
                f.chokeImmune.put(channel.target, now + 200L);
            }
            VillainFx.line(level, mob.position(), 48.0D, channel.kind == Kind.GRIP ? "integrated_superheroes.villains.vader.line.grip_broken"
                    : "integrated_superheroes.villains.vader.line.choke_broken", ChatFormatting.RED);
            VillainFx.sound(level, mob.position(), SoundEvents.SHIELD_BREAK, 2.0F, 0.6F);
            return;
        }
        if (channel.kind == Kind.CHOKE) {
            Entity entity = level.getEntity(channel.target);
            if (!(entity instanceof LivingEntity victim) || !victim.isAlive() || victim.distanceTo(mob) > 24.0D
                    || now % 5L == 0L && !mob.hasLineOfSight(victim)) {
                f.channel = null;
                f.chokeImmune.put(channel.target, now + 200L);
                return;
            }
            mob.lookAt(victim, 30.0F, 30.0F);
            victim.setDeltaMovement(channel.anchor.subtract(victim.position()).scale(0.5D));
            victim.hurtMarked = true;
            victim.resetFallDistance();
            if (now % 3L == 0L) {
                level.sendParticles(RED, victim.getX(), victim.getEyeY() - 0.2D, victim.getZ(), 3, 0.15D, 0.1D, 0.15D, 0.0D);
            }
            if ((now - channel.start) % 10L == 9L) {
                victim.invulnerableTime = 0;
                victim.hurt(level.damageSources().indirectMagic(mob, mob), dmg(3.0F));
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
            }
            if (now >= channel.until) {
                f.channel = null;
                f.chokeImmune.put(channel.target, now + 200L);
                victim.setDeltaMovement(Vec3.ZERO);
                victim.hurtMarked = true;
            }
            return;
        }
        if (now % 4L == 0L) {
            for (ServerPlayer player : VillainFx.near(level, mob.position(), 20.0D)) {
                if (foe(mob, player)) {
                    VillainFx.ring(level, player.position().add(0.0D, 0.1D, 0.0D), 1.0D, RED_RGB);
                }
            }
            level.sendParticles(DARK, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 10, 0.5D, 1.0D, 0.5D, 0.0D);
        }
        if (now >= channel.until) {
            f.channel = null;
            grip(level, f, now);
        }
    }

    private static void grip(ServerLevel level, Fight f, long now) {
        Mob mob = f.mob;
        int hit = 0;
        int spared = 0;
        for (LivingEntity victim : foes(level, mob, mob.position(), 20.0D)) {
            if (!(victim instanceof Player)) {
                continue;
            }
            if (!mob.hasLineOfSight(victim)) {
                spared++;
                continue;
            }
            hit++;
            boolean spare = victim.getHealth() >= victim.getMaxHealth() * 0.8F;
            victim.setDeltaMovement(0.0D, 1.3D, 0.0D);
            victim.hurtMarked = true;
            level.sendParticles(RED, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 30, 0.3D, 0.8D, 0.3D, 0.0D);
            for (long t = 0L; t <= 40L; t++) {
                later(f, now + t, () -> {
                    if (victim.isAlive()) {
                        victim.resetFallDistance();
                    }
                });
            }
            later(f, now + 15L, () -> {
                if (!victim.isAlive()) {
                    return;
                }
                victim.setDeltaMovement(0.0D, -2.5D, 0.0D);
                victim.hurtMarked = true;
                later(f, level.getGameTime() + 6L, () -> {
                    if (!victim.isAlive()) {
                        return;
                    }
                    float max = victim.getMaxHealth();
                    float amount = max * 0.7F;
                    if (spare) {
                        amount = Math.min(amount, victim.getHealth() - 4.0F);
                    }
                    level.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 0.2D, victim.getZ(), 2, 0.4D, 0.1D, 0.4D, 0.0D);
                    VillainFx.sound(level, victim.position(), SoundEvents.ANVIL_LAND, 1.2F, 0.4F);
                    if (amount > 0.0F) {
                        victim.invulnerableTime = 0;
                        victim.hurt(level.damageSources().indirectMagic(mob, mob), amount);
                    }
                });
            });
        }
        if (hit > 0 && spared == 0) {
            VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.grip_none", ChatFormatting.RED);
        } else if (spared > 0) {
            VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.grip_hid", ChatFormatting.RED);
        }
        f.staggerUntil = now + 30L;
    }

    private static Mob spawnTrooper(ServerLevel level, Fight f, LivingEntity target, boolean drop) {
        Vec3 at = ThematicVillains.surfaceSpot(level, f.mob.position(), 4.0D, 9.0D);
        if (at == null) {
            at = f.mob.position();
        }
        Vec3 spawnAt = drop ? at.add(0.0D, 6.0D, 0.0D) : at;
        Mob trooper = ThematicVillains.spawn(level, TROOPER, spawnAt, target);
        if (trooper == null) {
            return null;
        }
        trooper.getPersistentData().putUUID(TROOPER_OF, f.mob.getUUID());
        trooper.getPersistentData().putLong(NEXT_SHOT, level.getGameTime() + 40L + level.random.nextInt(30));
        if (drop) {
            trooper.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false));
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, spawnAt.x, spawnAt.y + 1.0D, spawnAt.z, 6, 0.3D, 0.5D, 0.3D, 0.01D);
        }
        return trooper;
    }

    private static void tickTroopers(ServerLevel level, Fight f, long now) {
        for (Mob trooper : troopers(level, f.mob)) {
            LivingEntity target = trooper.getTarget();
            if (target == null || !target.isAlive() || !foe(f.mob, target)) {
                target = f.mob.getTarget();
                if (target != null && target.isAlive()) {
                    trooper.setTarget(target);
                }
            }
            if (target == null || !target.isAlive() || trooper.getPersistentData().getLong(NEXT_SHOT) > now) {
                continue;
            }
            if (trooper.distanceTo(target) > 28.0D || !trooper.hasLineOfSight(target)) {
                continue;
            }
            trooper.getPersistentData().putLong(NEXT_SHOT, now + 40L + level.random.nextInt(10));
            shoot(level, f, trooper, target);
        }
    }

    private static void shoot(ServerLevel level, Fight f, Mob trooper, LivingEntity target) {
        trooper.lookAt(target, 180.0F, 180.0F);
        Vec3 from = trooper.getEyePosition();
        Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
        boolean miss = level.random.nextFloat() < 0.34F;
        if (miss) {
            aim = aim.add((level.random.nextDouble() - 0.5D) * 3.0D, (level.random.nextDouble() - 0.2D) * 1.5D, (level.random.nextDouble() - 0.5D) * 3.0D);
        }
        Vec3 dir = aim.subtract(from).normalize();
        Vec3 end = from.add(dir.scale(32.0D));
        HitResult block = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, trooper));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level, trooper, from, end,
                new AABB(from, end).inflate(1.0D), e -> e instanceof LivingEntity living && foe(f.mob, living), 0.3F);
        if (hit != null) {
            end = hit.getLocation();
        }
        double length = from.distanceTo(end);
        for (double d = 0.0D; d < length; d += 0.6D) {
            Vec3 p = from.add(dir.scale(d));
            level.sendParticles(BLADE, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        VillainFx.sound(level, from, sound("opposing_force:blaster", SoundEvents.FIRECHARGE_USE), 0.8F, 1.6F);
        if (hit != null && hit.getEntity() instanceof LivingEntity victim) {
            victim.invulnerableTime = 0;
            victim.hurt(level.damageSources().mobAttack(trooper), dmg(6.0F));
        }
    }

    static void onDamage(LivingDamageEvent.Pre event, Mob mob) {
        Fight f = fight(mob);
        ServerLevel level = (ServerLevel) mob.level();
        long now = level.getGameTime();
        float amount = event.getNewDamage();
        Entity source = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (source instanceof ServerPlayer player && f.participants.add(player.getUUID())) {
            f.save();
        }
        if (source instanceof LivingEntity attacker && attacker != mob && guarding(f, now) && inFront(mob, attacker.position())
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            boolean ranged = direct != source || attacker.distanceTo(mob) > 4.5D;
            event.setNewDamage(0.0F);
            if (ranged) {
                VillainFx.lineBetween(level, mob.position().add(0.0D, 1.3D, 0.0D), attacker.position().add(0.0D, 1.0D, 0.0D), RED_RGB);
                VillainFx.sound(level, mob.position(), sound("opposing_force:laser_blade_impact", SoundEvents.SHIELD_BLOCK), 1.2F, 1.0F);
                attacker.invulnerableTime = 0;
                attacker.hurt(level.damageSources().indirectMagic(mob, mob), Math.min(20.0F, amount * 0.3F));
                if (level.random.nextFloat() < 0.25F) {
                    VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.deflect", ChatFormatting.RED);
                }
            } else {
                VillainFx.sound(level, mob.position(), SoundEvents.SHIELD_BLOCK, 1.4F, 0.6F);
                level.sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getY() + 1.3D, mob.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.2D);
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, true));
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 1, false, true));
                f.busyUntil = now + 6L;
                later(f, now + 5L, () -> {
                    if (attacker.isAlive() && attacker.distanceTo(mob) < 4.5D) {
                        mob.lookAt(attacker, 180.0F, 180.0F);
                        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        attacker.invulnerableTime = 0;
                        attacker.hurt(level.damageSources().mobAttack(mob), dmg(20.0F));
                    }
                });
                if (level.random.nextFloat() < 0.25F) {
                    VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.parry", ChatFormatting.RED);
                }
            }
            return;
        }
        if (f.channel != null) {
            f.channel.dealt += Math.min(amount, VillainConfig.VADER_PER_HIT_CAP.get().floatValue());
        }
        boolean open = now < f.openUntil && now >= f.busyUntil || now < f.staggerUntil;
        event.setNewDamage(BossKit.cap(f.hits, mob, amount, now, open,
                VillainConfig.VADER_PER_HIT_CAP.get(), VillainConfig.VADER_DPS_CAP.get()));
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Mob mob) || !isVader(mob)
                || !(mob.level() instanceof ServerLevel level) || !on()) {
            return;
        }
        Fight f = FIGHTS.get(mob);
        Projectile projectile = event.getProjectile();
        if (f == null || !guarding(f, level.getGameTime()) || !inFront(mob, projectile.position())) {
            return;
        }
        event.setCanceled(true);
        projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-0.8D));
        projectile.setOwner(mob);
        projectile.hurtMarked = true;
        level.sendParticles(BLADE, projectile.getX(), projectile.getY(), projectile.getZ(), 8, 0.2D, 0.2D, 0.2D, 0.0D);
        VillainFx.sound(level, projectile.position(), sound("opposing_force:laser_blade_impact", SoundEvents.SHIELD_BLOCK), 1.0F, 1.2F);
    }

    public static boolean snapped(LivingEntity target) {
        if (!on() || !(target instanceof Mob mob) || !isVader(mob) || !(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        mob.setHealth(Math.max(1.0F, mob.getHealth() - 150.0F));
        for (Mob trooper : troopers(level, mob)) {
            trooper.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
        }
        VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.vader.line.snap", ChatFormatting.RED);
        return true;
    }

    static void onDeath(LivingDeathEvent event, ServerLevel level) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Mob mob) || !isVader(mob)) {
            return;
        }
        Fight f = fight(mob);
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            f.participants.add(killer.getUUID());
        }
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        for (Mob trooper : troopers(level, mob)) {
            trooper.discard();
        }
        VillainFx.line(level, mob.position(), 64.0D, "integrated_superheroes.villains.vader.line.death", ChatFormatting.RED);
        level.sendParticles(DARK, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 60, 0.5D, 1.0D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.02D);
        VillainFx.sound(level, mob.position(), SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.4F);
        for (UUID id : f.participants) {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) {
                BossKit.persisted(player).putBoolean(BEATEN, true);
                Villains.award(player, IntegratedSuperheroes.id("villains/vader"));
            }
        }
    }

    static void onDrops(LivingDropsEvent event, ServerLevel level) {
        LivingEntity entity = event.getEntity();
        if (isTrooper(entity)) {
            event.getDrops().clear();
            if (event.getSource().getEntity() instanceof Player) {
                BossKit.drop(event, level, entity, new ItemStack(VillainItems.IMPERIAL_DURASTEEL.get()), null);
            }
            return;
        }
        if (!(entity instanceof Mob mob) || !isVader(mob)) {
            return;
        }
        event.getDrops().removeIf(item -> BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString().equals(SABER));
        Fight f = fight(mob);
        for (UUID id : f.participants) {
            if (!(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || player.distanceTo(mob) > 96.0D) {
                continue;
            }
            CompoundTag tag = BossKit.persisted(player);
            boolean first = !tag.getBoolean(COVER);
            BossKit.drop(event, level, mob, new ItemStack(VillainItems.IMPERIAL_DURASTEEL.get(), 3), id);
            BossKit.drop(event, level, mob, new ItemStack(VillainItems.BLEEDING_KYBER_CRYSTAL.get(), first ? 3 : 2), id);
            if (first) {
                tag.putBoolean(COVER, true);
                BossKit.drop(event, level, mob, new ItemStack(BossKit.item("thematic:cover_vader")), id);
            }
            if (level.random.nextFloat() < 0.25F) {
                BossKit.drop(event, level, mob, new ItemStack(BossKit.item("thematic:sith_holocron")), id);
            }
        }
        BossKit.drop(event, level, mob, level.random.nextBoolean() ? new ItemStack(BossKit.item("thematic:poster_vader")) : BossKit.randomPoster(level), null);
    }

    static void onRemoved(ServerLevel level, Mob mob) {
        Fight f = FIGHTS.remove(mob);
        if (f == null) {
            f = new Fight(mob);
        }
        for (Mob trooper : troopers(level, mob)) {
            trooper.discard();
        }
        Set<UUID> people = new HashSet<>(f.participants);
        if (data(mob).hasUUID("Summoner")) {
            people.add(data(mob).getUUID("Summoner"));
        }
        for (UUID id : people) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                BossKit.persisted(player).putBoolean(PENDING, true);
            }
        }
    }

    static void forget(Entity entity) {
        FIGHTS.remove(entity);
    }

    static void tickArrivals(ServerLevel level, long now) {
        if (!on() || level.dimension() != Level.OVERWORLD || now % 20L != 0L) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if ((now + player.getId() * 20L + 100L) % 200L != 0L || ARRIVING.contains(player.getUUID())) {
                continue;
            }
            if (!BossKit.persisted(player).getBoolean(PENDING) || !player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            if (!level.canSeeSky(player.blockPosition().above())) {
                continue;
            }
            if (!level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(256.0D), VaderBoss::isVader).isEmpty()) {
                continue;
            }
            Vec3 at = ThematicVillains.surfaceSpot(level, player.position(), 16.0D, 28.0D);
            if (at == null) {
                continue;
            }
            arrive(level, player, at);
        }
    }

    private static void arrive(ServerLevel level, ServerPlayer player, Vec3 at) {
        UUID id = player.getUUID();
        ARRIVING.add(id);
        VillainFx.line(player, "integrated_superheroes.villains.vader.line.arrival", ChatFormatting.GRAY);
        level.playSound(null, BlockPos.containing(at), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
        for (int t = 0; t < 100; t += 10) {
            VillainWorld.later(level, t, () -> {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 8.0D, at.z, 20, 2.5D, 1.0D, 2.5D, 0.01D);
                level.playSound(null, BlockPos.containing(at), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 1.5F, 0.4F);
            });
        }
        VillainWorld.later(level, 100, () -> {
            ARRIVING.remove(id);
            if (!player.isAlive() || player.level() != level) {
                return;
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.5F);
            Mob vader = ThematicVillains.spawn(level, VADER, at, player);
            if (vader == null) {
                return;
            }
            BossKit.persisted(player).putBoolean(PENDING, false);
            data(vader).putUUID("Summoner", id);
            Fight f = fight(vader);
            for (int i = 0; i < 4; i++) {
                spawnTrooper(level, f, player, true);
            }
        });
    }

    public static void summon(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 at = ThematicVillains.surfaceSpot(level, player.position(), 10.0D, 16.0D);
        arrive(level, player, at == null ? player.position().add(8.0D, 0.0D, 0.0D) : at);
    }

    private static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && on()
                && VillainConfig.VADER_ARRIVAL_TRIGGERS.get().contains(event.getAdvancement().id().toString())) {
            BossKit.persisted(player).putBoolean(PENDING, true);
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(VillainItems.BLEEDING_KYBER_CRYSTAL.get()) || !(event.getEntity() instanceof ServerPlayer player) || !on()) {
            return;
        }
        CompoundTag tag = BossKit.persisted(player);
        if (!tag.getBoolean(BEATEN) || tag.getBoolean(PENDING)) {
            return;
        }
        tag.putBoolean(PENDING, true);
        if (!player.isCreative()) {
            event.getItemStack().shrink(1);
        }
        VillainFx.line(player, "integrated_superheroes.villains.vader.line.rematch", ChatFormatting.GRAY);
        VillainFx.soundTo(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 0.4F);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
