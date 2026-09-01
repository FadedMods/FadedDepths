package com.fadedmods.fadeddepths.mixin;

import com.fadedmods.fadeddepths.lua.LuaBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "zombie.Lua.LuaManager")
abstract class LuaLoadMixin {
    @Inject(
            method = "RunLuaInternal(Ljava/lang/String;Z)Ljava/lang/Object;",
            at = @At("RETURN"),
            require = 1
    )
    private static void fadeddepths$afterLuaLoad(
            String path,
            boolean rewriteEvents,
            CallbackInfoReturnable<Object> callback
    ) {
        LuaBridge.bindWhenLuaReady(path);
    }
}
