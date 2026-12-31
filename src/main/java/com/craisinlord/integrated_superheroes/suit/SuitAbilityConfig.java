package com.craisinlord.integrated_superheroes.suit;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SuitAbilityConfig {
    public static ModConfigSpec.BooleanValue ENABLED;
    public static ModConfigSpec.BooleanValue POWER_ITEM_KEYS;
    public static ModConfigSpec.DoubleValue UNIBEAM_COOLDOWN;
    public static ModConfigSpec.DoubleValue RESCUE_GRAB_RANGE;
    public static ModConfigSpec.BooleanValue MISSILES_TARGET_PLAYERS;
    public static ModConfigSpec.DoubleValue MISSILE_LOCK_RANGE;
    public static ModConfigSpec.DoubleValue MISSILE_CONE_RANGE;
    public static ModConfigSpec.DoubleValue MISSILE_CONE_DEGREES;
    public static ModConfigSpec.DoubleValue MISSILE_TURN_DEGREES;
    public static ModConfigSpec.DoubleValue MISSILE_SPLASH_RADIUS;

    public static Settings AFTERBURNER;
    public static ModConfigSpec.DoubleValue AFTERBURNER_SPEED;
    public static ModConfigSpec.IntValue AFTERBURNER_TICKS;

    public static Settings MICRO_MISSILES;
    public static ModConfigSpec.IntValue MICRO_MISSILES_MIN;
    public static ModConfigSpec.IntValue MICRO_MISSILES_MAX;

    public static Settings LANDING;
    public static ModConfigSpec.DoubleValue LANDING_PER_BLOCK;
    public static ModConfigSpec.DoubleValue LANDING_MAX_MULTIPLIER;
    public static ModConfigSpec.DoubleValue LANDING_RADIUS;

    public static Settings FLARES;
    public static ModConfigSpec.DoubleValue FLARES_RADIUS;

    public static Settings SHOULDER_ROCKET;
    public static Settings LASER_RING;
    public static ModConfigSpec.DoubleValue LASER_RING_RADIUS;

    public static Settings STEALTH;
    public static ModConfigSpec.IntValue STEALTH_TICKS;

    public static Settings OVERCHARGE;
    public static ModConfigSpec.DoubleValue OVERCHARGE_MAX_BONUS;

    public static Settings BRACE;
    public static ModConfigSpec.IntValue BRACE_TICKS;

    public static Settings HYDRAULIC_PUNCH;
    public static ModConfigSpec.IntValue HYDRAULIC_PUNCH_STUN_TICKS;
    public static ModConfigSpec.DoubleValue HYDRAULIC_PUNCH_MAX_HARDNESS;

    public static Settings GRAPPLE;
    public static ModConfigSpec.DoubleValue GRAPPLE_RANGE;

    public static Settings HEAVY_THROW;
    public static ModConfigSpec.IntValue HEAVY_THROW_HOLD_TICKS;

    public static Settings STARBOOST;
    public static ModConfigSpec.IntValue STARBOOST_TICKS;

    public static Settings ROCKET_PUNCH;

    public static Settings PROTON_CANNON;
    public static ModConfigSpec.DoubleValue PROTON_CANNON_RANGE;
    public static ModConfigSpec.IntValue PROTON_CANNON_TICKS;
    public static ModConfigSpec.IntValue PROTON_CANNON_HIT_INTERVAL;

    public static Settings GRENADE_LAUNCHER;
    public static ModConfigSpec.IntValue GRENADE_LAUNCHER_GRENADES;
    public static ModConfigSpec.DoubleValue GRENADE_LAUNCHER_RADIUS;
    public static ModConfigSpec.DoubleValue SHOULDER_TURRET_DAMAGE;

    public static Settings HELLFIRE_BOMB;

    public static ModConfigSpec.BooleanValue FLARES_FLASHBANG;

    public static Settings ORDNANCE_DROP;
    public static ModConfigSpec.IntValue ORDNANCE_DROP_MISSILES;
    public static ModConfigSpec.DoubleValue ORDNANCE_DROP_RADIUS;

    public static Settings RALLY;
    public static ModConfigSpec.DoubleValue RALLY_RADIUS;
    public static ModConfigSpec.IntValue RALLY_TICKS;

    public static Settings NUCLEAR_MISSILE;
    public static ModConfigSpec.IntValue NUCLEAR_IMMUNITY_TICKS;
    public static ModConfigSpec.IntValue NUCLEAR_COUNTDOWN_SECONDS;

    public static Settings CRYO_CHARGE;
    public static Settings FIRE_CHARGE;
    public static Settings ARC_CHARGE;
    public static ModConfigSpec.DoubleValue ARC_CHAIN_RANGE;

    public static Settings DEPTH_CHARGE;

    public static Settings MAGNET_PULSE;
    public static ModConfigSpec.DoubleValue MAGNET_PULSE_RADIUS;

    public static Settings SINGULARITY;
    public static ModConfigSpec.DoubleValue SINGULARITY_RADIUS;
    public static ModConfigSpec.IntValue SINGULARITY_TICKS;
    public static ModConfigSpec.DoubleValue SINGULARITY_PULL;
    public static ModConfigSpec.DoubleValue SINGULARITY_RANGE;

    public static Settings UPHEAVAL;
    public static ModConfigSpec.DoubleValue UPHEAVAL_RADIUS;
    public static ModConfigSpec.IntValue UPHEAVAL_LIFT_TICKS;

    public static Settings DILATION;
    public static ModConfigSpec.DoubleValue DILATION_RADIUS;
    public static ModConfigSpec.DoubleValue DILATION_RATE;
    public static ModConfigSpec.IntValue DILATION_TICKS;

    public static Settings TRI_HEAD_VOLLEY;
    public static ModConfigSpec.IntValue VOLLEY_CHAIN_TARGETS;
    public static ModConfigSpec.IntValue VOLLEY_ICE_SPIKES;

    public static Settings AEGIS;
    public static ModConfigSpec.IntValue AEGIS_TICKS;
    public static ModConfigSpec.DoubleValue AEGIS_REDUCTION;
    public static ModConfigSpec.DoubleValue AEGIS_RETURN;
    public static ModConfigSpec.DoubleValue AEGIS_RADIUS;

    public static Settings SKY_IS_MINE;
    public static ModConfigSpec.IntValue SKY_TICKS;
    public static ModConfigSpec.DoubleValue SKY_RADIUS;
    public static ModConfigSpec.DoubleValue SKY_FLIGHT_BOOST;

    public static Settings HANDS_OFF_THE_CROWN;
    public static ModConfigSpec.IntValue CROWN_TICKS;
    public static Settings NIGHT_TERROR;
    public static ModConfigSpec.DoubleValue TERROR_RADIUS;
    public static ModConfigSpec.IntValue TERROR_TARGETS;
    public static ModConfigSpec.IntValue TERROR_DARKNESS_TICKS;
    public static Settings BLOODGLASS_BURST;
    public static ModConfigSpec.DoubleValue BURST_RADIUS;
    public static ModConfigSpec.DoubleValue BURST_HEAL;
    public static Settings PRIMAL_QUAKE;
    public static ModConfigSpec.DoubleValue QUAKE_RADIUS;
    public static ModConfigSpec.DoubleValue QUAKE_LAUNCH;
    public static Settings AMBUSH;
    public static ModConfigSpec.DoubleValue AMBUSH_RANGE;
    public static ModConfigSpec.DoubleValue AMBUSH_HIDDEN_MULTIPLIER;
    public static Settings HOT_POTATO;
    public static ModConfigSpec.DoubleValue HOT_POTATO_RADIUS;
    public static ModConfigSpec.DoubleValue HOT_POTATO_BURN_SECONDS;
    public static Settings INVERT;
    public static Settings ROYAL_BOUNDARY;

    private SuitAbilityConfig() {
    }

    public static void define(ModConfigSpec.Builder builder) {
        builder.comment("Iron Man / War Machine suit abilities on Marvel Legacy's ability hotkeys, granted while a full suit is worn.",
                        "damageMultiplier is a multiple of the worn mark's repulsorDamage (Proton Cannon: of its unibeamDamage, per hit).",
                        "energyCost is out of the chestplate's 100.")
                .push("abilities");
        ENABLED = builder.comment("Master switch for suit abilities.").define("enabled", true);

        builder.push("powerItems");
        POWER_ITEM_KEYS = builder.comment("Marvel suit powers that used to sit in the hotbar as items (repulsor, unibeam, flamethrower, shoulder turret,",
                        "mining drill, Centurion blade, rescue claws, Pym shrink/grow and sting) go on the ability hotkeys instead.",
                        "Flamethrower and shoulder turret fire while the key is held. Drill and blade toggle and work with an empty main hand.")
                .define("onHotkeys", true);
        UNIBEAM_COOLDOWN = builder.defineInRange("unibeamCooldownSeconds", 5.0D, 0.0D, 3600.0D);
        RESCUE_GRAB_RANGE = builder.comment("How far the rescue claws reach to grab a mob or player.").defineInRange("rescueGrabRange", 5.0D, 1.0D, 32.0D);
        builder.pop();

        builder.push("missiles");
        MISSILES_TARGET_PLAYERS = builder.comment("Missiles may target other players (only when the server has PvP on, never teammates).")
                .define("targetPlayers", true);
        MISSILE_LOCK_RANGE = builder.comment("How far the crosshair lock-on reaches.").defineInRange("lockRange", 48.0D, 1.0D, 256.0D);
        MISSILE_CONE_RANGE = builder.comment("How far auto-targeting looks when nothing is under the crosshair.").defineInRange("coneRange", 32.0D, 1.0D, 256.0D);
        MISSILE_CONE_DEGREES = builder.comment("Half-angle of the auto-targeting cone.").defineInRange("coneDegrees", 35.0D, 1.0D, 180.0D);
        MISSILE_TURN_DEGREES = builder.comment("How sharply a micro-missile can turn per tick.").defineInRange("turnDegreesPerTick", 10.0D, 0.0D, 180.0D);
        MISSILE_SPLASH_RADIUS = builder.comment("Micro-missiles deal half damage to other valid targets within this radius.").defineInRange("splashRadius", 2.0D, 0.0D, 16.0D);
        builder.pop();

        builder.push("afterburner");
        AFTERBURNER = settings(builder, 4.0D, 5.0D, 1.0D);
        AFTERBURNER_SPEED = builder.defineInRange("speed", 2.2D, 0.0D, 10.0D);
        AFTERBURNER_TICKS = builder.comment("How long the dash damages mobs it passes through.").defineInRange("damageTicks", 8, 1, 100);
        builder.pop();

        builder.push("microMissiles");
        MICRO_MISSILES = settings(builder, 8.0D, 10.0D, 1.0D);
        MICRO_MISSILES_MIN = builder.comment("Missiles per volley on the first missile suit (Mk7).").defineInRange("minMissiles", 3, 1, 32);
        MICRO_MISSILES_MAX = builder.comment("Missiles per volley on the strongest suit (Mk43).").defineInRange("maxMissiles", 8, 1, 32);
        builder.pop();

        builder.push("superheroLanding");
        LANDING = settings(builder, 6.0D, 5.0D, 1.0D);
        LANDING_PER_BLOCK = builder.comment("Extra damage multiplier per block fallen.").defineInRange("multiplierPerBlock", 0.25D, 0.0D, 10.0D);
        LANDING_MAX_MULTIPLIER = builder.defineInRange("maxMultiplier", 4.0D, 0.0D, 100.0D);
        LANDING_RADIUS = builder.defineInRange("radius", 4.0D, 0.0D, 32.0D);
        builder.pop();

        builder.push("flares");
        FLARES = settings(builder, 12.0D, 5.0D, 0.0D);
        FLARES_RADIUS = builder.defineInRange("radius", 8.0D, 0.0D, 64.0D);
        FLARES_FLASHBANG = builder.comment("Also lob a Scorched Guns stun grenade ahead (suit helmets from Mk2 on are flash-proof).")
                .define("flashbang", true);
        builder.pop();

        builder.push("shoulderRocket");
        SHOULDER_ROCKET = settings(builder, 10.0D, 0.0D, 3.0D);
        builder.pop();

        builder.push("laserRing");
        LASER_RING = settings(builder, 25.0D, 15.0D, 4.0D);
        LASER_RING_RADIUS = builder.defineInRange("radius", 6.0D, 0.0D, 32.0D);
        builder.pop();

        builder.push("stealth");
        STEALTH = settings(builder, 30.0D, 10.0D, 0.0D);
        STEALTH_TICKS = builder.defineInRange("durationTicks", 160, 1, 6000);
        builder.pop();

        builder.push("overcharge");
        OVERCHARGE = settings(builder, 45.0D, 0.0D, 0.0D);
        OVERCHARGE_MAX_BONUS = builder.comment("Extra unibeam damage multiplier at a full 100 energy (scales down with less).")
                .defineInRange("maxBonusMultiplier", 2.0D, 0.0D, 100.0D);
        builder.pop();

        builder.push("brace");
        BRACE = settings(builder, 20.0D, 10.0D, 0.0D);
        BRACE_TICKS = builder.defineInRange("durationTicks", 80, 1, 6000);
        builder.pop();

        builder.push("hydraulicPunch");
        HYDRAULIC_PUNCH = settings(builder, 10.0D, 10.0D, 3.0D);
        HYDRAULIC_PUNCH_STUN_TICKS = builder.comment("Alex's Caves Stunned duration.").defineInRange("stunTicks", 40, 0, 1200);
        HYDRAULIC_PUNCH_MAX_HARDNESS = builder.comment("Blocks up to this hardness break when the superpowerGriefing gamerule is on.")
                .defineInRange("maxBlockHardness", 3.0D, 0.0D, 100.0D);
        builder.pop();

        builder.push("grapple");
        GRAPPLE = settings(builder, 15.0D, 5.0D, 0.0D);
        GRAPPLE_RANGE = builder.defineInRange("range", 20.0D, 1.0D, 64.0D);
        builder.pop();

        builder.push("heavyThrow");
        HEAVY_THROW = settings(builder, 12.0D, 10.0D, 2.0D);
        HEAVY_THROW_HOLD_TICKS = builder.comment("How long a grabbed mob is held before it's thrown automatically.").defineInRange("holdTicks", 60, 1, 600);
        builder.pop();

        builder.push("starboost");
        STARBOOST = settings(builder, 10.0D, 10.0D, 0.0D);
        STARBOOST_TICKS = builder.defineInRange("durationTicks", 40, 1, 600);
        builder.pop();

        builder.push("rocketPunch");
        ROCKET_PUNCH = settings(builder, 8.0D, 10.0D, 2.0D);
        builder.pop();

        builder.push("protonCannon");
        PROTON_CANNON = settings(builder, 30.0D, 30.0D, 0.4D);
        PROTON_CANNON_RANGE = builder.defineInRange("range", 48.0D, 1.0D, 256.0D);
        PROTON_CANNON_TICKS = builder.comment("How long the beam fires.").defineInRange("durationTicks", 50, 1, 600);
        PROTON_CANNON_HIT_INTERVAL = builder.comment("Ticks between damage pulses along the beam.").defineInRange("hitIntervalTicks", 5, 1, 100);
        builder.pop();

        builder.push("grenadeLauncher");
        GRENADE_LAUNCHER = settings(builder, 12.0D, 10.0D, 1.5D);
        GRENADE_LAUNCHER_GRENADES = builder.defineInRange("grenades", 3, 1, 16);
        GRENADE_LAUNCHER_RADIUS = builder.comment("Each Scorched Guns grenade's blast radius.").defineInRange("radius", 2.5D, 0.0D, 16.0D);
        builder.pop();

        builder.push("shoulderTurret");
        SHOULDER_TURRET_DAMAGE = builder.comment("Damage of the Shoulder Turret's Scorched Guns rounds, as a multiple of the gun each round comes from.")
                .defineInRange("damageMultiplier", 0.75D, 0.0D, 1000.0D);
        builder.pop();

        builder.push("hellfireBomb");
        HELLFIRE_BOMB = settings(builder, 15.0D, 10.0D, 0.0D);
        builder.pop();

        builder.push("ordnanceDrop");
        ORDNANCE_DROP = settings(builder, 30.0D, 20.0D, 1.0D);
        ORDNANCE_DROP_MISSILES = builder.defineInRange("missiles", 6, 1, 32);
        ORDNANCE_DROP_RADIUS = builder.comment("Each missile's blast radius.").defineInRange("radius", 3.0D, 0.0D, 16.0D);
        builder.pop();

        builder.push("rally");
        RALLY = settings(builder, 40.0D, 15.0D, 0.0D);
        RALLY_RADIUS = builder.defineInRange("radius", 10.0D, 0.0D, 64.0D);
        RALLY_TICKS = builder.defineInRange("durationTicks", 200, 1, 6000);
        builder.pop();

        builder.push("nuclearMissile");
        NUCLEAR_MISSILE = settings(builder, 600.0D, 60.0D, 0.0D);
        NUCLEAR_IMMUNITY_TICKS = builder.comment("Irradiated immunity for whoever fires it.").defineInRange("firerImmunityTicks", 1200, 0, 72000);
        NUCLEAR_COUNTDOWN_SECONDS = builder.comment("Seconds between pressing the key and the launch. Pressing the key again before then cancels it. 0 launches at once.")
                .defineInRange("countdownSeconds", 5, 0, 60);
        builder.pop();

        builder.push("cryoCharge");
        CRYO_CHARGE = settings(builder, 8.0D, 10.0D, 2.0D);
        builder.pop();
        builder.push("fireCharge");
        FIRE_CHARGE = settings(builder, 8.0D, 10.0D, 2.0D);
        builder.pop();
        builder.push("arcCharge");
        ARC_CHARGE = settings(builder, 8.0D, 10.0D, 2.0D);
        ARC_CHAIN_RANGE = builder.defineInRange("chainRange", 6.0D, 0.0D, 32.0D);
        builder.pop();

        builder.push("depthCharge");
        DEPTH_CHARGE = settings(builder, 10.0D, 10.0D, 0.0D);
        builder.pop();

        builder.push("magnetPulse");
        MAGNET_PULSE = settings(builder, 15.0D, 10.0D, 0.0D);
        MAGNET_PULSE_RADIUS = builder.defineInRange("radius", 12.0D, 0.0D, 64.0D);
        builder.pop();

        builder.push("singularityRound");
        SINGULARITY = settings(builder, 45.0D, 40.0D, 8.0D);
        SINGULARITY_RADIUS = builder.comment("Black hole radius (Antarchy's Queen uses 14, the Royal Assailant Battleaxe 28).")
                .defineInRange("radius", 32.0D, 1.0D, 128.0D);
        SINGULARITY_TICKS = builder.defineInRange("activeTicks", 200, 20, 2400);
        SINGULARITY_PULL = builder.comment("Pull strength as a multiple of the Queen's.").defineInRange("pullMultiplier", 2.0D, 0.0D, 20.0D);
        SINGULARITY_RANGE = builder.defineInRange("range", 64.0D, 1.0D, 256.0D);
        builder.pop();

        builder.push("graviticUpheaval");
        UPHEAVAL = settings(builder, 20.0D, 20.0D, 3.0D);
        UPHEAVAL_RADIUS = builder.defineInRange("radius", 14.0D, 1.0D, 64.0D);
        UPHEAVAL_LIFT_TICKS = builder.comment("How long targets hang in the air before the slam.").defineInRange("liftTicks", 30, 1, 200);
        builder.pop();

        builder.push("temporalDilation");
        DILATION = settings(builder, 40.0D, 30.0D, 0.0D);
        DILATION_RADIUS = builder.defineInRange("radius", 24.0D, 1.0D, 128.0D);
        DILATION_RATE = builder.comment("Speed of everything else inside the bubble (the Queen uses 0.14).").defineInRange("rate", 0.14D, 0.01D, 1.0D);
        DILATION_TICKS = builder.defineInRange("durationTicks", 200, 1, 2400);
        builder.pop();

        builder.push("triHeadVolley");
        TRI_HEAD_VOLLEY = settings(builder, 12.0D, 15.0D, 2.0D);
        VOLLEY_CHAIN_TARGETS = builder.comment("Enemies the lightning jumps to after the first.").defineInRange("chainTargets", 6, 0, 32);
        VOLLEY_ICE_SPIKES = builder.defineInRange("iceSpikes", 5, 1, 16);
        builder.pop();

        builder.push("sovereignAegis");
        AEGIS = settings(builder, 30.0D, 20.0D, 3.0D);
        AEGIS_TICKS = builder.defineInRange("durationTicks", 120, 1, 1200);
        AEGIS_REDUCTION = builder.comment("Share of incoming damage the aegis soaks.").defineInRange("reduction", 0.8D, 0.0D, 1.0D);
        AEGIS_RETURN = builder.comment("Soaked damage is released as this multiple on top of the base blast.").defineInRange("returnMultiplier", 1.5D, 0.0D, 100.0D);
        AEGIS_RADIUS = builder.defineInRange("radius", 10.0D, 1.0D, 64.0D);
        builder.pop();

        builder.push("theSkyIsMine");
        SKY_IS_MINE = settings(builder, 30.0D, 20.0D, 2.0D);
        SKY_TICKS = builder.defineInRange("durationTicks", 200, 1, 2400);
        SKY_RADIUS = builder.comment("Flying foes inside this radius around you are slammed down and kept on the ground. Bosses are skipped.")
                .defineInRange("radius", 32.0D, 1.0D, 128.0D);
        SKY_FLIGHT_BOOST = builder.comment("Your flight speed multiplier while the decree lasts.").defineInRange("flightBoost", 1.5D, 1.0D, 10.0D);
        builder.pop();

        builder.push("handsOffTheCrown");
        HANDS_OFF_THE_CROWN = settings(builder, 25.0D, 15.0D, 1.5D);
        CROWN_TICKS = builder.comment("How long projectiles that hit you are sent back at their shooter, with damageMultiplier x repulsor added.")
                .defineInRange("durationTicks", 100, 1, 1200);
        builder.pop();

        builder.push("nightTerror");
        NIGHT_TERROR = settings(builder, 25.0D, 15.0D, 2.0D);
        TERROR_RADIUS = builder.defineInRange("radius", 16.0D, 1.0D, 64.0D);
        TERROR_TARGETS = builder.comment("How many of the nearest foes get bitten.").defineInRange("targets", 6, 1, 32);
        TERROR_DARKNESS_TICKS = builder.comment("Darkness on bitten foes; players also get Dread for this long.").defineInRange("darknessTicks", 120, 0, 2400);
        builder.pop();

        builder.push("bloodglassBurst");
        BLOODGLASS_BURST = settings(builder, 20.0D, 10.0D, 1.0D);
        BURST_RADIUS = builder.defineInRange("radius", 8.0D, 1.0D, 64.0D);
        BURST_HEAL = builder.comment("Health restored per Bloodglass heart spent (2 = one heart).").defineInRange("healPerHeart", 4.0D, 0.0D, 100.0D);
        builder.pop();

        builder.push("primalQuake");
        PRIMAL_QUAKE = settings(builder, 18.0D, 15.0D, 2.0D);
        QUAKE_RADIUS = builder.defineInRange("radius", 12.0D, 1.0D, 64.0D);
        QUAKE_LAUNCH = builder.comment("Horizontal launch speed. Ignores knockback resistance.").defineInRange("launch", 1.8D, 0.0D, 10.0D);
        builder.pop();

        builder.push("ambush");
        AMBUSH = settings(builder, 12.0D, 10.0D, 2.0D);
        AMBUSH_RANGE = builder.defineInRange("range", 24.0D, 1.0D, 128.0D);
        AMBUSH_HIDDEN_MULTIPLIER = builder.comment("Damage multiplier when you are camouflaged or the target is not targeting you.")
                .defineInRange("hiddenMultiplier", 2.0D, 1.0D, 100.0D);
        builder.pop();

        builder.push("hotPotato");
        HOT_POTATO = settings(builder, 10.0D, 8.0D, 2.0D);
        HOT_POTATO_RADIUS = builder.defineInRange("radius", 3.0D, 0.5D, 32.0D);
        HOT_POTATO_BURN_SECONDS = builder.defineInRange("burnSeconds", 6.0D, 0.0D, 60.0D);
        builder.pop();

        builder.push("invert");
        INVERT = settings(builder, 1.0D, 0.0D, 0.0D);
        builder.pop();

        builder.push("royalBoundary");
        ROYAL_BOUNDARY = settings(builder, 0.0D, 0.0D, 0.0D);
        builder.pop();

        builder.pop();
    }

    private static Settings settings(ModConfigSpec.Builder builder, double cooldown, double energy, double damage) {
        return new Settings(
                builder.defineInRange("cooldownSeconds", cooldown, 0.0D, 3600.0D),
                builder.defineInRange("energyCost", energy, 0.0D, 100.0D),
                builder.defineInRange("damageMultiplier", damage, 0.0D, 1000.0D));
    }

    public record Settings(ModConfigSpec.DoubleValue cooldownSeconds, ModConfigSpec.DoubleValue energyCost,
                           ModConfigSpec.DoubleValue damageMultiplier) {
    }
}
