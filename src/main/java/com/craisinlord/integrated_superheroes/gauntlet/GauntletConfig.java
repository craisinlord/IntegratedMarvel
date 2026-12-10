package com.craisinlord.integrated_superheroes.gauntlet;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GauntletConfig {
    public static final ModConfigSpec SPEC;
    private static final Map<String, List<ModConfigSpec.BooleanValue>> ABILITIES = new LinkedHashMap<>();
    private static final Map<String, List<ModConfigSpec.IntValue>> COOLDOWNS = new LinkedHashMap<>();
    private static final Map<String, List<ModConfigSpec.IntValue>> REQUIRED = new LinkedHashMap<>();
    private static final List<Double> DEFAULT_POWER = List.of(0.6D, 0.7D, 0.8D, 0.9D, 1.0D);
    private static final List<Double> DEFAULT_EXTENT = List.of(0.5D, 0.6D, 0.75D, 0.9D, 1.0D);
    private static final List<Double> DEFAULT_COOLDOWN = List.of(2.0D, 1.75D, 1.5D, 1.25D, 1.0D);
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> RESONANCE_POWER;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> RESONANCE_EXTENT;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> RESONANCE_COOLDOWN;
    public static final ModConfigSpec.DoubleValue BOSS_DAMAGE_BELOW_FULL;
    public static final ModConfigSpec.DoubleValue POWER_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue INFINITY_TIER;
    public static final ModConfigSpec.BooleanValue TERRAIN_GRIEFING;
    public static final ModConfigSpec.BooleanValue WORLD_WIDE_EFFECTS;
    public static final ModConfigSpec.IntValue REALITY_ECHO_TICKS;
    public static final ModConfigSpec.IntValue REALITY_MAX_REGION_VOLUME;
    public static final ModConfigSpec.IntValue BLOCK_EDITS_PER_TICK;
    public static final ModConfigSpec.IntValue SOUL_ALLY_CAP;
    public static final ModConfigSpec.IntValue BANISH_DISTANCE;
    public static final ModConfigSpec.IntValue REWIND_SECONDS;
    public static final ModConfigSpec.DoubleValue CHRONOSTASIS_RADIUS;
    public static final ModConfigSpec.IntValue TIME_LOOP_COOLDOWN;
    public static final ModConfigSpec.IntValue TIME_SURGE_TICK_MULTIPLIER;
    public static final ModConfigSpec.IntValue TIME_SURGE_CHUNK_RADIUS;
    public static final ModConfigSpec.IntValue TIME_SURGE_DAY_SPEED;
    public static final ModConfigSpec.IntValue TIME_SURGE_BLOCK_ENTITY_TICKS;
    public static final ModConfigSpec.BooleanValue SNAP_SPARE_OWNED;
    public static final ModConfigSpec.BooleanValue SNAP_SPARE_NAMED;
    public static final ModConfigSpec.BooleanValue SNAP_SPARE_VILLAGERS;
    public static final ModConfigSpec.BooleanValue SNAP_SPARE_PLAYERS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("abilities");
        for (String stone : GauntletAbilities.STONES) {
            builder.push(stone);
            List<ModConfigSpec.BooleanValue> values = new ArrayList<>();
            for (GauntletAbility ability : GauntletAbilities.forStone(stone)) {
                values.add(builder.define(ability.id(), true));
            }
            ABILITIES.put(stone, values);
            builder.pop();
        }
        builder.pop();
        builder.push("cooldowns");
        for (String stone : GauntletAbilities.STONES) {
            builder.push(stone);
            List<ModConfigSpec.IntValue> values = new ArrayList<>();
            for (GauntletAbility ability : GauntletAbilities.forStone(stone)) {
                values.add(builder.defineInRange(ability.id(), ability.defaultCooldown(), 0, 72000));
            }
            COOLDOWNS.put(stone, values);
            builder.pop();
        }
        builder.pop();
        builder.push("resonance");
        builder.comment("Stones needed in the gauntlet before each ability can be used. Snap always needs all six.")
                .push("requiredStones");
        for (String stone : GauntletAbilities.STONES) {
            if (stone.equals("snap")) continue;
            builder.push(stone);
            List<ModConfigSpec.IntValue> values = new ArrayList<>();
            for (GauntletAbility ability : GauntletAbilities.forStone(stone)) {
                values.add(builder.defineInRange(ability.id(), ability.defaultRequiredStones(), 1, 6));
            }
            REQUIRED.put(stone, values);
            builder.pop();
        }
        builder.pop();
        RESONANCE_POWER = builder.comment("Damage and strength multiplier with 1 to 5 Stones. Six Stones in a gauntlet is the Infinity tier.")
                .defineList("power", DEFAULT_POWER, () -> 1.0D, value -> value instanceof Double d && d > 0.0D && d <= 10.0D);
        RESONANCE_EXTENT = builder.comment("Radius, range and duration multiplier with 1 to 5 Stones.")
                .defineList("extent", DEFAULT_EXTENT, () -> 1.0D, value -> value instanceof Double d && d > 0.0D && d <= 10.0D);
        RESONANCE_COOLDOWN = builder.comment("Cooldown multiplier with 1 to 5 Stones.")
                .defineList("cooldown", DEFAULT_COOLDOWN, () -> 1.0D, value -> value instanceof Double d && d > 0.0D && d <= 10.0D);
        BOSS_DAMAGE_BELOW_FULL = builder.comment("Damage multiplier for gauntlet hits on bosses until the gauntlet holds all six Stones.")
                .defineInRange("bossDamageBelowFull", 0.5D, 0.0D, 1.0D);
        builder.pop();
        builder.push("general");
        POWER_MULTIPLIER = builder.defineInRange("powerMultiplier", 1.0D, 0.1D, 10.0D);
        INFINITY_TIER = builder.define("infinityTier", true);
        TERRAIN_GRIEFING = builder.define("terrainGriefing", true);
        WORLD_WIDE_EFFECTS = builder.define("worldWideEffects", true);
        BLOCK_EDITS_PER_TICK = builder.defineInRange("blockEditsPerTick", 1024, 16, 65536);
        builder.pop();
        builder.push("reality");
        REALITY_MAX_REGION_VOLUME = builder.comment("Largest region the clipboard copies; doubled with every stone in the Gauntlet")
                .defineInRange("maxRegionVolume", 16384, 1, 1048576);
        REALITY_ECHO_TICKS = builder.comment("How long a pasted mob lasts before it fades, in ticks")
                .defineInRange("echoLifetimeTicks", 1200, 20, 72000);
        builder.pop();
        builder.push("space");
        BANISH_DISTANCE = builder.defineInRange("banishDistance", 5000, 64, 1000000);
        builder.pop();
        builder.push("soul");
        SOUL_ALLY_CAP = builder.defineInRange("allyCap", 8, 0, 64);
        builder.pop();
        builder.push("time");
        REWIND_SECONDS = builder.defineInRange("rewindSeconds", 10, 2, 60);
        CHRONOSTASIS_RADIUS = builder.comment("Chronostasis freezes everything within this many blocks of the wielder. 0 freezes the whole dimension.")
                .defineInRange("chronostasisRadius", 64.0D, 0.0D, 4096.0D);
        TIME_LOOP_COOLDOWN = builder.defineInRange("timeLoopCooldown", 6000, 0, 720000);
        builder.pop();
        builder.push("timeSurge");
        TIME_SURGE_TICK_MULTIPLIER = builder.defineInRange("tickMultiplier", 20, 1, 200);
        TIME_SURGE_CHUNK_RADIUS = builder.defineInRange("chunkRadius", 4, 1, 8);
        TIME_SURGE_DAY_SPEED = builder.defineInRange("daySpeed", 20, 0, 200);
        TIME_SURGE_BLOCK_ENTITY_TICKS = builder.defineInRange("blockEntityTicks", 8, 0, 64);
        builder.pop();
        builder.push("snap");
        SNAP_SPARE_OWNED = builder.define("spareOwned", true);
        SNAP_SPARE_NAMED = builder.define("spareNamed", true);
        SNAP_SPARE_VILLAGERS = builder.define("spareVillagers", true);
        SNAP_SPARE_PLAYERS = builder.define("sparePlayers", false);
        builder.pop();
        SPEC = builder.build();
    }

    private GauntletConfig() {
    }

    private static volatile Map<String, List<Boolean>> syncedEnabled;
    private static volatile Boolean syncedInfinityTier;
    private static volatile Map<String, List<Integer>> syncedRequired;

    public static GauntletConfigSyncPayload syncPayload() {
        List<Boolean> flags = new ArrayList<>();
        List<Integer> required = new ArrayList<>();
        for (String stone : GauntletAbilities.STONES) {
            for (ModConfigSpec.BooleanValue value : ABILITIES.get(stone)) flags.add(value.get());
            for (int index = 0; index < GauntletAbilities.count(stone); index++) required.add(requiredStones(stone, index));
        }
        return new GauntletConfigSyncPayload(flags, INFINITY_TIER.get(), required);
    }

    public static void applySync(GauntletConfigSyncPayload payload) {
        Map<String, List<Boolean>> synced = new LinkedHashMap<>();
        Map<String, List<Integer>> required = new LinkedHashMap<>();
        int cursor = 0;
        for (String stone : GauntletAbilities.STONES) {
            List<Boolean> flags = new ArrayList<>();
            List<Integer> needs = new ArrayList<>();
            for (int index = 0; index < GauntletAbilities.count(stone); index++) {
                flags.add(cursor < payload.enabled().size() ? payload.enabled().get(cursor) : Boolean.TRUE);
                needs.add(cursor < payload.required().size() ? payload.required().get(cursor)
                        : GauntletAbilities.get(stone, index).defaultRequiredStones());
                cursor++;
            }
            synced.put(stone, List.copyOf(flags));
            required.put(stone, List.copyOf(needs));
        }
        syncedEnabled = synced;
        syncedRequired = required;
        syncedInfinityTier = payload.infinityTier();
    }

    public static void clearSync() {
        syncedEnabled = null;
        syncedRequired = null;
        syncedInfinityTier = null;
    }

    public static int requiredStones(String stone, int abilityIndex) {
        if (stone.equals("snap")) return 6;
        Map<String, List<Integer>> synced = syncedRequired;
        if (synced != null) {
            List<Integer> needs = synced.get(stone);
            if (needs != null && abilityIndex >= 0 && abilityIndex < needs.size()) return needs.get(abilityIndex);
        }
        List<ModConfigSpec.IntValue> values = SPEC.isLoaded() ? REQUIRED.get(stone) : null;
        if (values != null && abilityIndex >= 0 && abilityIndex < values.size()) return values.get(abilityIndex).get();
        GauntletAbility ability = GauntletAbilities.get(stone, abilityIndex);
        return ability == null ? 1 : ability.defaultRequiredStones();
    }

    public static double resonancePower(int stones) {
        return curve(RESONANCE_POWER, DEFAULT_POWER, stones);
    }

    public static double resonanceExtent(int stones) {
        return curve(RESONANCE_EXTENT, DEFAULT_EXTENT, stones);
    }

    public static double resonanceCooldown(int stones) {
        return curve(RESONANCE_COOLDOWN, DEFAULT_COOLDOWN, stones);
    }

    public static double bossDamageBelowFull() {
        return SPEC.isLoaded() ? BOSS_DAMAGE_BELOW_FULL.get() : BOSS_DAMAGE_BELOW_FULL.getDefault();
    }

    private static double curve(ModConfigSpec.ConfigValue<List<? extends Double>> value, List<Double> fallback, int stones) {
        List<? extends Double> values = SPEC.isLoaded() ? value.get() : fallback;
        if (values.isEmpty()) values = fallback;
        int index = Math.clamp(stones - 1, 0, values.size() - 1);
        return values.get(index);
    }

    public static boolean isEnabled(String stone, int abilityIndex) {
        Map<String, List<Boolean>> synced = syncedEnabled;
        if (synced != null) {
            List<Boolean> flags = synced.get(stone);
            return flags != null && abilityIndex >= 0 && abilityIndex < flags.size() && flags.get(abilityIndex);
        }
        List<ModConfigSpec.BooleanValue> values = ABILITIES.get(stone);
        return values != null && abilityIndex >= 0 && abilityIndex < values.size()
                && values.get(abilityIndex).get();
    }

    public static boolean hasEnabledAbility(String stone) {
        Map<String, List<Boolean>> synced = syncedEnabled;
        if (synced != null) return synced.getOrDefault(stone, List.of()).contains(Boolean.TRUE);
        List<ModConfigSpec.BooleanValue> values = ABILITIES.get(stone);
        return values != null && values.stream().anyMatch(ModConfigSpec.BooleanValue::get);
    }

    public static int cooldown(String stone, int abilityIndex, int fallback) {
        List<ModConfigSpec.IntValue> values = COOLDOWNS.get(stone);
        return values != null && abilityIndex >= 0 && abilityIndex < values.size() ? values.get(abilityIndex).get() : fallback;
    }

    public static double powerMultiplier() {
        return POWER_MULTIPLIER.get();
    }

    public static boolean infinityTierEnabled() {
        Boolean synced = syncedInfinityTier;
        return synced != null ? synced : INFINITY_TIER.get();
    }

    public static boolean griefing() {
        return TERRAIN_GRIEFING.get();
    }

    public static boolean worldWide() {
        return WORLD_WIDE_EFFECTS.get();
    }
}
