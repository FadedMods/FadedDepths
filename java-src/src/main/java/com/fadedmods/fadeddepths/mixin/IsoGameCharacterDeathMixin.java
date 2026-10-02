package com.fadedmods.fadeddepths.mixin;

import com.fadedmods.fadeddepths.dungeon.DeathService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zombie.characters.IsoGameCharacter;

@Mixin(targets = "zombie.characters.IsoGameCharacter")
abstract class IsoGameCharacterDeathMixin {
    @Inject(method = "die()V", at = @At("HEAD"), cancellable = true, require = 1)
    private void fadeddepths$die(CallbackInfo callback) {
        if (DeathService.trySaveLivingPlayer((IsoGameCharacter) (Object) this)) {
            callback.cancel();
        }
    }

    @Inject(
            method = "Kill(Lzombie/characters/IsoGameCharacter;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private void fadeddepths$kill(IsoGameCharacter killer, CallbackInfo callback) {
        if (DeathService.trySaveLivingPlayer((IsoGameCharacter) (Object) this)) {
            callback.cancel();
        }
    }
}
