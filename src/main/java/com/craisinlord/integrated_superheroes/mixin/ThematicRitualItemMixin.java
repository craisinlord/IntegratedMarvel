package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.integrated_superheroes.cleanup.Cleanup;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "bond.thematic.api.content.block.entity.Ritual$Imbue", remap = false)
public abstract class ThematicRitualItemMixin {
    @Shadow(remap = false)
    @Final
    private boolean paysItem;

    @Shadow(remap = false)
    @Final
    private String item;

    @Inject(method = "accepts", at = @At("RETURN"), cancellable = true, remap = false)
    private void integratedSuperheroes$acceptReplacement(String held, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !this.paysItem || held == null || this.item == null) {
            return;
        }
        ResourceLocation wanted = ResourceLocation.tryParse(this.item);
        ResourceLocation replacement = wanted == null ? null : Cleanup.replacements().get(wanted);
        if (replacement != null && replacement.toString().equals(held)) {
            cir.setReturnValue(true);
        }
    }
}
