package com.craisinlord.integrated_superheroes.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.Slot;
import net.tintankgames.marvel.world.inventory.SuitRepairingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.tintankgames.marvel.plugin.emi.SuitRepairingRecipeHandler", remap = false)
public abstract class EmiSuitRepairingHandlerMixin {
    @Inject(method = "getInputSources(Lnet/tintankgames/marvel/world/inventory/SuitRepairingMenu;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private void integratedSuperheroes$boundedInputSources(SuitRepairingMenu handler, CallbackInfoReturnable<List<Slot>> cir) {
        int size = handler.slots.size();
        List<Slot> list = new ArrayList<>();
        for (int i = 1; i < Math.min(6, size); i++) {
            list.add(handler.getSlot(i));
        }
        for (int i = 6; i < Math.min(42, size); i++) {
            list.add(handler.getSlot(i));
        }
        cir.setReturnValue(list);
    }

    @Inject(method = "getCraftingSlots(Lnet/tintankgames/marvel/world/inventory/SuitRepairingMenu;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private void integratedSuperheroes$boundedCraftingSlots(SuitRepairingMenu handler, CallbackInfoReturnable<List<Slot>> cir) {
        int size = handler.slots.size();
        List<Slot> list = new ArrayList<>();
        for (int i = 1; i < Math.min(6, size); i++) {
            list.add(handler.getSlot(i));
        }
        cir.setReturnValue(list);
    }
}
