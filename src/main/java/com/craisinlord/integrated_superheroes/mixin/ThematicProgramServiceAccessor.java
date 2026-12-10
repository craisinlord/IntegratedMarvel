package com.craisinlord.integrated_superheroes.mixin;

import bond.thematic.api.content.program.net.ProgramService;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ProgramService.class, remap = false)
public interface ThematicProgramServiceAccessor {
    @Accessor("server")
    static void integratedSuperheroes$setServer(MinecraftServer server) {
        throw new AssertionError();
    }
}
