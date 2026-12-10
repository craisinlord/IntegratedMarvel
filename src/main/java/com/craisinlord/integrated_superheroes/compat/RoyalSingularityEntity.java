package com.craisinlord.integrated_superheroes.compat;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.royal.RoyalBlackHoleEntity;
import com.craisinlord.integrated_superheroes.hero.HeroAbilities;
import com.craisinlord.integrated_superheroes.suit.SuitTargeting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class RoyalSingularityEntity extends RoyalBlackHoleEntity {
    private UUID caster;
    private float collapseDamage;
    private double collapseRadius;
    private double pullMultiplier = 2.0D;
    private boolean blasted;

    public RoyalSingularityEntity(EntityType<? extends RoyalSingularityEntity> type, Level level) {
        super(type, level);
    }

    public void setup(Vec3 center, double radius, int activeTicks, LivingEntity owner, float damage, double pull) {
        this.configure(center, radius, activeTicks, owner.getUUID());
        this.caster = owner.getUUID();
        this.collapseDamage = damage;
        this.collapseRadius = radius * 1.25D;
        this.pullMultiplier = pull;
    }

    @Override
    protected boolean pullsTerrainBlocks() {
        return false;
    }

    @Override
    protected double pullStrength() {
        return AntarchySettings.queenBlackHolePullStrength() * this.pullMultiplier;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.DISCARDED && this.isCollapsing() && !this.blasted) {
            this.blasted = true;
            this.blast();
        }
        super.remove(reason);
    }

    private void blast() {
        if (!(this.level() instanceof ServerLevel level) || this.caster == null || this.collapseDamage <= 0.0F) {
            return;
        }
        LivingEntity owner = level.getEntity(this.caster) instanceof LivingEntity living ? living : null;
        if (owner == null) {
            return;
        }
        Vec3 center = this.effectCenter();
        double radius = this.collapseRadius;
        AABB area = new AABB(center, center).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != owner && SuitTargeting.canHit(owner, entity) && entity.distanceToSqr(center) <= radius * radius)) {
            double distance = Math.sqrt(target.distanceToSqr(center));
            float falloff = (float) Math.max(0.35D, 1.0D - distance / radius);
            float damage = this.collapseDamage * falloff;
            target.invulnerableTime = 0;
            HeroAbilities.runAsSuitDamage(() -> target.hurt(SuitTargeting.attack(owner), damage));
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 300, radius * 0.3D, radius * 0.3D, radius * 0.3D, 0.6D);
        level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 6, 2.0D, 2.0D, 2.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 2, 1.0D, 1.0D, 1.0D, 0.0D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 4.0F, 0.5F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.6F);
    }
}
