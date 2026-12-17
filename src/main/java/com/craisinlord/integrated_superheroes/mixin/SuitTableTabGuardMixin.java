package com.craisinlord.integrated_superheroes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.tintankgames.marvel.network.SwitchSuitTabMessage;
import net.tintankgames.marvel.world.inventory.SuitTableMenu;
import net.tintankgames.marvel.world.level.block.entity.MarvelBlockEntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SwitchSuitTabMessage.class, remap = false)
public abstract class SuitTableTabGuardMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private static void integratedSuperheroes$guardedHandle(SwitchSuitTabMessage message, IPayloadContext context, CallbackInfo ci) {
        ci.cancel();
        context.enqueueWork(() -> {
            if (context.flow().isServerbound() && context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof SuitTableMenu menu) {
                BlockPos pos = menu.getBlockPos();
                player.serverLevel().getBlockEntity(pos, MarvelBlockEntityTypes.SUIT_TABLE.get()).ifPresent(suitTable -> {
                    suitTable.tab = message.tab();
                    player.openMenu(suitTable);
                });
            }
        });
    }
}
