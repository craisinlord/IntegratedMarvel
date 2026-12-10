package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.integrated_superheroes.suit.SuitPowerItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.tintankgames.marvel.world.item.SuitItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SuitItem.class, remap = false)
public abstract class MarvelSuitPowerItemGrantMixin {
    @WrapOperation(
            method = "inventoryTick(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;addItem(Lnet/minecraft/world/item/ItemStack;)Z"),
            remap = false)
    private boolean integratedSuperheroes$keepPowersOffHotbar(Player player, ItemStack stack, Operation<Boolean> original) {
        return SuitPowerItems.blocks(stack) || original.call(player, stack);
    }
}
