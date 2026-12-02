/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.ui.clickgui.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ClickGuiScreen extends Screen {
    public ClickGuiScreen() {
        super(Component.translatable("screen.spectrum.clickgui"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {
        ClickGuiController.close();
    }

    @Override
    public boolean canInterruptWithAnotherScreen() {
        return true;
    }

    @Override
    public boolean isAllowedInPortal() {
        return true;
    }
}
