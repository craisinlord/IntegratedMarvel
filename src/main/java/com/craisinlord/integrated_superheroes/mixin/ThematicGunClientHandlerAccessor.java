package com.craisinlord.integrated_superheroes.mixin;

import bond.thematic.api.client.GunClientHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = GunClientHandler.class, remap = false)
public interface ThematicGunClientHandlerAccessor {
    @Accessor("currentRenderedEntity")
    LivingEntity integratedSuperheroes$renderedEntity();

    @Accessor("currentRenderedEntity")
    void integratedSuperheroes$setRenderedEntity(LivingEntity entity);

    @Accessor("akimboArmsFor")
    static Entity integratedSuperheroes$akimboArmsFor() {
        throw new AssertionError();
    }

    @Accessor("akimboArmsFor")
    static void integratedSuperheroes$setAkimboArmsFor(Entity entity) {
        throw new AssertionError();
    }
}
