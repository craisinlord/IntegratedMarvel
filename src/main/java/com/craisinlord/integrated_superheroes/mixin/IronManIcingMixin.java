package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.integrated_superheroes.hero.IronManSuits;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.tintankgames.marvel.world.item.IronManSuitItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = IronManSuitItem.class, remap = false)
public abstract class IronManIcingMixin {
    @ModifyExpressionValue(method = "playerTick", at = @At(value = "INVOKE",
            target = "Lnet/tintankgames/marvel/world/item/IronManSuitItem;getFlightMax(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)D"))
    private static double integratedSuperheroes$noIcing(double ceiling, PlayerTickEvent.Post event) {
        return IronManSuits.ices(event.getEntity()) ? ceiling : Double.MAX_VALUE;
    }
}
