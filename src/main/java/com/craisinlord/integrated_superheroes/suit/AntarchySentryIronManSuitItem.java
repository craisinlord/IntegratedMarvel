package com.craisinlord.integrated_superheroes.suit;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.Util;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.tintankgames.marvel.client.model.MarvelModels;
import net.tintankgames.marvel.world.item.MarvelArmorMaterials;
import net.tintankgames.marvel.world.item.MarvelItems;
import net.tintankgames.marvel.world.item.SentryIronManSuitItem;

import java.util.List;

public class AntarchySentryIronManSuitItem extends SentryIronManSuitItem {
    private final String suit;
    private final int markNumber;
    private final boolean centurion;
    private String nameKey;

    public AntarchySentryIronManSuitItem(String suit, int markNumber, boolean centurion, TagKey<Item> armorTag, Type type, Properties properties) {
        super(MarvelArmorMaterials.IRON_MAN_IRON_DIAMOND, type, armorTag, List.of(),
                centurion
                        ? List.of(MarvelItems.REPULSOR.get(), MarvelItems.UNIBEAM.get(), MarvelItems.CENTURION_BLADE.get())
                        : List.of(MarvelItems.REPULSOR.get(), MarvelItems.UNIBEAM.get()),
                properties);
        this.suit = suit;
        this.markNumber = markNumber;
        this.centurion = centurion;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public ModelLayerLocation modelFactory(Type type, ItemStack itemStack) {
        return centurion ? MarvelModels.ironManCenturionSuit(type) : super.modelFactory(type, itemStack);
    }

    @Override
    public String getDescriptionId() {
        if (nameKey == null) {
            nameKey = Util.makeDescriptionId("item", BuiltInRegistries.ITEM.getKey(this));
        }
        return nameKey;
    }

    @Override
    public Component mark() {
        return Component.translatable("container.suit_charger." + IntegratedSuperheroes.MODID + "." + suit);
    }

    @Override
    public Component hudMark() {
        return Component.translatable("gui.iron_man." + IntegratedSuperheroes.MODID + "." + suit);
    }

    @Override
    public Component sentryName() {
        return Component.translatable("entity." + IntegratedSuperheroes.MODID + ".iron_man_sentry." + suit);
    }

    @Override
    public int markNumber() {
        return markNumber;
    }

    @Override
    public Component veronicaName() {
        return Component.translatable("gui.veronica." + IntegratedSuperheroes.MODID + "." + suit);
    }
}
