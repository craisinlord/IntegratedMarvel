package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.item.PrimordialArmorItem;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PrimordialArmorItem.class, remap = false)
public abstract class AntarchyPrimordialSuitMixin {
    @Inject(method = "hasFullSet", at = @At("HEAD"), cancellable = true)
    private static void integratedSuperheroes$primordialSuit(LivingEntity living, CallbackInfoReturnable<Boolean> cir) {
        if (AntarchyIronManSuits.wearing(living, AntarchyIronManSuits.PRIMORDIAL)) {
            cir.setReturnValue(true);
        }
    }

}
