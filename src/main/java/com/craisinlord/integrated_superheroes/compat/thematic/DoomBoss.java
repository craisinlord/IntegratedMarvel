package com.craisinlord.integrated_superheroes.compat.thematic;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.api.GauntletCompletedEvent;
import com.craisinlord.integrated_superheroes.gauntlet.InfinityGauntletStones;
import com.craisinlord.integrated_superheroes.villain.Loadout;
import com.craisinlord.integrated_superheroes.villain.VillainConfig;
import com.craisinlord.integrated_superheroes.villain.VillainFx;
import com.craisinlord.integrated_superheroes.villain.VillainItems;
import com.craisinlord.integrated_superheroes.villain.VillainWorld;
import com.craisinlord.integrated_superheroes.villain.Villains;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.advancements.AdvancementHolder;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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

public final class DoomBoss {
    static final String DOOM = "thematic:villain_doom";
    static final String DECOY = "thematic:villain_doom_decoy";
    static final String BOT = "thematic:villain_doombot";
    private static final String KEY = "integrated_superheroes_doom";
    private static final String COPY_OF = "integrated_superheroes_doom_copy_of";
    private static final String COPY_HITS = "integrated_superheroes_doom_copy_hits";
    private static final String ILLUSION_TAG = "integrated_superheroes_doom_illusion";
    private static final String PENDING = "integrated_superheroes_doom_pending";
    private static final String DECOY_DONE = "integrated_superheroes_doom_decoy_done";
    private static final String BEATEN = "integrated_superheroes_doom_beaten";
    private static final String WAITED = "integrated_superheroes_doom_waited";
    private static final int PATIENCE_CHECKS = 120;
    private static final String BOOKS = "integrated_superheroes_doom_books";
    private static final String PERSISTED = "PlayerPersisted";
    private static final ResourceLocation PARTY_HEALTH = IntegratedSuperheroes.id("doom_party_health");
    private static final Vector3f GREEN_RGB = new Vector3f(0.2F, 1.0F, 0.3F);
    private static final DustParticleOptions GREEN = new DustParticleOptions(GREEN_RGB, 1.4F);
    private static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.1F, 0.35F, 0.12F), 1.6F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.6F, 0.2F, 0.9F), 1.2F);
    private static final Map<Entity, Fight> FIGHTS = new WeakHashMap<>();
    private static final Set<UUID> ARRIVING = new HashSet<>();

    private DoomBoss() {
    }

    private enum Zone {
        SIGIL, HEX
    }

    private record Field(Zone kind, Vec3 at, double radius, long start, long end) {
    }

    private record Bind(UUID target, long until) {
    }

    private record Later(long at, Runnable run) {
    }

    private static final class Channel {
        final boolean theft;
        final UUID target;
        final long until;
        final float needed;
        float dealt;

        Channel(boolean theft, UUID target, long until, float needed) {
            this.theft = theft;
            this.target = target;
            this.until = until;
            this.needed = needed;
        }
    }

    private static final class Fight {
        final Mob mob;
        final boolean decoy;
        final List<Field> fields = new ArrayList<>();
        final List<Bind> binds = new ArrayList<>();
        final List<Later> later = new ArrayList<>();
        final Map<UUID, Long> grounded = new HashMap<>();
        final ArrayDeque<long[]> hits = new ArrayDeque<>();
        final Set<UUID> participants = new HashSet<>();
        int phase;
        long nextPairAt;
        long swapReadyAt;
        long rebuildAt;
        long displaceReadyAt;
        float shield;
        long shieldUntil;
        long staggerUntil;
        Channel channel;
        boolean openTheft;
        boolean halfTheft;
        boolean asc25;
        boolean asc10;
        boolean half;
        boolean scaled;
        boolean firstCopy;
        boolean started;
        String stone = "";
        UUID stoneOwner;
        Vec3 ring;
        int copies;

        Fight(Mob mob) {
            this.mob = mob;
            this.decoy = DECOY.equals(ThematicVillains.typeId(mob));
            CompoundTag tag = data(mob);
            phase = tag.getInt("Phase");
            openTheft = tag.getBoolean("OpenTheft");
            halfTheft = tag.getBoolean("HalfTheft");
            asc25 = tag.getBoolean("Asc25");
            asc10 = tag.getBoolean("Asc10");
            half = tag.getBoolean("Half");
            scaled = tag.getBoolean("Scaled");
            firstCopy = tag.getBoolean("FirstCopy");
            stone = tag.getString("Stone");
            if (tag.hasUUID("StoneOwner")) {
                stoneOwner = tag.getUUID("StoneOwner");
            }
            if (tag.contains("RingX")) {
                ring = new Vec3(tag.getDouble("RingX"), tag.getDouble("RingY"), tag.getDouble("RingZ"));
            }
            BossKit.readUuids(tag, "Participants", participants);
        }

        void save() {
            CompoundTag tag = data(mob);
            tag.putInt("Phase", phase);
            tag.putBoolean("OpenTheft", openTheft);
            tag.putBoolean("HalfTheft", halfTheft);
            tag.putBoolean("Asc25", asc25);
            tag.putBoolean("Asc10", asc10);
            tag.putBoolean("Half", half);
            tag.putBoolean("Scaled", scaled);
            tag.putBoolean("FirstCopy", firstCopy);
            tag.putString("Stone", stone);
            if (stoneOwner != null) {
                tag.putUUID("StoneOwner", stoneOwner);
            } else {
                tag.remove("StoneOwner");
            }
            if (ring != null) {
                tag.putDouble("RingX", ring.x);
                tag.putDouble("RingY", ring.y);
                tag.putDouble("RingZ", ring.z);
            }
            BossKit.writeUuids(tag, "Participants", participants);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DoomBoss::onAdvancement);
        NeoForge.EVENT_BUS.addListener(DoomBoss::onGauntletCompleted);
        NeoForge.EVENT_BUS.addListener(DoomBoss::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(DoomBoss::onLogin);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        AdvancementHolder doom = player.server.getAdvancements().get(IntegratedSuperheroes.id("villains/doom"));
        if (doom == null || !player.getAdvancements().getOrStartProgress(doom).isDone()) {
            return;
        }
        CompoundTag tag = persisted(player);
        tag.putBoolean(BEATEN, true);
        if (!tag.getBoolean(DECOY_DONE)) {
            tag.putBoolean(DECOY_DONE, true);
            tag.putBoolean(PENDING, false);
        }
        Villains.award(player, IntegratedSuperheroes.id("villains/doom_decoy"));
    }

    static boolean on() {
        return VillainConfig.SPEC.isLoaded() && VillainConfig.THEMATIC_VILLAINS.get() && VillainConfig.DOOM_ENABLED.get();
    }

    public static boolean isDoom(Entity entity) {
        String type = ThematicVillains.typeId(entity);
        return DOOM.equals(type) || DECOY.equals(type);
    }

    static boolean isDoomType(String type) {
        return DOOM.equals(type) || DECOY.equals(type);
    }

    static boolean isCopy(Entity entity) {
        return entity.getPersistentData().hasUUID(COPY_OF);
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

    private static CompoundTag persisted(Player player) {
        return BossKit.persisted(player);
    }

    private static float dmg(float amount) {
        return (float) (amount * VillainConfig.DOOM_DAMAGE_MULTIPLIER.get());
    }

    private static boolean foe(Mob doom, LivingEntity entity) {
        if (entity == doom || !entity.isAlive() || isDoom(entity) || isCopy(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return entity instanceof Mob mob && mob.getTarget() == doom;
    }

    private static List<LivingEntity> foes(ServerLevel level, Mob doom, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                entity -> foe(doom, entity) && entity.position().distanceToSqr(at) <= radius * radius);
    }

    private static void hurt(ServerLevel level, Mob doom, LivingEntity victim, float amount, boolean magic) {
        DamageSource source = magic ? level.damageSources().indirectMagic(doom, doom) : level.damageSources().mobAttack(doom);
        victim.hurt(source, dmg(amount));
    }

    private static void later(Fight f, long at, Runnable run) {
        f.later.add(new Later(at, run));
    }

    private static List<Mob> copies(ServerLevel level, Mob doom) {
        UUID id = doom.getUUID();
        return level.getEntitiesOfClass(Mob.class, doom.getBoundingBox().inflate(48.0D),
                entity -> entity.isAlive() && entity.getPersistentData().hasUUID(COPY_OF)
                        && id.equals(entity.getPersistentData().getUUID(COPY_OF)));
    }

    static void tick(ServerLevel level, Mob mob, long now) {
        if (!on()) {
            return;
        }
        Fight f = fight(mob);
        if (!f.scaled) {
            scaleHealth(level, f);
        }
        runLater(f, now);
        tickFields(level, f, now);
        tickBinds(level, f, now);
        boolean staggered = now < f.staggerUntil;
        if (staggered || f.channel != null) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0.0D, Math.min(0.0D, mob.getDeltaMovement().y), 0.0D);
        }
        if (staggered && now % 4L == 0L) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mob.getX(), mob.getY() + 1.2D, mob.getZ(), 4, 0.4D, 0.6D, 0.4D, 0.05D);
        }
        if (f.shield > 0.0F) {
            if (now >= f.shieldUntil) {
                f.shield = 0.0F;
            } else if (now % 6L == 0L) {
                VillainFx.ring(level, mob.position().add(0.0D, 1.0D, 0.0D), 1.6D, GREEN_RGB);
            }
        }
        if (now % 10L == 0L) {
            f.copies = copies(level, mob).size();
            tickRing(level, f, now);
        }
        LivingEntity target = target(level, mob);
        if (f.channel != null) {
            tickChannel(level, f, now);
            return;
        }
        if (target == null) {
            return;
        }
        if (!f.started) {
            f.started = true;
            f.nextPairAt = now + 60L;
            f.rebuildAt = now + 600L;
        }
        if (phaseCheck(level, f, now, target)) {
            return;
        }
        if (staggered) {
            return;
        }
        if (f.phase == 0 && f.copies < 4 && now >= f.rebuildAt) {
            f.rebuildAt = now + 600L;
            spawnCopy(level, f, level.random.nextBoolean(), target);
        }
        if (target.distanceTo(mob) > 20.0D && now >= f.displaceReadyAt) {
            displace(level, f, target, now);
        }
        if (now >= f.nextPairAt) {
            int pairs = f.phase == 0 ? 1 : 2;
            long gap = f.phase == 0 ? 80L : f.phase == 1 ? 60L : 40L;
            f.nextPairAt = now + gap;
            List<LivingEntity> foes = foes(level, mob, mob.position(), 40.0D);
            for (int i = 0; i < pairs; i++) {
                LivingEntity pick = i == 0 || foes.size() < 2 ? target : foes.get(level.random.nextInt(foes.size()));
                long delay = i * 20L;
                if (delay == 0L) {
                    castPair(level, f, pick, now);
                } else {
                    later(f, now + delay, () -> {
                        if (pick.isAlive() && f.channel == null && level.getGameTime() >= f.staggerUntil) {
                            castPair(level, f, pick, level.getGameTime());
                        }
                    });
                }
            }
        }
        if (f.phase == 2 && mob.getHealth() / mob.getMaxHealth() < 0.08F && now % 40L == 0L) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));
        }
    }

    private static LivingEntity target(ServerLevel level, Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive() && foe(mob, target)) {
            return target;
        }
        Player near = level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 32.0D,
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
        double bonus = VillainConfig.DOOM_HEALTH_PER_EXTRA_PLAYER.get() * Math.max(0, nearby - 1);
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

    private static boolean phaseCheck(ServerLevel level, Fight f, long now, LivingEntity target) {
        Mob mob = f.mob;
        float ratio = mob.getHealth() / mob.getMaxHealth();
        if (!f.decoy && !f.openTheft) {
            f.openTheft = true;
            f.save();
            if (startTheft(level, f, now)) {
                return true;
            }
        }
        if (f.phase == 0 && (ratio <= 0.66F || f.copies == 0 && ratio < 0.98F)) {
            f.phase = 1;
            f.ring = mob.position();
            f.save();
            VillainFx.title(level, mob.position(), 48.0D, Component.translatable("integrated_superheroes.villains.doom.title").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    Component.translatable("integrated_superheroes.villains.doom.subtitle.technomancer").withStyle(ChatFormatting.GRAY));
            VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.phase2", ChatFormatting.GREEN);
            VillainFx.sound(level, mob.position(), SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.5F);
            return false;
        }
        if (f.phase == 1 && ratio <= 0.33F) {
            f.phase = 2;
            f.save();
            VillainFx.title(level, mob.position(), 48.0D, Component.translatable("integrated_superheroes.villains.doom.title").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    Component.translatable("integrated_superheroes.villains.doom.subtitle.ascendant").withStyle(ChatFormatting.GRAY));
            VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.phase3", ChatFormatting.GREEN);
            VillainFx.sound(level, mob.position(), SoundEvents.WITHER_SPAWN, 1.0F, 1.4F);
            return false;
        }
        if (!f.half && ratio <= 0.5F) {
            f.half = true;
            f.save();
            choiceLines(level, mob);
        }
        if (!f.halfTheft && ratio <= 0.5F) {
            f.halfTheft = true;
            f.save();
            if (startTheft(level, f, now)) {
                return true;
            }
        }
        if (!f.asc25 && ratio <= 0.25F) {
            f.asc25 = true;
            f.save();
            startAscendant(level, f, now);
            return true;
        }
        if (!f.asc10 && ratio <= 0.10F) {
            f.asc10 = true;
            f.save();
            startAscendant(level, f, now);
            return true;
        }
        return false;
    }

    private static void choiceLines(ServerLevel level, Mob mob) {
        List<? extends String> pairs = VillainConfig.DOOM_CHOICE_ADVANCEMENTS.get();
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
                    VillainFx.line(player, "integrated_superheroes.villains.doom.line.choice." + pair.substring(split + 1).trim(), ChatFormatting.GREEN);
                    break;
                }
            }
        }
    }

    static void intro(ServerLevel level, Mob mob, Player target) {
        if (!on()) {
            return;
        }
        String line;
        Item chest = target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem();
        if (Loadout.hero(target, "elasticity_reed_richards")) {
            line = "reed";
        } else if (Loadout.hero(target, "invisibility_sue_storm") || Loadout.hero(target, "flame_on_johnny_storm")
                || Loadout.hero(target, "rock_hide_ben_grimm")) {
            line = "f4";
        } else if ("thematic:dr_doom".equals(BuiltInRegistries.ITEM.getKey(chest).toString())) {
            line = "doom_suit";
        } else if (Loadout.suit(target)) {
            line = "iron_man";
        } else if (Loadout.kind(target) == Loadout.Kind.SERUM) {
            line = "serum";
        } else if (gauntlet(target).isEmpty()) {
            line = "engage";
        } else {
            line = "gauntlet";
        }
        VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.doom.line." + line, ChatFormatting.GREEN);
    }

    private static void tickRing(ServerLevel level, Fight f, long now) {
        if (f.phase == 0 || f.ring == null) {
            return;
        }
        double radius = f.phase == 1 ? 12.0D : 9.0D;
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0D * i / 48.0D;
            level.sendParticles(GREEN, f.ring.x + Math.cos(angle) * radius, f.ring.y + 0.2D, f.ring.z + Math.sin(angle) * radius, 1, 0.0D, 0.1D, 0.0D, 0.0D);
        }
        if (horizontal(f.mob.position(), f.ring) > radius + 2.0D) {
            VillainFx.smoke(level, f.mob.position().add(0.0D, 1.0D, 0.0D), 0.6D);
            f.mob.teleportTo(f.ring.x, f.ring.y, f.ring.z);
        }
        if (now % 20L != 0L) {
            return;
        }
        for (LivingEntity victim : foes(level, f.mob, f.ring, radius + 24.0D)) {
            if (horizontal(victim.position(), f.ring) > radius) {
                hurt(level, f.mob, victim, 4.0F, true);
                victim.igniteForSeconds(2.0F);
                level.sendParticles(GREEN, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 8, 0.3D, 0.5D, 0.3D, 0.0D);
            }
        }
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private enum Science {
        BEAM, AEGIS, EMP, DOOMBOT, DISPLACER
    }

    private enum Sorcery {
        BOLT, HEX, BINDING, ILLUSIONS, DAMPING
    }

    private static void castPair(ServerLevel level, Fight f, LivingEntity target, long now) {
        if (!target.isAlive()) {
            return;
        }
        int roll = level.random.nextInt(10);
        Science science;
        Sorcery sorcery;
        if (roll < 6) {
            switch (level.random.nextInt(5)) {
                case 0 -> {
                    science = Science.BEAM;
                    sorcery = Sorcery.HEX;
                }
                case 1 -> {
                    science = Science.AEGIS;
                    sorcery = Sorcery.BINDING;
                }
                case 2 -> {
                    science = Science.EMP;
                    sorcery = Sorcery.BOLT;
                }
                case 3 -> {
                    science = Science.DOOMBOT;
                    sorcery = Sorcery.HEX;
                }
                default -> {
                    science = Science.DISPLACER;
                    sorcery = Sorcery.DAMPING;
                }
            }
        } else {
            science = Science.values()[level.random.nextInt(Science.values().length)];
            sorcery = Sorcery.values()[level.random.nextInt(Sorcery.values().length)];
        }
        if (science == Science.AEGIS && f.shield > 0.0F) {
            science = Science.BEAM;
        }
        if (science == Science.DOOMBOT && f.copies >= 4) {
            science = Science.EMP;
        }
        if (science == Science.DISPLACER && "space".equals(f.stone)) {
            displace(level, f, target, now);
            science = Science.BEAM;
        }
        if (sorcery == Sorcery.ILLUSIONS && f.copies >= 6) {
            sorcery = Sorcery.BOLT;
        }
        if (sorcery == Sorcery.HEX) {
            hex(level, f, target.position(), now);
        }
        switch (science) {
            case BEAM -> beam(level, f, target, now);
            case AEGIS -> aegis(level, f, now);
            case EMP -> emp(level, f, target, now);
            case DOOMBOT -> spawnCopy(level, f, false, target);
            case DISPLACER -> displace(level, f, target, now);
        }
        switch (sorcery) {
            case BOLT -> {
                long delay = science == Science.EMP ? 26L : 0L;
                if (delay == 0L) {
                    bolt(level, f, target, now);
                } else {
                    later(f, now + delay, () -> bolt(level, f, target, level.getGameTime()));
                }
            }
            case BINDING -> bind(level, f, target, now);
            case ILLUSIONS -> {
                spawnCopy(level, f, true, target);
                spawnCopy(level, f, true, target);
            }
            case DAMPING -> damp(level, f, target, now);
            default -> {
            }
        }
    }

    private static void beam(ServerLevel level, Fight f, LivingEntity target, long now) {
        Mob mob = f.mob;
        Vec3 start = mob.getEyePosition();
        Vec3 aim = target.getEyePosition().subtract(start).normalize();
        boolean split = false;
        for (Field field : f.fields) {
            if (field.kind() == Zone.HEX && field.at().distanceToSqr(target.position()) < 25.0D) {
                split = true;
                break;
            }
        }
        List<Vec3> directions = new ArrayList<>();
        directions.add(aim);
        if (split) {
            directions.add(aim.yRot(0.22F));
            directions.add(aim.yRot(-0.22F));
        }
        List<Vec3> ends = new ArrayList<>();
        for (Vec3 direction : directions) {
            Vec3 end = start.add(direction.scale(36.0D));
            HitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
            ends.add(hit.getType() == HitResult.Type.MISS ? end : hit.getLocation());
        }
        for (int t = 0; t < 20; t += 4) {
            int step = t;
            later(f, now + step, () -> {
                for (Vec3 end : ends) {
                    VillainFx.lineBetween(level, start, end, GREEN_RGB);
                }
            });
        }
        VillainFx.sound(level, start, SoundEvents.BEACON_AMBIENT, 1.5F, 1.8F);
        later(f, now + 20L, () -> {
            float damage = "power".equals(f.stone) ? 45.0F : 30.0F;
            for (Vec3 end : ends) {
                Set<LivingEntity> struck = new HashSet<>();
                List<LivingEntity> line = level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1.0D),
                        entity -> foe(mob, entity) && entity.getBoundingBox().inflate(0.5D).clip(start, end).isPresent());
                line.sort((a, b) -> Double.compare(a.distanceToSqr(start), b.distanceToSqr(start)));
                for (LivingEntity victim : line) {
                    if (struck.size() >= 3) {
                        break;
                    }
                    struck.add(victim);
                    hurt(level, mob, victim, damage, false);
                }
                for (double d = 0.0D; d < start.distanceTo(end); d += 0.5D) {
                    Vec3 at = start.add(end.subtract(start).normalize().scale(d));
                    level.sendParticles("power".equals(f.stone) ? VIOLET : GREEN, at.x, at.y, at.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
                }
                long time = level.getGameTime();
                f.fields.add(new Field(Zone.SIGIL, end, 3.0D, time, time + 120L));
            }
            VillainFx.sound(level, start, SoundEvents.BEACON_POWER_SELECT, 1.5F, 0.6F);
        });
    }

    private static void aegis(ServerLevel level, Fight f, long now) {
        f.shield = 400.0F * f.mob.getMaxHealth() / 3000.0F;
        f.shieldUntil = now + 300L;
        VillainFx.sound(level, f.mob.position(), SoundEvents.BEACON_ACTIVATE, 1.5F, 0.7F);
        VillainFx.ring(level, f.mob.position().add(0.0D, 1.0D, 0.0D), 2.0D, GREEN_RGB);
    }

    private static void emp(ServerLevel level, Fight f, LivingEntity target, long now) {
        Vec3 spot = target.position();
        for (int t = 0; t < 25; t += 3) {
            later(f, now + t, () -> {
                VillainFx.ring(level, spot.add(0.0D, 0.2D, 0.0D), 5.0D, VillainFx.CYAN);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y + 0.3D, spot.z, 4, 0.5D, 0.2D, 0.5D, 0.1D);
            });
        }
        VillainFx.sound(level, spot, SoundEvents.BEACON_AMBIENT, 1.2F, 2.0F);
        later(f, now + 25L, () -> {
            VillainFx.sparks(level, spot.add(0.0D, 0.5D, 0.0D), 50);
            level.sendParticles(ParticleTypes.FLASH, spot.x, spot.y + 0.5D, spot.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            VillainFx.sound(level, spot, SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.6F);
            long time = level.getGameTime();
            for (LivingEntity victim : foes(level, f.mob, spot, 5.0D)) {
                hurt(level, f.mob, victim, 10.0F, false);
                f.grounded.put(victim.getUUID(), time + 120L);
                boolean flying = victim instanceof Player player && (player.getAbilities().flying || player.isFallFlying()) || !victim.onGround();
                if (flying) {
                    victim.setDeltaMovement(victim.getDeltaMovement().x * 0.2D, -1.6D, victim.getDeltaMovement().z * 0.2D);
                    victim.hurtMarked = true;
                }
                if (victim instanceof ServerPlayer player) {
                    VillainWorld.ground(player, 120);
                    if (Loadout.suit(player)) {
                        Loadout.drainSuit(player, 0.25D);
                        VillainFx.line(player, "integrated_superheroes.villains.doom.line.emp", ChatFormatting.GREEN);
                    }
                }
            }
        });
    }

    private static void displace(ServerLevel level, Fight f, LivingEntity target, long now) {
        Mob mob = f.mob;
        Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(2.5D));
        BlockPos pos = BlockPos.containing(behind);
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
            behind = target.position();
        }
        VillainFx.smoke(level, mob.position().add(0.0D, 1.0D, 0.0D), 0.8D);
        level.sendParticles(GREEN, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 20, 0.4D, 0.8D, 0.4D, 0.0D);
        mob.teleportTo(behind.x, behind.y, behind.z);
        mob.lookAt(target, 180.0F, 180.0F);
        level.sendParticles(GREEN, behind.x, behind.y + 1.0D, behind.z, 20, 0.4D, 0.8D, 0.4D, 0.0D);
        VillainFx.sound(level, behind, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.6F);
        f.displaceReadyAt = now + ("space".equals(f.stone) ? 20L : 100L);
    }

    private static void bolt(ServerLevel level, Fight f, LivingEntity target, long now) {
        Mob mob = f.mob;
        for (int t = 0; t < 15; t += 3) {
            later(f, now + t, () -> level.sendParticles(ParticleTypes.WITCH, mob.getX(), mob.getY() + 2.4D, mob.getZ(), 6, 0.3D, 0.2D, 0.3D, 0.0D));
        }
        later(f, now + 15L, () -> {
            if (!target.isAlive()) {
                return;
            }
            strike(level, target.position());
            long time = level.getGameTime();
            boolean grounded = f.grounded.getOrDefault(target.getUUID(), 0L) > time;
            hurt(level, mob, target, grounded ? 44.0F : 22.0F, false);
            LivingEntity next = null;
            double best = 64.0D;
            for (LivingEntity other : foes(level, mob, target.position(), 8.0D)) {
                double d = other.distanceToSqr(target);
                if (other != target && d < best) {
                    best = d;
                    next = other;
                }
            }
            if (next != null) {
                VillainFx.lineBetween(level, target.position().add(0.0D, 1.0D, 0.0D), next.position().add(0.0D, 1.0D, 0.0D), GREEN_RGB);
                boolean nextGrounded = f.grounded.getOrDefault(next.getUUID(), 0L) > time;
                hurt(level, mob, next, nextGrounded ? 26.0F : 13.0F, false);
            }
        });
    }

    private static void strike(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(GREEN, at.x, at.y + 1.0D, at.z, 30, 0.4D, 1.2D, 0.4D, 0.0D);
    }

    private static void hex(ServerLevel level, Fight f, Vec3 at, long now) {
        long fuse = "time".equals(f.stone) ? 20L : 40L;
        f.fields.add(new Field(Zone.HEX, at, 3.5D, now, now + fuse));
        VillainFx.sound(level, at, SoundEvents.ENCHANTMENT_TABLE_USE, 1.5F, 0.5F);
    }

    private static void bind(ServerLevel level, Fight f, LivingEntity target, long now) {
        f.binds.add(new Bind(target.getUUID(), now + ("mind".equals(f.stone) ? 100L : 60L)));
        VillainFx.sound(level, target.position(), SoundEvents.CHAIN_PLACE, 1.5F, 0.5F);
    }

    private static void damp(ServerLevel level, Fight f, LivingEntity target, long now) {
        for (int t = 0; t < 20; t += 4) {
            later(f, now + t, () -> level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 1.0D, target.getZ(), 8, 0.4D, 0.6D, 0.4D, 0.0D));
        }
        later(f, now + 20L, () -> {
            if (target.isAlive() && target.distanceTo(f.mob) < 32.0D && target instanceof ServerPlayer player && Loadout.serum(player)) {
                VillainWorld.suppress(player, 80);
                VillainFx.line(player, "integrated_superheroes.villains.doom.line.damp", ChatFormatting.GREEN);
                VillainFx.soundTo(player, SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.4F);
            }
        });
    }

    private static void tickFields(ServerLevel level, Fight f, long now) {
        if (f.fields.isEmpty()) {
            return;
        }
        List<Field> done = new ArrayList<>();
        for (Field field : new ArrayList<>(f.fields)) {
            if (field.kind() == Zone.SIGIL) {
                if (now % 4L == 0L) {
                    VillainFx.ring(level, field.at().add(0.0D, 0.1D, 0.0D), field.radius(), GREEN_RGB);
                }
                if (now % 10L == 0L) {
                    for (LivingEntity victim : foes(level, f.mob, field.at(), field.radius())) {
                        hurt(level, f.mob, victim, 4.0F, true);
                    }
                }
                if (now >= field.end()) {
                    done.add(field);
                }
            } else {
                if (now % 3L == 0L) {
                    VillainFx.ring(level, field.at().add(0.0D, 0.1D, 0.0D), field.radius(), new Vector3f(0.55F, 0.2F, 0.75F));
                    level.sendParticles(ParticleTypes.ENCHANT, field.at().x, field.at().y + 0.5D, field.at().z, 12, field.radius() * 0.5D, 0.2D, field.radius() * 0.5D, 0.5D);
                }
                if (now >= field.end()) {
                    done.add(field);
                    level.sendParticles(ParticleTypes.EXPLOSION, field.at().x, field.at().y + 0.5D, field.at().z, 2, 1.0D, 0.3D, 1.0D, 0.0D);
                    level.sendParticles(GREEN, field.at().x, field.at().y + 0.5D, field.at().z, 40, field.radius() * 0.5D, 0.6D, field.radius() * 0.5D, 0.0D);
                    VillainFx.sound(level, field.at(), SoundEvents.EVOKER_CAST_SPELL, 1.5F, 0.6F);
                    for (LivingEntity victim : foes(level, f.mob, field.at(), field.radius())) {
                        hurt(level, f.mob, victim, 26.0F, false);
                        victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D, 0.7D, 0.0D));
                        victim.hurtMarked = true;
                    }
                }
            }
        }
        f.fields.removeAll(done);
    }

    private static void tickBinds(ServerLevel level, Fight f, long now) {
        if (f.binds.isEmpty()) {
            return;
        }
        f.binds.removeIf(bind -> now >= bind.until());
        for (Bind bind : f.binds) {
            Entity entity = level.getEntity(bind.target());
            if (!(entity instanceof LivingEntity victim) || !victim.isAlive()) {
                continue;
            }
            Vec3 pull = f.mob.position().subtract(victim.position());
            if (pull.lengthSqr() > 4.0D) {
                victim.setDeltaMovement(victim.getDeltaMovement().scale(0.5D).add(pull.normalize().scale(0.35D)));
                victim.hurtMarked = true;
            }
            if (now % 2L == 0L) {
                Vec3 from = f.mob.position().add(0.0D, 1.2D, 0.0D);
                Vec3 to = victim.position().add(0.0D, 1.0D, 0.0D);
                for (double d = 0.0D; d < from.distanceTo(to); d += 0.6D) {
                    Vec3 at = from.add(to.subtract(from).normalize().scale(d));
                    level.sendParticles(VIOLET, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    private static Mob spawnCopy(ServerLevel level, Fight f, boolean illusion, LivingEntity target) {
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        Vec3 at = f.mob.position().add(Math.cos(angle) * 3.0D, 0.0D, Math.sin(angle) * 3.0D);
        BlockPos pos = BlockPos.containing(at);
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            at = f.mob.position();
        }
        Mob copy = ThematicVillains.spawn(level, BOT, at, target);
        if (copy == null) {
            return null;
        }
        copy.getPersistentData().putUUID(COPY_OF, f.mob.getUUID());
        copy.setCustomName(f.mob.getType().getDescription().copy());
        copy.setCustomNameVisible(false);
        if (illusion) {
            copy.addTag(ILLUSION_TAG);
            level.sendParticles(ParticleTypes.WITCH, at.x, at.y + 1.0D, at.z, 20, 0.3D, 0.8D, 0.3D, 0.0D);
        } else {
            VillainFx.sparks(level, at.add(0.0D, 1.0D, 0.0D), 16);
            VillainFx.sound(level, at, SoundEvents.ANVIL_USE, 0.8F, 0.6F);
        }
        f.copies++;
        return copy;
    }

    private static void populate(ServerLevel level, Mob doom, LivingEntity target) {
        Fight f = fight(doom);
        spawnCopy(level, f, false, target);
        spawnCopy(level, f, false, target);
        spawnCopy(level, f, true, target);
        spawnCopy(level, f, true, target);
    }

    private static boolean startTheft(ServerLevel level, Fight f, long now) {
        if (!f.stone.isEmpty()) {
            return false;
        }
        ServerPlayer victim = null;
        for (ServerPlayer player : VillainFx.near(level, f.mob.position(), 32.0D)) {
            if (!player.isCreative() && !player.isSpectator() && !InfinityGauntletStones.installedStoneKeys(gauntlet(player)).isEmpty()) {
                victim = player;
                break;
            }
        }
        if (victim == null) {
            return false;
        }
        f.channel = new Channel(true, victim.getUUID(), now + 100L, 200.0F);
        f.shield = 0.0F;
        VillainFx.line(level, f.mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.theft_start", ChatFormatting.GREEN);
        VillainFx.sound(level, f.mob.position(), SoundEvents.BEACON_ACTIVATE, 1.5F, 1.4F);
        return true;
    }

    private static void startAscendant(ServerLevel level, Fight f, long now) {
        f.channel = new Channel(false, null, now + 120L, 250.0F);
        f.shield = 0.0F;
        f.binds.clear();
        VillainFx.title(level, f.mob.position(), 48.0D, Component.empty(),
                Component.translatable("integrated_superheroes.villains.doom.subtitle.ascends").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        VillainFx.sound(level, f.mob.position(), SoundEvents.WITHER_SPAWN, 1.2F, 0.7F);
    }

    private static void tickChannel(ServerLevel level, Fight f, long now) {
        Channel channel = f.channel;
        Mob mob = f.mob;
        if (channel.dealt >= channel.needed) {
            f.channel = null;
            f.staggerUntil = now + (channel.theft ? 60L : 80L);
            f.nextPairAt = Math.max(f.nextPairAt, f.staggerUntil + 20L);
            VillainFx.line(level, mob.position(), 48.0D, channel.theft ? "integrated_superheroes.villains.doom.line.theft_broken"
                    : "integrated_superheroes.villains.doom.line.ascend_broken", ChatFormatting.GREEN);
            VillainFx.sound(level, mob.position(), SoundEvents.SHIELD_BREAK, 2.0F, 0.6F);
            return;
        }
        if (channel.theft) {
            Entity entity = level.getEntity(channel.target);
            if (!(entity instanceof ServerPlayer victim) || !victim.isAlive() || victim.distanceTo(mob) > 40.0D) {
                f.channel = null;
                return;
            }
            if (now % 2L == 0L) {
                Vec3 from = mob.position().add(0.0D, 1.4D, 0.0D);
                Vec3 to = victim.position().add(0.0D, 1.0D, 0.0D);
                for (double d = 0.0D; d < from.distanceTo(to); d += 0.5D) {
                    Vec3 at = from.add(to.subtract(from).normalize().scale(d));
                    level.sendParticles(VIOLET, at.x, at.y, at.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
            }
            if (now >= channel.until) {
                f.channel = null;
                steal(level, f, victim);
            }
            return;
        }
        if (now % 2L == 0L) {
            level.sendParticles(GREEN, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 10, 0.6D, 1.2D, 0.6D, 0.05D);
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 2.5D, mob.getZ(), 3, 1.5D, 0.5D, 1.5D, 0.02D);
        }
        if (now >= channel.until) {
            f.channel = null;
            ascend(level, f);
        }
    }

    private static void steal(ServerLevel level, Fight f, ServerPlayer victim) {
        ItemStack gauntlet = gauntlet(victim);
        List<String> keys = InfinityGauntletStones.installedStoneKeys(gauntlet);
        if (keys.isEmpty()) {
            return;
        }
        String key = keys.get(level.random.nextInt(keys.size()));
        ItemStack stone = InfinityGauntletStones.removeStone(gauntlet, key);
        if (stone.isEmpty()) {
            return;
        }
        f.stone = key;
        f.stoneOwner = victim.getUUID();
        data(f.mob).put("StoneItem", stone.save(level.registryAccess()));
        f.save();
        VillainFx.line(level, f.mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.theft_done", ChatFormatting.GREEN);
        VillainFx.line(victim, "integrated_superheroes.villains.doom.line.stone_taken." + key, ChatFormatting.GRAY);
        VillainFx.sound(level, f.mob.position(), SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.6F);
    }

    private static void ascend(ServerLevel level, Fight f) {
        Mob mob = f.mob;
        double radius = f.ring != null ? (f.phase == 1 ? 12.0D : 9.0D) + 4.0D : 16.0D;
        Vec3 center = f.ring != null ? f.ring : mob.position();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        VillainFx.ring(level, center.add(0.0D, 0.3D, 0.0D), radius, GREEN_RGB);
        VillainFx.sound(level, mob.position(), SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
        for (LivingEntity victim : foes(level, mob, center, radius)) {
            strike(level, victim.position());
            float max = victim.getMaxHealth();
            float amount = max * 0.75F;
            if (victim.getHealth() >= max * 0.8F) {
                amount = Math.min(amount, victim.getHealth() - 4.0F);
            }
            if (amount > 0.0F) {
                victim.invulnerableTime = 0;
                victim.hurt(level.damageSources().indirectMagic(mob, mob), amount);
            }
        }
        mob.heal(mob.getMaxHealth() * 0.10F);
        f.staggerUntil = level.getGameTime() + 30L;
    }

    private static ItemStack gauntlet(Player player) {
        ItemStack held = InfinityGauntletStones.equippedGauntlet(player);
        if (!held.isEmpty()) {
            return held;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (InfinityGauntletStones.isGauntlet(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    static void onDamage(LivingDamageEvent.Pre event, Mob mob) {
        Fight f = fight(mob);
        ServerLevel level = (ServerLevel) mob.level();
        long now = level.getGameTime();
        float amount = event.getNewDamage();
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer player && f.participants.add(player.getUUID())) {
            f.save();
        }
        Entity direct = event.getSource().getDirectEntity();
        boolean ranged = direct != null && direct != source;
        if (f.copies > 0 && f.phase == 0) {
            amount *= 0.4F;
            if (now >= f.swapReadyAt) {
                f.swapReadyAt = now + 80L;
                swap(level, f);
            }
        }
        if (f.shield > 0.0F && now < f.shieldUntil && f.channel == null) {
            f.shield -= ranged ? amount * 0.2F : amount;
            level.sendParticles(GREEN, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 6, 0.6D, 0.6D, 0.6D, 0.0D);
            if (f.shield <= 0.0F) {
                f.shield = 0.0F;
                f.staggerUntil = now + 60L;
                f.nextPairAt = Math.max(f.nextPairAt, f.staggerUntil + 10L);
                VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.aegis_broken", ChatFormatting.GREEN);
                VillainFx.sound(level, mob.position(), SoundEvents.SHIELD_BREAK, 2.0F, 0.5F);
            }
            event.setNewDamage(0.0F);
            return;
        }
        if (f.channel != null) {
            f.channel.dealt += Math.min(amount, VillainConfig.DOOM_PER_HIT_CAP.get().floatValue());
        }
        event.setNewDamage(BossKit.cap(f.hits, mob, amount, now, now < f.staggerUntil,
                VillainConfig.DOOM_PER_HIT_CAP.get(), VillainConfig.DOOM_DPS_CAP.get()));
    }

    private static void swap(ServerLevel level, Fight f) {
        List<Mob> copies = copies(level, f.mob);
        if (copies.isEmpty()) {
            return;
        }
        Mob copy = copies.get(level.random.nextInt(copies.size()));
        Vec3 doomAt = f.mob.position();
        Vec3 copyAt = copy.position();
        f.mob.teleportTo(copyAt.x, copyAt.y, copyAt.z);
        copy.teleportTo(doomAt.x, doomAt.y, doomAt.z);
        level.sendParticles(GREEN, doomAt.x, doomAt.y + 1.0D, doomAt.z, 16, 0.3D, 0.8D, 0.3D, 0.0D);
        level.sendParticles(GREEN, copyAt.x, copyAt.y + 1.0D, copyAt.z, 16, 0.3D, 0.8D, 0.3D, 0.0D);
        VillainFx.sound(level, copyAt, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.8F);
        if (level.random.nextFloat() < 0.3F) {
            VillainFx.line(level, copyAt, 48.0D, "integrated_superheroes.villains.doom.line.swap", ChatFormatting.GREEN);
        }
    }

    static boolean onCopyDamage(LivingDamageEvent.Pre event) {
        LivingEntity copy = event.getEntity();
        if (!isCopy(copy) || !(copy.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!copy.getTags().contains(ILLUSION_TAG)) {
            return true;
        }
        event.setNewDamage(0.0F);
        int hits = copy.getPersistentData().getInt(COPY_HITS) + 1;
        copy.getPersistentData().putInt(COPY_HITS, hits);
        Entity owner = level.getEntity(copy.getPersistentData().getUUID(COPY_OF));
        boolean reality = owner instanceof Mob doom && "reality".equals(fight(doom).stone);
        if (hits >= (reality ? 2 : 1)) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, copy.getX(), copy.getY() + 1.0D, copy.getZ(), 30, 0.3D, 0.8D, 0.3D, 0.05D);
            level.sendParticles(GREEN, copy.getX(), copy.getY() + 1.0D, copy.getZ(), 20, 0.3D, 0.8D, 0.3D, 0.0D);
            VillainFx.sound(level, copy.position(), SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.6F);
            copy.discard();
            if (owner instanceof Mob doom) {
                firstCopyLine(level, fight(doom));
            }
        }
        return true;
    }

    private static void firstCopyLine(ServerLevel level, Fight f) {
        if (!f.firstCopy) {
            f.firstCopy = true;
            f.save();
            VillainFx.line(level, f.mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.copy", ChatFormatting.GREEN);
        }
    }

    public static boolean snapped(LivingEntity target) {
        if (!on() || !(target instanceof Mob mob) || !isDoom(mob) || !(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        Fight f = fight(mob);
        mob.setHealth(Math.max(1.0F, mob.getHealth() - 150.0F));
        f.shield = 400.0F * mob.getMaxHealth() / 3000.0F;
        f.shieldUntil = level.getGameTime() + 300L;
        for (Mob copy : copies(level, mob)) {
            copy.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
        }
        VillainFx.line(level, mob.position(), 48.0D, "integrated_superheroes.villains.doom.line.snap", ChatFormatting.GREEN);
        VillainFx.ring(level, mob.position().add(0.0D, 1.0D, 0.0D), 2.0D, GREEN_RGB);
        return true;
    }

    static void onDeath(LivingDeathEvent event, ServerLevel level) {
        LivingEntity entity = event.getEntity();
        if (isCopy(entity)) {
            Entity owner = level.getEntity(entity.getPersistentData().getUUID(COPY_OF));
            if (owner instanceof Mob doom && doom.isAlive() && !entity.getTags().contains(ILLUSION_TAG)) {
                Fight f = fight(doom);
                VillainFx.sparks(level, entity.position().add(0.0D, 1.0D, 0.0D), 30);
                firstCopyLine(level, f);
                if (level.random.nextBoolean()) {
                    hex(level, f, entity.position(), level.getGameTime());
                }
                if ("soul".equals(f.stone)) {
                    doom.heal(doom.getMaxHealth() * 0.05F);
                }
            }
            return;
        }
        if (!(entity instanceof Mob mob) || !isDoom(mob)) {
            return;
        }
        Fight f = fight(mob);
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            f.participants.add(killer.getUUID());
        }
        ItemStack stone = takeStone(level, mob);
        if (!stone.isEmpty()) {
            ItemEntity item = new ItemEntity(level, mob.getX(), mob.getY(0.5D), mob.getZ(), stone);
            item.setUnlimitedLifetime();
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        for (Mob copy : copies(level, mob)) {
            copy.discard();
        }
        if (f.decoy) {
            VillainFx.line(level, mob.position(), 64.0D, "integrated_superheroes.villains.doom.line.decoy_reveal", ChatFormatting.GRAY);
            VillainFx.sparks(level, mob.position().add(0.0D, 1.2D, 0.0D), 80);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1.2D, mob.getZ(), 20, 0.3D, 0.5D, 0.3D, 0.02D);
            VillainFx.sound(level, mob.position(), SoundEvents.IRON_GOLEM_DEATH, 1.5F, 0.8F);
        } else {
            VillainFx.line(level, mob.position(), 64.0D, "integrated_superheroes.villains.doom.line.death", ChatFormatting.GREEN);
            level.sendParticles(GREEN, mob.getX(), mob.getY() + 1.2D, mob.getZ(), 60, 0.5D, 1.0D, 0.5D, 0.0D);
        }
        for (UUID id : f.participants) {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) {
                CompoundTag tag = persisted(player);
                if (f.decoy) {
                    tag.putBoolean(DECOY_DONE, true);
                    tag.putBoolean(PENDING, true);
                    Villains.award(player, IntegratedSuperheroes.id("villains/doom_decoy"));
                } else {
                    tag.putBoolean(BEATEN, true);
                    if (!tag.getBoolean(DECOY_DONE)) {
                        tag.putBoolean(DECOY_DONE, true);
                        tag.putBoolean(PENDING, false);
                    }
                    Villains.award(player, IntegratedSuperheroes.id("villains/doom_decoy"));
                    Villains.award(player, IntegratedSuperheroes.id("villains/doom"));
                }
            }
        }
    }

    static void onDrops(LivingDropsEvent event, ServerLevel level) {
        LivingEntity entity = event.getEntity();
        if (isCopy(entity)) {
            event.getDrops().clear();
            if (!entity.getTags().contains(ILLUSION_TAG) && event.getSource().getEntity() instanceof Player) {
                add(event, level, entity, new ItemStack(VillainItems.DOOMBOT_CIRCUITRY.get()), null);
            }
            return;
        }
        if (!(entity instanceof Mob mob) || !isDoom(mob)) {
            return;
        }
        Fight f = fight(mob);
        for (UUID id : f.participants) {
            if (!(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || player.distanceTo(mob) > 96.0D) {
                continue;
            }
            if (f.decoy) {
                add(event, level, mob, new ItemStack(VillainItems.DOOMBOT_CIRCUITRY.get(), 3), id);
            } else {
                add(event, level, mob, new ItemStack(VillainItems.DOOMBOT_CIRCUITRY.get(), 2), id);
                add(event, level, mob, new ItemStack(VillainItems.LATVERIAN_SIGIL.get(), 3), id);
                CompoundTag tag = persisted(player);
                if (!tag.getBoolean(BOOKS)) {
                    tag.putBoolean(BOOKS, true);
                    Item books = BuiltInRegistries.ITEM.get(ResourceLocation.parse("thematic:cover_books_of_doom"));
                    if (books != Items.AIR) {
                        add(event, level, mob, new ItemStack(books), id);
                    }
                }
            }
        }
        add(event, level, mob, new ItemStack(BossKit.item("thematic:cover_dr_doom")), null);
        add(event, level, mob, BossKit.randomPoster(level), null);
    }

    private static void add(LivingDropsEvent event, ServerLevel level, LivingEntity at, ItemStack stack, UUID owner) {
        BossKit.drop(event, level, at, stack, owner);
    }

    private static ItemStack takeStone(ServerLevel level, Mob mob) {
        CompoundTag tag = data(mob);
        if (!tag.contains("StoneItem", Tag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        ItemStack stone = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("StoneItem"));
        tag.remove("StoneItem");
        Fight f = fight(mob);
        f.stone = "";
        f.stoneOwner = null;
        f.save();
        return stone;
    }

    static void onRemoved(ServerLevel level, Mob mob) {
        Fight f = FIGHTS.remove(mob);
        if (f == null) {
            f = new Fight(mob);
        }
        UUID owner = f.stoneOwner;
        ItemStack stone = takeStone(level, mob);
        if (!stone.isEmpty()) {
            ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
            if (player != null && player.isAlive()) {
                if (!player.getInventory().add(stone)) {
                    player.drop(stone, false);
                }
                VillainFx.line(player, "integrated_superheroes.villains.doom.line.stone_returned", ChatFormatting.GRAY);
            } else {
                ItemEntity item = new ItemEntity(level, mob.getX(), mob.getY() + 0.2D, mob.getZ(), stone);
                item.setUnlimitedLifetime();
                level.addFreshEntity(item);
            }
        }
        for (Mob copy : copies(level, mob)) {
            copy.discard();
        }
        Set<UUID> people = new HashSet<>(f.participants);
        if (data(mob).hasUUID("Summoner")) {
            people.add(data(mob).getUUID("Summoner"));
        }
        for (UUID id : people) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                persisted(player).putBoolean(PENDING, true);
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
            if ((now + player.getId() * 20L) % 200L != 0L || ARRIVING.contains(player.getUUID())) {
                continue;
            }
            if (!persisted(player).getBoolean(PENDING) || !player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            if (!level.isNight()) {
                continue;
            }
            if (!level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(256.0D), DoomBoss::isDoom).isEmpty()) {
                continue;
            }
            CompoundTag tag = persisted(player);
            boolean impatient = tag.getInt(WAITED) >= PATIENCE_CHECKS;
            Vec3 at = level.canSeeSky(player.blockPosition().above()) || impatient
                    ? ThematicVillains.surfaceSpot(level, player.position(), 24.0D, 40.0D) : null;
            if (at == null && impatient) {
                at = ThematicVillains.surfaceSpot(level, player.position(), 6.0D, 14.0D);
                if (at == null) {
                    at = player.position().add(6.0D, 0.0D, 0.0D);
                }
            }
            if (at == null) {
                tag.putInt(WAITED, tag.getInt(WAITED) + 1);
                continue;
            }
            arrive(level, player, at);
        }
    }

    private static void arrive(ServerLevel level, ServerPlayer player, Vec3 at) {
        UUID id = player.getUUID();
        ARRIVING.add(id);
        VillainFx.line(player, "integrated_superheroes.villains.doom.line.arrival", ChatFormatting.GRAY);
        for (int t = 0; t < 100; t += 20) {
            int step = t;
            VillainWorld.later(level, step, () -> {
                level.sendParticles(GREEN, at.x, at.y + 2.0D, at.z, 60, 1.5D, 2.0D, 1.5D, 0.0D);
                level.playSound(null, BlockPos.containing(at), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 3.0F, 0.6F + step * 0.004F);
            });
        }
        VillainWorld.later(level, 100, () -> {
            ARRIVING.remove(id);
            if (!player.isAlive() || player.level() != level) {
                return;
            }
            boolean real = persisted(player).getBoolean(DECOY_DONE);
            strike(level, at);
            Mob doom = ThematicVillains.spawn(level, real ? DOOM : DECOY, at, player);
            if (doom == null) {
                IntegratedSuperheroes.LOGGER.warn("Doom could not spawn near {} at {}", player.getGameProfile().getName(), at);
                return;
            }
            persisted(player).putBoolean(PENDING, false);
            persisted(player).remove(WAITED);
            data(doom).putUUID("Summoner", id);
            populate(level, doom, player);
        });
    }

    public static void summon(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 at = ThematicVillains.surfaceSpot(level, player.position(), 12.0D, 20.0D);
        arrive(level, player, at == null ? player.position().add(6.0D, 0.0D, 0.0D) : at);
    }

    private static void pend(ServerPlayer player) {
        if (on()) {
            persisted(player).putBoolean(PENDING, true);
        }
    }

    private static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && VillainConfig.SPEC.isLoaded()
                && VillainConfig.DOOM_ARRIVAL_TRIGGERS.get().contains(event.getAdvancement().id().toString())) {
            pend(player);
        }
    }

    private static void onGauntletCompleted(GauntletCompletedEvent event) {
        if (VillainConfig.SPEC.isLoaded() && VillainConfig.DOOM_ARRIVAL_TRIGGERS.get().contains("gauntlet_complete")
                && !persisted(event.getPlayer()).getBoolean(BEATEN)) {
            pend(event.getPlayer());
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(VillainItems.DOOMBOT_CIRCUITRY.get()) || !(event.getEntity() instanceof ServerPlayer player) || !on()) {
            return;
        }
        CompoundTag tag = persisted(player);
        if (!tag.getBoolean(BEATEN) || tag.getBoolean(PENDING)) {
            return;
        }
        tag.putBoolean(PENDING, true);
        if (!player.isCreative()) {
            event.getItemStack().shrink(1);
        }
        VillainFx.line(player, "integrated_superheroes.villains.doom.line.rematch", ChatFormatting.GRAY);
        VillainFx.soundTo(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 0.5F);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
