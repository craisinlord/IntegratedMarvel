package com.craisinlord.integrated_superheroes.mixin;

import bond.thematic.api.content.anim.WalkController;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = WalkController.class, remap = false)
public interface ThematicWalkControllerAccessor {
    @Accessor("bobCachePlayer")
    static Player integratedSuperheroes$bobCachePlayer() {
        throw new AssertionError();
    }

    @Accessor("bobCachePlayer")
    static void integratedSuperheroes$setBobCachePlayer(Player player) {
        throw new AssertionError();
    }
}
