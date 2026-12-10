package com.craisinlord.integrated_superheroes.compat;

import com.craisinlord.antarchy.content.client.renderer.RoyalBlackHoleRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class RoyalSuitAntarchyClient {
    private RoyalSuitAntarchyClient() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RoyalSuitAntarchy.SINGULARITY.get(), (EntityRendererProvider) RoyalBlackHoleRenderer::new);
    }
}
