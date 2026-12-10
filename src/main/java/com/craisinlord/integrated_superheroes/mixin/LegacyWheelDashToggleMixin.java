package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.integrated_superheroes.hero.HeroTogglesClient;
import com.stxllarplanes.marvellegacy.client.gui.overlay.wheel.WheelSlice;
import com.stxllarplanes.marvellegacy.data.PlayerData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(targets = {
        "com.stxllarplanes.marvellegacy.power.SpiderAbilities",
        "com.stxllarplanes.marvellegacy.power.wolverineattacks.WolverineAttacksClient"
}, remap = false)
public abstract class LegacyWheelDashToggleMixin {
    @Inject(method = "buildSlices", at = @At("RETURN"), cancellable = true, remap = false)
    private static void integratedSuperheroes$addDashToggle(Player player, PlayerData data, CallbackInfoReturnable<List<WheelSlice>> cir) {
        List<WheelSlice> slices = new ArrayList<>(cir.getReturnValue());
        slices.add(HeroTogglesClient.dashSlice(player));
        cir.setReturnValue(slices);
    }
}
