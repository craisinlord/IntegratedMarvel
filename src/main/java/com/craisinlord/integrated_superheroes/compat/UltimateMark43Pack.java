package com.craisinlord.integrated_superheroes.compat;

import com.craisinlord.integrated_superheroes.IntegratedSuperheroes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class UltimateMark43Pack {
    private UltimateMark43Pack() {
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES || !ModCompat.ANTARCHY) {
            return;
        }
        event.addPackFinders(IntegratedSuperheroes.id("resourcepacks/ultimate_mark_43"), PackType.CLIENT_RESOURCES,
                Component.literal("Ultimate Mark 43"), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
