/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.module.ModuleManager;
import best.spectrum.client.module.impl.movement.modules.Sprint;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Input;sprint()Z"
    ))
    private boolean spectrum$requestSprint(boolean sprintPressed) {
        if (!sprintPressed) {
            ModuleManager.getInstance().find(Sprint.class).orElseThrow();
        }
        return true;
    }
}
