package com.craisinlord.integrated_superheroes.hero;

import com.craisinlord.integrated_superheroes.compat.ViltrumiteBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ViltrumitePower {
    public static final String ID = "viltrumite_blood_omni_man";
    private static final String SUIT_GIVEN_TAG = "integrated_superheroes.viltrumite_suit_given";
    public static final Map<String, String> SUITS = Map.of(
            "conquest", "skin_conquest",
            "lucan", "skin_lucan",
            "thula", "skin_thula",
            "vidor", "skin_vidor"
    );
    private static final String SLIM_SUIT = "skin_thula";

    private ViltrumitePower() {
    }

    public static HeroPower create(Supplier<Item> syringe) {
        return new HeroPower(
                ID,
                "Viltrumite Blood (Omni-Man)",
                syringe,
                MarvelBalanceConfig.VILTRUMITE,
                List.of(),
                List.of(HeroToggles.WHEEL),
                List.of(HeroToggles.SUPERSONIC),
                new HeroPower.Hooks() {
                    @Override
                    public void tick(ServerPlayer player) {
                        ViltrumiteBridge.grant(player);
                        // Suit goes on once per injection; after that /viltrumite skin|cape belong to the player.
                        if (player.tickCount % 20 == 0 && MarvelBalanceConfig.VILTRUMITE_SUIT.get() && player.addTag(SUIT_GIVEN_TAG)) {
                            ViltrumiteBridge.setSuit(player, MarvelBalanceConfig.VILTRUMITE_SUIT_SKIN.get(), MarvelBalanceConfig.VILTRUMITE_SUIT_CAPE.get());
                        }
                    }

                    @Override
                    public void extract(ServerPlayer player) {
                        ViltrumiteBridge.revoke(player);
                        player.removeTag(SUIT_GIVEN_TAG);
                        if (ViltrumiteBridge.wearsSuit(player, MarvelBalanceConfig.VILTRUMITE_SUIT_SKIN.get())
                                || SUITS.values().stream().anyMatch(skin -> ViltrumiteBridge.wearsSuit(player, skin))) {
                            ViltrumiteBridge.setSuit(player, ViltrumiteBridge.SUIT_OFF, ViltrumiteBridge.SUIT_OFF);
                        }
                    }

                    @Override
                    public void death(ServerPlayer player, LivingDeathEvent event) {
                        if (ViltrumiteBridge.hasScourge(player)) {
                            HeroPowers.strip(player, HeroPowers.get(ID));
                            player.displayClientMessage(Component.translatable("integrated_superheroes.viltrumite.scourged"), false);
                        }
                    }
                }
        );
    }

    public static void lookChosen(ServerPlayer player, String look) {
        player.addTag(SUIT_GIVEN_TAG);
        String named = SUITS.get(look);
        if (named != null) {
            ViltrumiteBridge.setSuit(player, named, ViltrumiteBridge.SUIT_OFF);
            ViltrumiteBridge.setModel(player, SLIM_SUIT.equals(named) ? "slim" : "default");
        } else if ("default".equals(look) && MarvelBalanceConfig.VILTRUMITE_SUIT.get()) {
            ViltrumiteBridge.setSuit(player, MarvelBalanceConfig.VILTRUMITE_SUIT_SKIN.get(), MarvelBalanceConfig.VILTRUMITE_SUIT_CAPE.get());
            ViltrumiteBridge.setModel(player, "default");
        } else {
            ViltrumiteBridge.setSuit(player, ViltrumiteBridge.SUIT_OFF, ViltrumiteBridge.SUIT_OFF);
        }
    }

    public static void applyStats(ServerPlayer player) {
        ViltrumiteBridge.applyStats(player,
                MarvelBalanceConfig.VILTRUMITE_BASE_DAMAGE.get().floatValue(),
                MarvelBalanceConfig.VILTRUMITE_DAMAGE_REDUCTION.get().floatValue(),
                MarvelBalanceConfig.VILTRUMITE_DAMAGE_IGNORE.get().floatValue(),
                MarvelBalanceConfig.VILTRUMITE_HEAL_FACTOR.get().floatValue(),
                MarvelBalanceConfig.VILTRUMITE_MAX_FLIGHT_SPEED.get().floatValue(),
                MarvelBalanceConfig.VILTRUMITE_THROTTLE.get().floatValue());
    }
}
