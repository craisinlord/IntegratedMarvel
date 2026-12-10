package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.item.NightmareArmorItem;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NightmareArmorItem.class, remap = false)
public abstract class AntarchyNightmareSuitMixin {
    @Inject(method = "isWearingFullSet", at = @At("HEAD"), cancellable = true)
    private static void integratedSuperheroes$nightmareSuit(LivingEntity living, CallbackInfoReturnable<Boolean> cir) {
        if (AntarchyIronManSuits.wearing(living, AntarchyIronManSuits.NIGHTMARE)) {
            cir.setReturnValue(true);
        }
    }
}
