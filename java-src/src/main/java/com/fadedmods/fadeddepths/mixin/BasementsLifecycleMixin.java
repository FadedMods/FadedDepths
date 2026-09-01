package com.fadedmods.fadeddepths.mixin;

import com.fadedmods.fadeddepths.FadedDepthsPlugin;
import com.fadedmods.fadeddepths.place.PlacementMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "zombie.basements.Basements")
abstract class BasementsLifecycleMixin {
    @Inject(method = "beforeLoadMetaGrid()V", at = @At("TAIL"), require = 1)
    private void fadeddepths$beforeMetaGrid(CallbackInfo callback) {
        FadedDepthsPlugin plugin = FadedDepthsPlugin.instance();
        if (plugin == null || plugin.runtime() == null) {
            return;
        }
        if (plugin.runtime().registry.placementMode == PlacementMode.NEW_WORLD_NATIVE) {
            plugin.context().getLogger().info(
                    "Faded Depths NEW_WORLD_NATIVE: basement/station registration during pre-meta-grid");
        }
    }

    @Inject(method = "afterLoadMetaGrid()V", at = @At("TAIL"), require = 1)
    private void fadeddepths$afterMetaGrid(CallbackInfo callback) {
        FadedDepthsPlugin plugin = FadedDepthsPlugin.instance();
        if (plugin == null || plugin.runtime() == null) {
            return;
        }
        plugin.context().getLogger().info("Faded Depths afterLoadMetaGrid; floors="
                + plugin.runtime().registry.floors.size());
    }

    @Inject(method = "onNewChunkLoaded(Lzombie/iso/IsoChunk;)V", at = @At("TAIL"), require = 1)
    private void fadeddepths$onNewChunk(zombie.iso.IsoChunk chunk, CallbackInfo callback) {
        com.fadedmods.fadeddepths.world.ChunkHook.onMainThreadLoaded(chunk);
    }
}
