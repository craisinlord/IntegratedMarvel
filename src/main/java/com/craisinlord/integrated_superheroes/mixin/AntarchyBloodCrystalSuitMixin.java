package com.craisinlord.integrated_superheroes.mixin;

import com.craisinlord.antarchy.content.item.BloodCrystalArmorItem;
import com.craisinlord.integrated_superheroes.suit.AntarchyIronManSuits;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;

@Mixin(targets = "com.craisinlord.antarchy.neoforge.registry.AntarchyNeoForgeEvents", remap = false)
public abstract class AntarchyBloodCrystalSuitMixin {
    @WrapOperation(method = {"handleBloodglassRespawn", "handleBloodCrystalArmorEquip", "countBCArmorPieces"},
            constant = @Constant(classValue = BloodCrystalArmorItem.class))
    private static boolean integratedSuperheroes$bloodCrystalSuit(Object item, Operation<Boolean> original) {
        return original.call(item) || AntarchyIronManSuits.isPiece(item, AntarchyIronManSuits.BLOOD_CRYSTAL);
    }
}
