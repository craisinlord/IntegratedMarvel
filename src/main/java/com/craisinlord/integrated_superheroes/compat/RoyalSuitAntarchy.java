package com.craisinlord.integrated_superheroes.compat;

import com.craisinlord.antarchy.content.entity.royal.RoyalIceSpikeEntity;
import com.craisinlord.anthology.time.TimeDilationApi;
import com.craisinlord.anthology.time.TimeDilationFieldEntity;
import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RoyalSuitAntarchy {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, IntegratedSuperheroes.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<RoyalSingularityEntity>> SINGULARITY = ENTITY_TYPES.register("royal_singularity",
            () -> EntityType.Builder.<RoyalSingularityEntity>of(RoyalSingularityEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .fireImmune()
                    .build("royal_singularity"));

    private RoyalSuitAntarchy() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }

    public static void singularity(ServerLevel level, Vec3 center, LivingEntity owner, double radius, int activeTicks, float damage, double pull) {
        RoyalSingularityEntity hole = new RoyalSingularityEntity(SINGULARITY.get(), level);
        hole.setup(center, radius, activeTicks, owner, damage, pull);
        level.addFreshEntity(hole);
    }

    public static void chronosphere(ServerLevel level, LivingEntity owner, double radius, double rate, int ticks) {
        TimeDilationFieldEntity field = TimeDilationApi.createField(level, owner.position(), radius, rate, ticks, owner.getUUID(), true);
        field.configureOwnerAnchored(owner);
    }

    public static void iceSpike(ServerLevel level, Vec3 at, LivingEntity owner, float damage, double radius, int freezeTicks) {
        RoyalIceSpikeEntity spike = RoyalIceSpikeEntity.create(level, at, owner, damage, radius, freezeTicks, freezeTicks, 2);
        level.addFreshEntity(spike);
    }
}
