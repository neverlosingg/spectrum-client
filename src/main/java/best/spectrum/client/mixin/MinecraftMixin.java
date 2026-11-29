/*
 * Copyright (c) 2026 Spectrum Development
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.config.ConfigManager;
import best.spectrum.client.event.EventManager;
import best.spectrum.client.event.TickEvent;
import best.spectrum.client.event.WorldChangeEvent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void spectrum$preTick(CallbackInfo callback) {
        EventManager.getInstance().post(new TickEvent.Pre((Minecraft) (Object) this));
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void spectrum$postTick(CallbackInfo callback) {
        EventManager.getInstance().post(new TickEvent.Post((Minecraft) (Object) this));
    }

    @WrapOperation(
            method = {"setLevel", "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", "clearClientLevel"},
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/Minecraft;level:Lnet/minecraft/client/multiplayer/ClientLevel;",
                    opcode = Opcodes.PUTFIELD
            ),
            require = 3
    )
    private void spectrum$changeWorld(Minecraft minecraft, ClientLevel level, Operation<Void> original) {
        ClientLevel previous = minecraft.level;
        original.call(minecraft, level);
        ClientLevel current = minecraft.level;
        if (previous != current) {
            EventManager.getInstance().post(new WorldChangeEvent(previous, current));
        }
    }

    @Inject(method = "exitWorldAndClose", at = @At("HEAD"))
    private void spectrum$saveConfig(CallbackInfo callback) {
        ConfigManager.saveOnShutdown();
    }
}
