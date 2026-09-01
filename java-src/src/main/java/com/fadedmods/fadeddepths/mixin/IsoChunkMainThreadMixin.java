package com.fadedmods.fadeddepths.mixin;

import com.fadedmods.fadeddepths.world.ChunkHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zombie.iso.IsoChunk;

@Mixin(targets = "zombie.iso.IsoChunk")
abstract class IsoChunkMainThreadMixin {
    @Inject(method = "loadInMainThread()V", at = @At("RETURN"), require = 1)
    private void fadeddepths$afterMainThreadLoad(CallbackInfo callback) {
        ChunkHook.onMainThreadLoaded((IsoChunk) (Object) this);
    }
}
