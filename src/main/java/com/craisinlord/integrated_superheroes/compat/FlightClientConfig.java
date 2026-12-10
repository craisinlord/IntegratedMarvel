package com.craisinlord.integrated_superheroes.compat;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class FlightClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SCREEN_SHAKE;
    public static final ModConfigSpec.DoubleValue SCREEN_SHAKE_SCALE;
    public static final ModConfigSpec.BooleanValue FOV_EFFECT;
    public static final ModConfigSpec.DoubleValue FOV_EFFECT_SCALE;
    public static final ModConfigSpec.DoubleValue HERO_CAMERA_ROLL;
    public static final ModConfigSpec.DoubleValue SUIT_THROTTLE;
    public static final ModConfigSpec.IntValue SURFER_GEAR;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Flight visuals. The Viltrumite settings cover Omni-Man and every hero in viltrumiteFlightHeroes.").push("flight");
        SCREEN_SHAKE = builder.comment("Shake the screen on takeoff and at high speed.")
                .define("screenShake", true);
        SCREEN_SHAKE_SCALE = builder.comment("How hard the screen shakes. 1 is the default, 0 is none, 2 is double.")
                .defineInRange("screenShakeScale", 1.0D, 0.0D, 2.0D);
        FOV_EFFECT = builder.comment("Widen the field of view as you speed up.")
                .define("fovEffect", true);
        FOV_EFFECT_SCALE = builder.comment("How much the field of view widens. 1 is the default, 0 is none, 2 is double.")
                .defineInRange("fovEffectScale", 1.0D, 0.0D, 2.0D);
        HERO_CAMERA_ROLL = builder.comment("How far the camera leans into turns while a serum hero hovers without Viltrumite flight. 1 is the default, 0 is none, 2 is double.")
                .defineInRange("heroCameraRoll", 1.0D, 0.0D, 2.0D);
        SUIT_THROTTLE = builder.comment("Iron Man suit flight throttle, 0.1 to 1. Change it in game with the Suit Throttle Up/Down keys.")
                .defineInRange("suitThrottle", 1.0D, 0.1D, 1.0D);
        SURFER_GEAR = builder.comment("Silver Surfer board gear. Change it in game with the throttle keys or Shift + scroll while riding.")
                .defineInRange("surferGear", 3, 1, 10);
        builder.pop();
        SPEC = builder.build();
    }

    private FlightClientConfig() {
    }

    public static float shakeScale() {
        if (!SPEC.isLoaded()) {
            return 1.0F;
        }
        return SCREEN_SHAKE.get() ? SCREEN_SHAKE_SCALE.get().floatValue() : 0.0F;
    }

    public static float heroCameraRoll() {
        return SPEC.isLoaded() ? HERO_CAMERA_ROLL.get().floatValue() : 1.0F;
    }

    public static float suitThrottle() {
        return SPEC.isLoaded() ? SUIT_THROTTLE.get().floatValue() : 1.0F;
    }

    public static void setSuitThrottle(double value) {
        if (SPEC.isLoaded()) {
            SUIT_THROTTLE.set(Math.max(0.1D, Math.min(1.0D, value)));
            SUIT_THROTTLE.save();
        }
    }

    public static int surferGear() {
        return SPEC.isLoaded() ? SURFER_GEAR.get() : 3;
    }

    public static void setSurferGear(int gear) {
        if (SPEC.isLoaded()) {
            SURFER_GEAR.set(Math.max(1, Math.min(10, gear)));
            SURFER_GEAR.save();
        }
    }

    public static boolean fovEffect() {
        return !SPEC.isLoaded() || FOV_EFFECT.get();
    }

    public static float fovScale() {
        return SPEC.isLoaded() ? FOV_EFFECT_SCALE.get().floatValue() : 1.0F;
    }
}
