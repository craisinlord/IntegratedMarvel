package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.item.RoyalAssailantArmorItem;
import com.craisinlord.antarchy.content.item.RoyalGuardianArmorItem;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import com.craisinlord.integrated_superheroes.suit.RoyalIronManSuits;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;

@Mixin(targets = "com.craisinlord.antarchy.content.effect.RoyalEffectEligibility", remap = false)
public abstract class AntarchyRoyalEligibilitySuitMixin {
    @WrapOperation(method = "canApplyCommanded", constant = @Constant(classValue = RoyalGuardianArmorItem.class))
    private static boolean integratedSuperheroes$guardianSuit(Object item, Operation<Boolean> original) {
        return original.call(item) || AntarchyIronManSuits.isPiece(item, RoyalIronManSuits.GUARDIAN);
    }

    @WrapOperation(method = "canApplyDilated", constant = @Constant(classValue = RoyalAssailantArmorItem.class))
    private static boolean integratedSuperheroes$assailantSuit(Object item, Operation<Boolean> original) {
        return original.call(item) || AntarchyIronManSuits.isPiece(item, RoyalIronManSuits.ASSAILANT);
    }
}
