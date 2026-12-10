package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.integrated_superheroes.hero.IronManSuits;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class IronManFlightSpeedMixin {
    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void integratedSuperheroes$markFlightSpeed(CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        if (!player.getAbilities().flying || player.isPassenger() || !IronManSuits.isLoaded()) {
            return;
        }
        String suit = IronManSuits.fullSuitId(player);
        IronManSuits.Stats stats = suit == null ? null : IronManSuits.get(suit);
        if (stats != null) {
            float boost = com.craisinlord.integrated_superheroes.suit.RoyalSuitAbilities.skyBoost(player)
                    ? com.craisinlord.integrated_superheroes.suit.SuitAbilityConfig.SKY_FLIGHT_BOOST.get().floatValue() : 1.0F;
            if (player.level().isClientSide) {
                boost *= com.craisinlord.integrated_superheroes.compat.FlightClientConfig.suitThrottle();
            }
            cir.setReturnValue(cir.getReturnValue() * stats.flightSpeed().get().floatValue() * boost);
        }
    }
}
