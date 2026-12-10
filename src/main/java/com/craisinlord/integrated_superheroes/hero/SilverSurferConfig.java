package com.craisinlord.integrated_superheroes.hero;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class SilverSurferConfig {
    public static MarvelBalanceConfig.HeroStats STATS;
    public static ModConfigSpec.ConfigValue<List<? extends Number>> GEAR_SPEEDS;
    public static ModConfigSpec.IntValue DEFAULT_GEAR;
    public static ModConfigSpec.DoubleValue SECONDS_TO_TOP_SPEED;
    public static ModConfigSpec.DoubleValue CRUISE_TURN_DEGREES;
    public static ModConfigSpec.DoubleValue PRECISION_TURN_DEGREES;
    public static ModConfigSpec.DoubleValue CRUISE_COAST_DRAG;
    public static ModConfigSpec.DoubleValue PRECISION_COAST_DRAG;
    public static ModConfigSpec.DoubleValue CRUISE_BRAKE;
    public static ModConfigSpec.DoubleValue PRECISION_BRAKE;
    public static ModConfigSpec.DoubleValue MAX_PITCH_DEGREES;
    public static ModConfigSpec.DoubleValue VERTICAL_SHARE;
    public static ModConfigSpec.DoubleValue SUMMON_COOLDOWN;
    public static ModConfigSpec.DoubleValue FORCED_COOLDOWN;
    public static ModConfigSpec.IntValue LANDING_GRACE_TICKS;
    public static ModConfigSpec.IntValue OVERSPEED_TICKS;
    public static ModConfigSpec.BooleanValue RIDING_FIRE_IMMUNITY;
    public static ModConfigSpec.DoubleValue GLANCE_CHANCE;
    public static ModConfigSpec.IntValue RAM_MIN_GEAR;
    public static ModConfigSpec.DoubleValue RAM_MIN_MULTIPLIER;
    public static ModConfigSpec.DoubleValue RAM_MAX_MULTIPLIER;
    public static ModConfigSpec.DoubleValue RAM_KNOCKBACK;
    public static ModConfigSpec.IntValue RAM_TARGET_COOLDOWN_TICKS;
    public static ModConfigSpec.DoubleValue LANCE_PHOTON_MULTIPLIER;
    public static ModConfigSpec.DoubleValue LANCE_RANGE;
    public static ModConfigSpec.IntValue LANCE_TARGETS;
    public static ModConfigSpec.DoubleValue LANCE_KNOCKBACK;
    public static ModConfigSpec.DoubleValue LANCE_COOLDOWN;
    public static ModConfigSpec.DoubleValue BARRIER_SECONDS;
    public static ModConfigSpec.DoubleValue BARRIER_COOLDOWN;
    public static ModConfigSpec.DoubleValue BARRIER_RADIUS;
    public static ModConfigSpec.DoubleValue BARRIER_KNOCKBACK;
    public static ModConfigSpec.DoubleValue BARRIER_MELEE_MULTIPLIER;
    public static ModConfigSpec.DoubleValue ROGUE_LANCE_MULTIPLIER;
    public static ModConfigSpec.DoubleValue ROGUE_LANCE_COOLDOWN;
    public static ModConfigSpec.ConfigValue<List<? extends String>> BLOCKED_DIMENSIONS;

    private SilverSurferConfig() {
    }

    static void define(ModConfigSpec.Builder builder) {
        builder.push("silverSurfer");
        STATS = new MarvelBalanceConfig.HeroStats(builder, 60.0D, 14.0D, 1.0D, 0.0D, 0.0D, 35.0D, 1,
                List.of("minecraft:generic.knockback_resistance;0.5;ADD_VALUE"));
        GEAR_SPEEDS = builder.comment("Top board speed of each throttle gear, slowest first, in blocks per tick. Change gear with the throttle keys or Shift + scroll.")
                .<Number>defineList("gearSpeeds", List.of(0.6D, 1.0D, 1.5D, 2.1D, 2.8D), () -> 1.0D,
                        entry -> entry instanceof Number number && number.doubleValue() >= 0.1D && number.doubleValue() <= 5.0D);
        DEFAULT_GEAR = builder.comment("Gear a rider starts in before picking one.")
                .defineInRange("defaultGear", 3, 1, 10);
        SECONDS_TO_TOP_SPEED = builder.comment("Seconds of pushing forward to reach the current gear's top speed.")
                .defineInRange("secondsToTopSpeed", 1.5D, 0.1D, 10.0D);
        CRUISE_TURN_DEGREES = builder.comment("How far the board's momentum can swing toward where you look each tick in Cruise handling.")
                .defineInRange("cruiseTurnDegreesPerTick", 4.5D, 0.5D, 90.0D);
        PRECISION_TURN_DEGREES = builder.defineInRange("precisionTurnDegreesPerTick", 11.0D, 0.5D, 90.0D);
        CRUISE_COAST_DRAG = builder.comment("Share of speed kept each tick while coasting in Cruise handling.")
                .defineInRange("cruiseCoastDrag", 0.975D, 0.5D, 1.0D);
        PRECISION_COAST_DRAG = builder.defineInRange("precisionCoastDrag", 0.88D, 0.5D, 1.0D);
        CRUISE_BRAKE = builder.comment("Share of speed kept each tick while holding back in Cruise handling.")
                .defineInRange("cruiseBrake", 0.86D, 0.3D, 1.0D);
        PRECISION_BRAKE = builder.defineInRange("precisionBrake", 0.7D, 0.3D, 1.0D);
        MAX_PITCH_DEGREES = builder.comment("Steepest climb or dive angle the board follows from where you look.")
                .defineInRange("maxPitchDegrees", 60.0D, 0.0D, 89.0D);
        VERTICAL_SHARE = builder.comment("Fastest the board can rise or sink, as a share of the current gear's top speed.")
                .defineInRange("verticalSpeedShare", 0.55D, 0.05D, 1.0D);
        SUMMON_COOLDOWN = builder.comment("Seconds before the board can be called again after stepping off.")
                .defineInRange("boardCooldownSeconds", 1.0D, 0.0D, 600.0D);
        FORCED_COOLDOWN = builder.comment("Seconds before the board can be called again after being knocked off it.")
                .defineInRange("forcedDismountCooldownSeconds", 4.0D, 0.0D, 600.0D);
        LANDING_GRACE_TICKS = builder.comment("After being knocked off the board, the first fall within this many ticks does no damage.")
                .defineInRange("landingGraceTicks", 40, 0, 400);
        OVERSPEED_TICKS = builder.comment("Moving much faster than the selected gear allows for this many ticks in a row ends the ride.")
                .defineInRange("overspeedTicks", 10, 1, 200);
        RIDING_FIRE_IMMUNITY = builder.comment("Fire and lava can't hurt the Surfer while he rides.")
                .define("ridingFireImmunity", true);
        GLANCE_CHANCE = builder.comment("Chance that a projectile hitting the Surfer from the front while he rides glances off.")
                .defineInRange("glanceChance", 0.5D, 0.0D, 1.0D);
        RAM_MIN_GEAR = builder.comment("Lowest gear at which flying into a creature hurts it.")
                .defineInRange("ramMinGear", 3, 1, 10);
        RAM_MIN_MULTIPLIER = builder.comment("Board Ram damage at the lowest ram gear's speed, as a multiple of Binary's photonBlastDamagePerHit.")
                .defineInRange("ramMinPhotonMultiplier", 0.5D, 0.0D, 10.0D);
        RAM_MAX_MULTIPLIER = builder.comment("Board Ram damage at top gear speed, as a multiple of Binary's photonBlastDamagePerHit.")
                .defineInRange("ramMaxPhotonMultiplier", 1.2D, 0.0D, 10.0D);
        RAM_KNOCKBACK = builder.defineInRange("ramKnockback", 1.2D, 0.0D, 5.0D);
        RAM_TARGET_COOLDOWN_TICKS = builder.comment("Ticks before the board can ram the same creature again.")
                .defineInRange("ramTargetCooldownTicks", 20, 0, 400);
        LANCE_PHOTON_MULTIPLIER = builder.comment("Cosmic Lance damage per target as a multiple of Binary's photonBlastDamagePerHit.")
                .defineInRange("lancePhotonMultiplier", 1.2D, 0.0D, 10.0D);
        LANCE_RANGE = builder.defineInRange("lanceRange", 48.0D, 4.0D, 128.0D);
        LANCE_TARGETS = builder.comment("Most creatures one Cosmic Lance can pierce.")
                .defineInRange("lanceTargets", 6, 1, 16);
        LANCE_KNOCKBACK = builder.defineInRange("lanceKnockback", 0.6D, 0.0D, 5.0D);
        LANCE_COOLDOWN = builder.defineInRange("lanceCooldownSeconds", 5.0D, 0.0D, 600.0D);
        BARRIER_SECONDS = builder.comment("How long Cosmic Barrier lasts.")
                .defineInRange("barrierSeconds", 4.0D, 0.5D, 60.0D);
        BARRIER_COOLDOWN = builder.defineInRange("barrierCooldownSeconds", 20.0D, 0.0D, 600.0D);
        BARRIER_RADIUS = builder.comment("Creatures that come this close while Cosmic Barrier is up get knocked back.")
                .defineInRange("barrierRadius", 2.5D, 0.5D, 8.0D);
        BARRIER_KNOCKBACK = builder.defineInRange("barrierKnockback", 0.9D, 0.0D, 5.0D);
        BARRIER_MELEE_MULTIPLIER = builder.comment("Melee damage taken while Cosmic Barrier is up is multiplied by this.")
                .defineInRange("barrierMeleeMultiplier", 0.7D, 0.0D, 1.0D);
        ROGUE_LANCE_MULTIPLIER = builder.comment("Damage of the Cosmic Lance Rogue borrows, as a share of the full Lance before her memory multiplier.")
                .defineInRange("rogueLanceMultiplier", 0.6D, 0.0D, 1.0D);
        ROGUE_LANCE_COOLDOWN = builder.defineInRange("rogueLanceCooldownSeconds", 10.0D, 0.0D, 600.0D);
        BLOCKED_DIMENSIONS = builder.comment("Dimensions where the board can't be called, like \"minecraft:the_end\".")
                .defineListAllowEmpty("blockedDimensions", List.of(), () -> "", entry -> entry instanceof String);
        builder.pop();
    }

    static int gearCount() {
        return Math.max(1, Math.min(10, GEAR_SPEEDS.get().size()));
    }

    static double gearSpeed(int gear) {
        List<? extends Number> speeds = GEAR_SPEEDS.get();
        if (speeds.isEmpty()) {
            return 1.0D;
        }
        int index = Math.max(0, Math.min(gearCount() - 1, gear - 1));
        return speeds.get(Math.min(index, speeds.size() - 1)).doubleValue();
    }
}
