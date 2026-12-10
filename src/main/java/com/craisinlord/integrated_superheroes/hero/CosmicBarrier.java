package com.craisinlord.integrated_superheroes.hero;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class CosmicBarrier {
    private static final int COLOR = 0xD8E6FF;
    private static final String REFLECT_ADVANCEMENT = "fantastic_four/silver_surfer/return_to_sender";
    private static final Map<UUID, Long> ACTIVE = ServerState.map(new HashMap<>());
    private static boolean registered;

    private CosmicBarrier() {
    }

    static void register() {
        if (registered) {
            return;
        }
        registered = true;
        NeoForge.EVENT_BUS.addListener(CosmicBarrier::onProjectile);
        NeoForge.EVENT_BUS.addListener(CosmicBarrier::onDamage);
        HeroCaster.onTick(CosmicBarrier::tick);
        HeroCaster.onCleanup(caster -> ACTIVE.remove(caster.getUUID()));
    }

    static boolean active(LivingEntity entity) {
        Long until = ACTIVE.get(entity.getUUID());
        return until != null && entity.level().getGameTime() < until;
    }

    static double raise(LivingEntity caster) {
        if (active(caster)) {
            return 0.0D;
        }
        ACTIVE.put(caster.getUUID(), caster.level().getGameTime() + Math.round(SilverSurferConfig.BARRIER_SECONDS.get() * 20.0D));
        ServerLevel level = HeroCaster.level(caster);
        Vec3 center = caster.position().add(0.0D, caster.getBbHeight() * 0.5D, 0.0D);
        ParticleOptions glow = SerumKit.glow(caster, COLOR, 1.2F);
        SerumKit.ring(level, center, glow, 1.2D, 20);
        SerumKit.ring(level, center, ParticleTypes.END_ROD, SilverSurferConfig.BARRIER_RADIUS.get(), 28);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        HeroFx.play(caster, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.5F);
        HeroFx.play(caster, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.8F);
        return SilverSurferConfig.BARRIER_COOLDOWN.get();
    }

    static void clear(LivingEntity entity) {
        ACTIVE.remove(entity.getUUID());
    }

    static void tick(LivingEntity caster) {
        Long until = ACTIVE.get(caster.getUUID());
        if (until == null) {
            return;
        }
        if (caster.level().getGameTime() >= until || !caster.isAlive()) {
            ACTIVE.remove(caster.getUUID());
            HeroFx.play(caster, SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F, 1.4F);
            return;
        }
        ServerLevel level = HeroCaster.level(caster);
        Vec3 center = caster.position().add(0.0D, caster.getBbHeight() * 0.5D, 0.0D);
        if (caster.tickCount % 3 == 0) {
            shell(level, caster, center);
        }
        if (caster.tickCount % 2 != 0) {
            return;
        }
        double radius = SilverSurferConfig.BARRIER_RADIUS.get();
        double knockback = SilverSurferConfig.BARRIER_KNOCKBACK.get();
        if (knockback <= 0.0D) {
            return;
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(radius),
                entity -> entity.distanceToSqr(caster) <= radius * radius && affects(caster, entity))) {
            SerumKit.push(target, caster.position(), knockback, 0.2D);
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 3, 0.2D, 0.3D, 0.2D, 0.04D);
        }
    }

    private static void shell(ServerLevel level, LivingEntity caster, Vec3 center) {
        double radius = Math.max(caster.getBbWidth(), caster.getBbHeight() * 0.6D) + 0.4D;
        float spin = caster.tickCount * 0.35F;
        for (int i = 0; i < 10; i++) {
            double theta = spin + Math.PI * 2.0D * i / 10.0D;
            double phi = Math.acos(1.0D - 2.0D * ((i * 0.618D + caster.tickCount * 0.07D) % 1.0D));
            double x = Math.sin(phi) * Math.cos(theta) * radius;
            double y = Math.cos(phi) * radius;
            double z = Math.sin(phi) * Math.sin(theta) * radius;
            level.sendParticles(ParticleTypes.END_ROD, center.x + x, center.y + y, center.z + z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        SerumKit.ring(level, center.add(0.0D, Math.sin(spin) * radius * 0.6D, 0.0D), HeroAbilities.emissive(COLOR, 0.8F), radius, 14);
    }

    private static boolean affects(LivingEntity caster, LivingEntity entity) {
        return caster instanceof ServerPlayer player ? KineticBurst.affects(player, entity) : HeroCaster.foe(caster, entity);
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!ACTIVE.containsKey(entity.getUUID()) || !active(entity)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_PROJECTILE)) {
            return;
        }
        Entity attacker = source.getEntity();
        if (attacker != null && attacker == source.getDirectEntity() && attacker != entity) {
            event.setAmount(event.getAmount() * SilverSurferConfig.BARRIER_MELEE_MULTIPLIER.get().floatValue());
            Vec3 at = entity.getBoundingBox().getCenter();
            HeroCaster.level(entity).sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, 0.3D, 0.4D, 0.3D, 0.05D);
        }
    }

    private static void onProjectile(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
                || target.level().isClientSide()) {
            return;
        }
        Projectile projectile = event.getProjectile();
        if (projectile.getOwner() == target) {
            return;
        }
        if (active(target)) {
            event.setCanceled(true);
            reflect(projectile, target, true);
            return;
        }
        if (target instanceof ServerPlayer player && SilverSurferPower.isSurfer(player) && SurferBoardController.riding(player)
                && inFront(player, projectile.position()) && player.getRandom().nextDouble() < SilverSurferConfig.GLANCE_CHANCE.get()) {
            event.setCanceled(true);
            reflect(projectile, player, false);
        }
    }

    private static void reflect(Projectile projectile, LivingEntity target, boolean aimed) {
        Vec3 motion = projectile.getDeltaMovement();
        Entity shooter = projectile.getOwner();
        if (aimed && shooter != null && shooter.isAlive() && shooter.level() == projectile.level()
                && shooter.distanceToSqr(projectile) < 64.0D * 64.0D) {
            Vec3 to = shooter.getBoundingBox().getCenter().subtract(projectile.position());
            double speed = Math.max(0.8D, motion.length());
            projectile.setDeltaMovement(to.normalize().scale(speed));
        } else {
            projectile.setDeltaMovement(motion.scale(-0.8D));
        }
        projectile.setOwner(target);
        projectile.hurtMarked = true;
        projectile.hasImpulse = true;
        ServerLevel level = HeroCaster.level(target);
        level.sendParticles(ParticleTypes.END_ROD, projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.15D, 0.15D, 0.15D, 0.12D);
        level.sendParticles(ParticleTypes.CRIT, projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.2D);
        HeroFx.play(target, SoundEvents.AMETHYST_BLOCK_HIT, 1.0F, 1.6F);
        if (target instanceof ServerPlayer player) {
            HeroAdvancements.count(player, REFLECT_ADVANCEMENT, 1.0D, 25.0D);
        }
    }

    private static boolean inFront(Player player, Vec3 from) {
        Vec3 to = from.subtract(player.getEyePosition());
        Vec3 flat = new Vec3(to.x, 0.0D, to.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            return true;
        }
        Vec3 look = player.getLookAngle();
        return flat.normalize().dot(new Vec3(look.x, 0.0D, look.z).normalize()) > 0.2D;
    }
}
