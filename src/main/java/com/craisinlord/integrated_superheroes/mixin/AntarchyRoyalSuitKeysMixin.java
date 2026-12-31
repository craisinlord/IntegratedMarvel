package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.client.RoyalInversionClientHandler;
import com.craisinlord.antarchy.content.client.RoyalKneelClientHandler;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import com.craisinlord.integrated_superheroes.suit.RoyalIronManSuits;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {RoyalInversionClientHandler.class, RoyalKneelClientHandler.class}, remap = false)
public abstract class AntarchyRoyalSuitKeysMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/craisinlord/antarchy/content/network/AntarchyNetwork;sendToServer(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"))
    private static void integratedSuperheroes$suitKeysOwnThis(CustomPacketPayload payload, Operation<Void> original) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            Item chest = minecraft.player.getItemBySlot(EquipmentSlot.CHEST).getItem();
            if (AntarchyIronManSuits.isPiece(chest, RoyalIronManSuits.ASSAILANT) || AntarchyIronManSuits.isPiece(chest, RoyalIronManSuits.GUARDIAN)) {
                return;
            }
        }
        original.call(payload);
    }
}
