package com.craisinlord.integrated_superheroes.compat;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class AntarchyDimensionalTear {
    private AntarchyDimensionalTear() {
    }

    public static Entity create(ServerLevel level, Vec3 center, float yaw, int lifetimeTicks) {
        DimensionalTearEntity tear = DimensionalTearEntity.create(level, center, yaw, lifetimeTicks);
        // An unlinked tear removes itself unless it is visual only, and only its save data can set that.
        CompoundTag data = new CompoundTag();
        tear.addAdditionalSaveData(data);
        data.putBoolean("GauntletVisualOnly", true);
        tear.readAdditionalSaveData(data);
        return tear;
    }

    public static boolean isTear(Entity entity) {
        return entity instanceof DimensionalTearEntity;
    }

    public static SoundEvent idleSound() {
        return AntarchySoundEvents.DIMENSIONAL_TEAR_IDLE.get();
    }

    public static SoundEvent emergeSound() {
        return AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get();
    }
}
