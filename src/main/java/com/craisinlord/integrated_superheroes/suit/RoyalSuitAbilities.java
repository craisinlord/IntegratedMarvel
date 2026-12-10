package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.compat.IceAndFireCharges;
import com.craisinlord.integrated_superheroes.compat.ModCompat;
import com.craisinlord.integrated_superheroes.compat.RoyalSuitAntarchy;
import com.craisinlord.integrated_superheroes.hero.HeroAbilities;
import com.craisinlord.integrated_superheroes.hero.HeroCaster;
import com.craisinlord.integrated_superheroes.villain.VillainWorld;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = IntegratedSuperheroes.MODID)
public final class RoyalSuitAbilities {
    private static final Map<UUID, Aegis> AEGIS = new HashMap<>();
    private static final Map<UUID, Long> CROWN = new HashMap<>();
    private static final Map<UUID, Float> CROWN_BONUS = new HashMap<>();
    private static final String CROWN_DAMAGE = "integrated_superheroes_crown_reflect";

    private RoyalSuitAbilities() {
    }

    private static final class Aegis {
        final long until;
        float stored;

        Aegis(long until) {
            this.until = until;
        }
    }

    private static Vec3 aimPoint(LivingEntity caster, double range) {
        LivingEntity target = SuitTargeting.crosshair(caster, range);
        if (target != null) {
            return target.position();
        }
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(range));
        HitResult block = caster.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return block.getType() != HitResult.Type.MISS ? block.getLocation() : end;
    }

    static SuitAbility.Result singularityRound(SuitContext context) {
        LivingEntity caster = context.caster();
        if (!ModCompat.ANTARCHY) {
            return SuitAbility.Result.FAILED;
        }
        ServerLevel level = HeroCaster.level(caster);
        Vec3 point = aimPoint(caster, SuitAbilityConfig.SINGULARITY_RANGE.get()).add(0.0D, 2.0D, 0.0D);
        HeroAbilities.particleLine(level, caster.getEyePosition().add(0.0D, -0.3D, 0.0D), point, ParticleTypes.REVERSE_PORTAL, 0.4D);
        RoyalSuitAntarchy.singularity(level, point, caster, SuitAbilityConfig.SINGULARITY_RADIUS.get(),
                SuitAbilityConfig.SINGULARITY_TICKS.get(), context.damage(SuitAbilityConfig.SINGULARITY), SuitAbilityConfig.SINGULARITY_PULL.get());
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.5F, 0.6F);
        level.playSound(null, point.x, point.y, point.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 2.0F, 0.5F);
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result temporalDilation(SuitContext context) {
        LivingEntity caster = context.caster();
        if (!ModCompat.ANTARCHY) {
            return SuitAbility.Result.FAILED;
        }
        ServerLevel level = HeroCaster.level(caster);
        RoyalSuitAntarchy.chronosphere(level, caster, SuitAbilityConfig.DILATION_RADIUS.get(), SuitAbilityConfig.DILATION_RATE.get(),
                SuitAbilityConfig.DILATION_TICKS.get());
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 0.4F);
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result graviticUpheaval(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        double radius = SuitAbilityConfig.UPHEAVAL_RADIUS.get();
        int lift = SuitAbilityConfig.UPHEAVAL_LIFT_TICKS.get();
        Vec3 center = caster.position();
        List<LivingEntity> lifted = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> SuitTargeting.canHit(caster, entity) && entity.distanceToSqr(center) <= radius * radius);
        if (lifted.isEmpty()) {
            HeroCaster.message(caster, net.minecraft.network.chat.Component.literal("§cNothing to lift"));
            return SuitAbility.Result.FAILED;
        }
        for (LivingEntity target : lifted) {
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, lift, 6, false, false));
            target.setDeltaMovement(target.getDeltaMovement().x, 0.9D, target.getDeltaMovement().z);
            target.hurtMarked = true;
        }
        ring(level, center, radius, ParticleTypes.REVERSE_PORTAL, 64);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1.2F, 1.4F);
        float damage = context.damage(SuitAbilityConfig.UPHEAVAL);
        List<UUID> ids = lifted.stream().map(LivingEntity::getUUID).toList();
        VillainWorld.later(level, lift, () -> {
            for (UUID id : ids) {
                if (level.getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                    target.removeEffect(MobEffects.LEVITATION);
                    target.setDeltaMovement(0.0D, -4.0D, 0.0D);
                    target.hurtMarked = true;
                }
            }
            level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5F, 0.6F);
        });
        VillainWorld.later(level, lift + 6, () -> {
            LivingEntity owner = level.getEntity(caster.getUUID()) instanceof LivingEntity living ? living : null;
            if (owner == null) {
                return;
            }
            for (UUID id : ids) {
                if (level.getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                    target.invulnerableTime = 0;
                    HeroAbilities.runAsSuitDamage(() -> target.hurt(SuitTargeting.attack(owner), damage));
                    level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(), target.getZ(), 2, 0.6D, 0.2D, 0.6D, 0.0D);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + 0.5D, target.getZ(), 30, 1.0D, 0.4D, 1.0D, 0.3D);
                }
            }
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.6F);
        });
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result triHeadVolley(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        float damage = context.damage(SuitAbilityConfig.TRI_HEAD_VOLLEY);

        AbstractHurtingProjectile fire = ModCompat.ICE_AND_FIRE
                ? IceAndFireCharges.fire(level)
                : new SmallFireball(level, caster, caster.getLookAngle());
        SuitIntegrationAbilities.fireCharge(context, fire, "fire", SuitAbilityConfig.TRI_HEAD_VOLLEY, SoundEvents.BLAZE_SHOOT);

        LivingEntity first = SuitTargeting.crosshair(caster, 48.0D);
        Vec3 strike = first != null ? first.position() : aimPoint(caster, 48.0D);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(strike.x, strike.y, strike.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        HeroAbilities.particleLine(level, caster.getEyePosition().add(0.0D, -0.3D, 0.0D), strike.add(0.0D, 1.0D, 0.0D), ParticleTypes.ELECTRIC_SPARK, 0.4D);
        if (first != null) {
            chainLightning(level, caster, first, damage, SuitAbilityConfig.VOLLEY_CHAIN_TARGETS.get());
        }

        int spikes = SuitAbilityConfig.VOLLEY_ICE_SPIKES.get();
        if (ModCompat.ANTARCHY) {
            for (int i = 0; i < spikes; i++) {
                double angle = Mth.TWO_PI * i / spikes;
                double distance = i == 0 ? 0.0D : 2.5D;
                Vec3 at = strike.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
                RoyalSuitAntarchy.iceSpike(level, at, caster, damage * 0.6F, 2.5D, 80);
            }
        } else {
            level.sendParticles(ParticleTypes.SNOWFLAKE, strike.x, strike.y + 0.5D, strike.z, 40, 1.5D, 0.5D, 1.5D, 0.05D);
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
        level.playSound(null, strike.x, strike.y, strike.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        return SuitAbility.Result.FIRED;
    }

    private static void chainLightning(ServerLevel level, LivingEntity owner, LivingEntity first, float damage, int jumps) {
        Set<UUID> hit = new HashSet<>();
        LivingEntity current = first;
        double range = SuitAbilityConfig.ARC_CHAIN_RANGE.get();
        for (int i = 0; i <= jumps && current != null; i++) {
            LivingEntity target = current;
            hit.add(target.getUUID());
            target.invulnerableTime = 0;
            HeroAbilities.runAsSuitDamage(() -> target.hurt(SuitTargeting.attack(owner), damage));
            LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(range),
                            entity -> !hit.contains(entity.getUUID()) && SuitTargeting.canHit(owner, entity) && entity.distanceToSqr(target) <= range * range)
                    .stream()
                    .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(target)))
                    .orElse(null);
            if (next != null) {
                HeroAbilities.particleLine(level, target.getBoundingBox().getCenter(), next.getBoundingBox().getCenter(), ParticleTypes.ELECTRIC_SPARK, 0.3D);
            }
            current = next;
        }
    }

    static SuitAbility.Result sovereignAegis(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        int ticks = SuitAbilityConfig.AEGIS_TICKS.get();
        AEGIS.put(caster.getUUID(), new Aegis(level.getGameTime() + ticks));
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 0.6F);
        float base = context.damage(SuitAbilityConfig.AEGIS);
        UUID id = caster.getUUID();
        for (int t = 5; t < ticks; t += 5) {
            VillainWorld.later(level, t, () -> {
                if (level.getEntity(id) instanceof LivingEntity owner && AEGIS.containsKey(id)) {
                    ring(level, owner.position().add(0.0D, 1.0D, 0.0D), 1.6D, ParticleTypes.END_ROD, 16);
                }
            });
        }
        VillainWorld.later(level, ticks, () -> {
            Aegis aegis = AEGIS.remove(id);
            if (aegis == null || !(level.getEntity(id) instanceof LivingEntity owner) || !owner.isAlive()) {
                return;
            }
            releaseAegis(level, owner, base + aegis.stored * SuitAbilityConfig.AEGIS_RETURN.get().floatValue());
        });
        return SuitAbility.Result.FIRED;
    }

    private static void releaseAegis(ServerLevel level, LivingEntity owner, float damage) {
        double radius = SuitAbilityConfig.AEGIS_RADIUS.get();
        Vec3 center = owner.position();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> SuitTargeting.canHit(owner, entity) && entity.distanceToSqr(center) <= radius * radius)) {
            target.invulnerableTime = 0;
            HeroAbilities.runAsSuitDamage(() -> target.hurt(SuitTargeting.attack(owner), damage));
            Vec3 push = target.position().subtract(center).normalize().scale(1.6D);
            target.setDeltaMovement(push.x, 0.6D, push.z);
            target.hurtMarked = true;
            target.setRemainingFireTicks(100);
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 60));
        }
        List<ParticleOptions> particles = new ArrayList<>(List.of(ParticleTypes.FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.ELECTRIC_SPARK));
        for (int i = 0; i < particles.size(); i++) {
            ring(level, center.add(0.0D, 0.4D + i * 0.5D, 0.0D), radius * (0.6D + i * 0.2D), particles.get(i), 72);
        }
        level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 1.0D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.8F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    static SuitAbility.Result skyIsMine(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        int ticks = SuitAbilityConfig.SKY_TICKS.get();
        double radius = SuitAbilityConfig.SKY_RADIUS.get();
        float damage = context.damage(SuitAbilityConfig.SKY_IS_MINE);
        UUID id = caster.getUUID();
        Set<UUID> slammed = new HashSet<>();
        caster.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, ticks, 0, false, false, false));
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5F, 1.4F);
        ring(level, caster.position().add(0.0D, 1.0D, 0.0D), 3.0D, ParticleTypes.END_ROD, 40);
        for (int t = 0; t <= ticks; t += 4) {
            VillainWorld.later(level, t, () -> {
                if (!(level.getEntity(id) instanceof LivingEntity owner) || !owner.isAlive()) {
                    return;
                }
                Vec3 center = owner.position();
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                        entity -> entity != owner && SuitTargeting.canHit(owner, entity) && airborne(entity)
                                && !entity.getType().is(Tags.EntityTypes.BOSSES))) {
                    ground(level, owner, target, !slammed.contains(target.getUUID()) ? damage : 0.0F);
                    slammed.add(target.getUUID());
                }
            });
        }
        return SuitAbility.Result.FIRED;
    }

    private static boolean airborne(LivingEntity entity) {
        if (entity.onGround() || entity.isInWater() || entity.isPassenger()) {
            return false;
        }
        if (entity instanceof Player player) {
            return player.getAbilities().flying || player.isFallFlying() || entity.hasEffect(MobEffects.LEVITATION);
        }
        return entity.isNoGravity() || entity.hasEffect(MobEffects.LEVITATION) || entity.getDeltaMovement().y > -0.1D && entity.fallDistance < 1.0F;
    }

    private static void ground(ServerLevel level, LivingEntity owner, LivingEntity target, float damage) {
        target.removeEffect(MobEffects.LEVITATION);
        target.removeEffect(MobEffects.SLOW_FALLING);
        if (target instanceof ServerPlayer player) {
            player.stopFallFlying();
            if (player.getAbilities().flying && !player.isCreative()) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
        target.setDeltaMovement(target.getDeltaMovement().x * 0.3D, -3.0D, target.getDeltaMovement().z * 0.3D);
        target.hurtMarked = true;
        target.hasImpulse = true;
        if (damage > 0.0F) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(target.getX(), target.getY(), target.getZ());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            target.invulnerableTime = 0;
            HeroAbilities.runAsSuitDamage(() -> target.hurt(SuitTargeting.attack(owner), damage));
            level.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + 1.0D, target.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    public static boolean skyBoost(Player player) {
        return player.hasEffect(MobEffects.DOLPHINS_GRACE)
                && RoyalIronManSuits.GUARDIAN.equals(com.craisinlord.integrated_superheroes.hero.IronManSuits.fullSuitId(player));
    }

    static SuitAbility.Result handsOffTheCrown(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        int ticks = SuitAbilityConfig.CROWN_TICKS.get();
        UUID id = caster.getUUID();
        CROWN.put(id, level.getGameTime() + ticks);
        CROWN_BONUS.put(id, context.damage(SuitAbilityConfig.HANDS_OFF_THE_CROWN));
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 1.2F, 0.8F);
        for (int t = 0; t < ticks; t += 5) {
            VillainWorld.later(level, t, () -> {
                if (level.getEntity(id) instanceof LivingEntity owner && crowned(owner)) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, owner.getX(), owner.getY() + 2.3D, owner.getZ(), 6, 0.35D, 0.05D, 0.35D, 0.0D);
                }
            });
        }
        return SuitAbility.Result.FIRED;
    }

    private static boolean crowned(LivingEntity entity) {
        Long until = CROWN.get(entity.getUUID());
        if (until == null) {
            return false;
        }
        if (until < entity.level().getGameTime()) {
            CROWN.remove(entity.getUUID());
            CROWN_BONUS.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity owner)
                || owner.level().isClientSide || !crowned(owner)) {
            return;
        }
        Projectile projectile = event.getProjectile();
        if (projectile.getOwner() == owner) {
            return;
        }
        event.setCanceled(true);
        Entity shooter = projectile.getOwner();
        double speed = Math.max(1.2D, projectile.getDeltaMovement().length() * 1.5D);
        Vec3 direction = shooter != null && shooter.isAlive() && shooter.level() == owner.level()
                ? shooter.getBoundingBox().getCenter().subtract(projectile.position()).normalize()
                : projectile.getDeltaMovement().normalize().scale(-1.0D);
        projectile.setOwner(owner);
        projectile.setDeltaMovement(direction.scale(speed));
        if (projectile instanceof AbstractHurtingProjectile hurting) {
            hurting.accelerationPower = Math.max(hurting.accelerationPower, 0.1D);
        }
        projectile.hurtMarked = true;
        projectile.hasImpulse = true;
        projectile.getPersistentData().putFloat(CROWN_DAMAGE, CROWN_BONUS.getOrDefault(owner.getUUID(), 0.0F));
        ServerLevel level = HeroCaster.level(owner);
        HeroAbilities.particleLine(level, owner.getBoundingBox().getCenter(), projectile.position(), ParticleTypes.ELECTRIC_SPARK, 0.3D);
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    @SubscribeEvent
    public static void onReflectedHit(LivingIncomingDamageEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (!(direct instanceof Projectile projectile) || !projectile.getPersistentData().contains(CROWN_DAMAGE)
                || !(projectile.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (!SuitTargeting.canHit(owner, target)) {
            event.setCanceled(true);
            return;
        }
        float bonus = projectile.getPersistentData().getFloat(CROWN_DAMAGE);
        projectile.getPersistentData().remove(CROWN_DAMAGE);
        event.setAmount(event.getAmount() + bonus);
        if (target.level() instanceof ServerLevel level) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(target.getX(), target.getY(), target.getZ());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
    }

    private static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            level.sendParticles(particle, center.x + Math.cos(angle) * radius, center.y + 0.2D, center.z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        Aegis aegis = AEGIS.get(entity.getUUID());
        if (aegis == null) {
            return;
        }
        if (aegis.until < entity.level().getGameTime()) {
            AEGIS.remove(entity.getUUID());
            return;
        }
        float soaked = event.getAmount() * SuitAbilityConfig.AEGIS_REDUCTION.get().floatValue();
        aegis.stored += soaked;
        event.setAmount(event.getAmount() - soaked);
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity entity = event.getEntity();
        Aegis aegis = entity.level().isClientSide ? null : AEGIS.get(entity.getUUID());
        if (aegis != null && aegis.until >= entity.level().getGameTime()) {
            event.setCanceled(true);
        }
    }
}
