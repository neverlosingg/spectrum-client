/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.util.render.GuiCompositor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.WindowRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Redirect(method = {"draw", "tryEnableScissor"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/state/WindowRenderState;guiScale:I"), require = 3)
    private int spectrum$usePhysicalGuiPixels(WindowRenderState window) {
        return GuiCompositor.usesFramebufferCoordinates((GuiRenderer) (Object) this) ? 1 : window.guiScale;
    }
}
