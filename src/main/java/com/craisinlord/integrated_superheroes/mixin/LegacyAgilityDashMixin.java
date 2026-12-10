package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.integrated_superheroes.hero.HeroToggles;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.InputEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.stxllarplanes.marvellegacy.power.AgilityPower", remap = false)
public abstract class LegacyAgilityDashMixin {
    @Inject(method = "dash", at = @At("HEAD"), cancellable = true, remap = false)
    private static void integratedSuperheroes$dashToggle(InputEvent.Key event, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player != null && !HeroToggles.dashAllowed(player)) {
            ci.cancel();
        }
    }
}
