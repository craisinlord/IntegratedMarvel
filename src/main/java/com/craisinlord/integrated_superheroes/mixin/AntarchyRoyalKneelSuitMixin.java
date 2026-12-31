package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.effect.RoyalKneelManager;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import com.craisinlord.integrated_superheroes.suit.RoyalIronManSuits;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RoyalKneelManager.class, remap = false)
public abstract class AntarchyRoyalKneelSuitMixin {
    @Inject(method = "wearsChestplate", at = @At("HEAD"), cancellable = true)
    private static void integratedSuperheroes$guardianSuitChest(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (AntarchyIronManSuits.isPiece(player.getItemBySlot(EquipmentSlot.CHEST).getItem(), RoyalIronManSuits.GUARDIAN)) {
            cir.setReturnValue(true);
        }
    }
}
