package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import com.craisinlord.integrated_superheroes.compat.MaterialSuitAntarchy;
import com.craisinlord.integrated_superheroes.compat.ModCompat;
import com.craisinlord.integrated_superheroes.hero.HeroAbilities;
import com.craisinlord.integrated_superheroes.hero.HeroCaster;
import com.craisinlord.integrated_superheroes.villain.VillainWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = IntegratedSuperheroes.MODID)
public final class MaterialSuitAbilities {
    private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.1F, 0.15F), 1.6F);
    private static final DustParticleOptions NIGHT_DUST = new DustParticleOptions(new Vector3f(0.35F, 0.2F, 0.6F), 1.8F);

    private MaterialSuitAbilities() {
    }

    private static List<LivingEntity> around(LivingEntity caster, Vec3 center, double radius) {
        return caster.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> SuitTargeting.canHit(caster, entity) && entity.distanceToSqr(center) <= radius * radius);
    }

    static SuitAbility.Result nightTerror(SuitContext context) {
        LivingEntity caster = context.caster();
        if (!ModCompat.ANTARCHY) {
            return SuitAbility.Result.FAILED;
        }
        ServerLevel level = HeroCaster.level(caster);
        Vec3 center = caster.position();
        List<LivingEntity> targets = around(caster, center, SuitAbilityConfig.TERROR_RADIUS.get()).stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)))
                .limit(SuitAbilityConfig.TERROR_TARGETS.get())
                .toList();
        if (targets.isEmpty()) {
            HeroCaster.message(caster, Component.literal("§cNo one to haunt"));
            return SuitAbility.Result.FAILED;
        }
        float damage = context.damage(SuitAbilityConfig.NIGHT_TERROR);
        int darkness = SuitAbilityConfig.TERROR_DARKNESS_TICKS.get();
        for (LivingEntity target : targets) {
            MaterialSuitAntarchy.nightmareBite(level, target);
            level.sendParticles(NIGHT_DUST, target.getX(), target.getY() + 1.0D, target.getZ(), 20, 0.6D, 0.8D, 0.6D, 0.0D);
        }
        level.playSound(null, center.x, center.y, center.z, MaterialSuitAntarchy.nightmareRoar(), SoundSource.PLAYERS, 1.4F, 1.1F);
        List<UUID> ids = targets.stream().map(LivingEntity::getUUID).toList();
        UUID ownerId = caster.getUUID();
        VillainWorld.later(level, 10, () -> {
            if (!(level.getEntity(ownerId) instanceof LivingEntity owner)) {
                return;
            }
            for (UUID id : ids) {
                if (level.getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                    SuitTargeting.hit(owner, target, damage);
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, darkness, 0));
                    if (target instanceof Player) {
                        MaterialSuitAntarchy.dread(target, darkness);
                    }
                    level.sendParticles(ParticleTypes.SCULK_SOUL, target.getX(), target.getY() + 1.0D, target.getZ(), 8, 0.4D, 0.5D, 0.4D, 0.02D);
                }
            }
        });
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result bloodglassBurst(SuitContext context) {
        LivingEntity caster = context.caster();
        if (!ModCompat.ANTARCHY || !(caster instanceof ServerPlayer player)) {
            return SuitAbility.Result.FAILED;
        }
        ServerLevel level = HeroCaster.level(caster);
        int hearts = MaterialSuitAntarchy.spendBloodglass(player);
        if (hearts <= 0) {
            HeroCaster.message(caster, Component.literal("§cNo Bloodglass hearts charged"));
            return SuitAbility.Result.FAILED;
        }
        float damage = context.damage(SuitAbilityConfig.BLOODGLASS_BURST) * hearts;
        Vec3 center = caster.position().add(0.0D, 1.0D, 0.0D);
        double radius = SuitAbilityConfig.BURST_RADIUS.get();
        for (LivingEntity target : around(caster, center, radius)) {
            SuitTargeting.hit(caster, target, damage);
            Vec3 push = target.position().subtract(caster.position()).multiply(1.0D, 0.0D, 1.0D);
            push = push.lengthSqr() < 1.0E-4D ? Vec3.ZERO : push.normalize().scale(0.8D);
            target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.3D, push.z));
            target.hurtMarked = true;
        }
        caster.heal((float) (SuitAbilityConfig.BURST_HEAL.get() * hearts));
        ParticleOptions shards = MaterialSuitAntarchy.crystalShards();
        for (int i = 0; i < 48; i++) {
            double angle = i * Mth.TWO_PI / 48.0D;
            Vec3 dir = new Vec3(Math.cos(angle), 0.15D, Math.sin(angle));
            level.sendParticles(shards, center.x, center.y, center.z, 0, dir.x, dir.y, dir.z, 1.2D);
            level.sendParticles(BLOOD_DUST, center.x + dir.x * radius * 0.5D, center.y, center.z + dir.z * radius * 0.5D, 2, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        level.sendParticles(shards, center.x, center.y, center.z, 80, 0.6D, 0.8D, 0.6D, 0.6D);
        level.playSound(null, center.x, center.y, center.z, MaterialSuitAntarchy.heartBreak(), SoundSource.PLAYERS, 1.6F, 0.8F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0F, 0.6F);
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result primalQuake(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        Vec3 center = caster.position();
        double radius = SuitAbilityConfig.QUAKE_RADIUS.get();
        float damage = context.damage(SuitAbilityConfig.PRIMAL_QUAKE);
        double launch = SuitAbilityConfig.QUAKE_LAUNCH.get();
        for (LivingEntity target : around(caster, center, radius)) {
            SuitTargeting.hit(caster, target, damage);
            Vec3 away = target.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
            away = away.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : away.normalize();
            target.setDeltaMovement(away.x * launch, 0.6D + launch * 0.4D, away.z * launch);
            target.hurtMarked = true;
        }
        BlockState ground = level.getBlockState(BlockPos.containing(center).below());
        ParticleOptions dust = new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground);
        for (int wave = 0; wave < 4; wave++) {
            double r = radius * (wave + 1) / 4.0D;
            VillainWorld.later(level, wave * 2, () -> {
                int count = (int) (r * 8);
                for (int i = 0; i < count; i++) {
                    double angle = i * Mth.TWO_PI / count;
                    double x = center.x + Math.cos(angle) * r;
                    double z = center.z + Math.sin(angle) * r;
                    level.sendParticles(dust, x, center.y + 0.2D, z, 4, 0.2D, 0.3D, 0.2D, 0.15D);
                }
                level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, r * 0.3D, 0.1D, r * 0.3D, 0.0D);
            });
        }
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 0.5F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.5F);
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result invert(SuitContext context) {
        if (!ModCompat.ANTARCHY || !(context.caster() instanceof ServerPlayer player)) {
            return SuitAbility.Result.FAILED;
        }
        MaterialSuitAntarchy.toggleInversion(player);
        return SuitAbility.Result.FIRED;
    }

    static SuitAbility.Result royalBoundary(SuitContext context) {
        if (!ModCompat.ANTARCHY || !(context.caster() instanceof ServerPlayer player)) {
            return SuitAbility.Result.FAILED;
        }
        return MaterialSuitAntarchy.royalBoundary(player) ? SuitAbility.Result.FIRED : SuitAbility.Result.FAILED;
    }

    static SuitAbility.Result ambush(SuitContext context) {
        LivingEntity caster = context.caster();
        ServerLevel level = HeroCaster.level(caster);
        LivingEntity target = SuitTargeting.crosshair(caster, SuitAbilityConfig.AMBUSH_RANGE.get());
        if (target == null) {
            HeroCaster.message(caster, Component.literal("§cNo target"));
            return SuitAbility.Result.FAILED;
        }
        boolean hidden = ModCompat.ANTARCHY && caster instanceof Player wearer && MaterialSuitAntarchy.camouflaged(wearer);
        boolean unnoticed = target instanceof Mob mob && mob.getTarget() != caster;
        float damage = context.damage(SuitAbilityConfig.AMBUSH);
        if (hidden || unnoticed) {
            damage *= SuitAbilityConfig.AMBUSH_HIDDEN_MULTIPLIER.get().floatValue();
        }
        Vec3 from = caster.position();
        Vec3 toTarget = target.position().subtract(from).multiply(1.0D, 0.0D, 1.0D);
        toTarget = toTarget.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : toTarget.normalize();
        Vec3 facing = target.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        facing = facing.lengthSqr() < 1.0E-4D ? toTarget : facing.normalize();
        double gap = target.getBbWidth() * 0.5D + 1.0D;
        Vec3 behind = target.position().subtract(facing.scale(gap));
        if (!level.noCollision(caster, caster.getBoundingBox().move(behind.subtract(from)))) {
            behind = target.position().subtract(toTarget.scale(gap));
        }
        HeroAbilities.particleLine(level, from.add(0.0D, 1.0D, 0.0D), behind.add(0.0D, 1.0D, 0.0D), ParticleTypes.WAX_ON, 0.5D);
        float yaw = (float) (Mth.atan2(target.getZ() - behind.z, target.getX() - behind.x) * Mth.RAD_TO_DEG) - 90.0F;
        if (caster instanceof ServerPlayer player) {
            player.connection.teleport(behind.x, behind.y, behind.z, yaw, player.getXRot());
        } else {
            caster.teleportTo(behind.x, behind.y, behind.z);
        }
        caster.resetFallDistance();
        SuitTargeting.hit(caster, target, damage);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0D, target.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0D, target.getZ(), 20, 0.4D, 0.5D, 0.4D, 0.3D);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.4F, 0.8F);
        if (hidden && caster instanceof ServerPlayer player) {
            MaterialSuitAntarchy.breakCamouflage(player);
        }
        return SuitAbility.Result.FIRED;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        if (AntarchyIronManSuits.isPiece(player.getItemBySlot(EquipmentSlot.HEAD).getItem(), AntarchyIronManSuits.PRIMORDIAL)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false, true));
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (ModCompat.ANTARCHY && AntarchyIronManSuits.isPiece(boots.getItem(), AntarchyIronManSuits.BLOOD_CRYSTAL)) {
            MaterialSuitAntarchy.featherRising(player, boots);
        }
        if (ModCompat.ANTARCHY) {
            MaterialSuitAntarchy.royalUpkeep(player, (stack, suit) -> AntarchyIronManSuits.isPiece(stack.getItem(), suit),
                    RoyalIronManSuits.ASSAILANT, RoyalIronManSuits.GUARDIAN);
        }
    }
}
