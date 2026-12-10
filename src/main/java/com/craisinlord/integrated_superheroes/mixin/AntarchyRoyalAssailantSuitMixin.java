package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.item.RoyalAssailantArmorItem;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import com.craisinlord.integrated_superheroes.suit.RoyalIronManSuits;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RoyalAssailantArmorItem.class, remap = false)
public abstract class AntarchyRoyalAssailantSuitMixin {
    @Inject(method = "isWearingChestplate", at = @At("HEAD"), cancellable = true)
    private static void integratedSuperheroes$assailantSuitChest(LivingEntity living, CallbackInfoReturnable<Boolean> cir) {
        if (AntarchyIronManSuits.isPiece(living.getItemBySlot(EquipmentSlot.CHEST).getItem(), RoyalIronManSuits.ASSAILANT)) {
            cir.setReturnValue(true);
        }
    }
}
