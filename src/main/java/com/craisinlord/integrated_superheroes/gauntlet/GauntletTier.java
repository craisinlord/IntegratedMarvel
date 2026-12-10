package com.craisinlord.integrated_superheroes.gauntlet;

import net.minecraft.world.item.ItemStack;

public record GauntletTier(int stones, boolean infinity) {
    public static final GauntletTier FULL = new GauntletTier(6, true);

    public static GauntletTier of(ItemStack gauntlet) {
        return new GauntletTier(InfinityGauntletStones.installedStoneKeys(gauntlet).size(), GauntletAbilities.infinity(gauntlet));
    }

    public double powerScale() {
        return infinity ? 1.5D : GauntletConfig.resonancePower(stones);
    }

    public double extentScale() {
        return infinity ? 2.0D : GauntletConfig.resonanceExtent(stones);
    }

    public double power() {
        return GauntletConfig.powerMultiplier() * powerScale();
    }

    public double extent(double base, double infinityValue) {
        return infinity ? infinityValue : base * extentScale();
    }

    public int extent(int base, int infinityValue) {
        return infinity ? infinityValue : Math.max(1, (int) Math.round(base * extentScale()));
    }

    public long extent(long base, long infinityValue) {
        return infinity ? infinityValue : Math.max(1L, Math.round(base * extentScale()));
    }

    public int cooldown(int ticks) {
        if (infinity) return ticks / 2;
        return (int) Math.round(ticks * GauntletConfig.resonanceCooldown(stones));
    }
}
