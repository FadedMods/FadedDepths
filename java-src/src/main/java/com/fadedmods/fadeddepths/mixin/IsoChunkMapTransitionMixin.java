package com.fadedmods.fadeddepths.mixin;

import com.fadedmods.fadeddepths.world.NativeCommitter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zombie.characters.IsoGameCharacter;

/** Hold the SP streaming destination until the authoritative handoff completes. */
@Mixin(targets = "zombie.iso.IsoChunkMap")
abstract class IsoChunkMapTransitionMixin {
    @Inject(method = "ProcessChunkPos(Lzombie/characters/IsoGameCharacter;)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void fadeddepths$holdDestination(IsoGameCharacter character, CallbackInfo callback) {
        if (NativeCommitter.holdPlayerStreamWindow(character)) callback.cancel();
    }
}
