/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.event.EventManager;
import best.spectrum.client.event.MouseInputEvent;
import best.spectrum.client.module.ModuleManager;
import best.spectrum.client.module.input.ModuleInput;
import best.spectrum.client.module.input.BindCapture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void spectrum$onButton(long window, MouseButtonInfo event, int action, CallbackInfo ci) {
        if (window == minecraft.getWindow().handle() && BindCapture.mouse(action, event)) {
            ci.cancel();
            return;
        }
        if (ModuleInput.isGameplayInput(minecraft, window)) {
            ModuleInput.onMouse(ModuleManager.getInstance(), action, event);
        }
        EventManager.getInstance().post(new MouseInputEvent(event, action));
    }
}
