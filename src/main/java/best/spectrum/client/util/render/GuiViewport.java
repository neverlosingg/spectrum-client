/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.render;

import com.mojang.blaze3d.platform.Window;

public final class GuiViewport {
    private final int widthPixels;
    private final int heightPixels;
    private final int widthGui;
    private final int heightGui;
    private final float boardScale;
    private final float pixelScale;

    private GuiViewport(Window window, double scalePercent) {
        widthPixels = Math.max(1, window.getWidth());
        heightPixels = Math.max(1, window.getHeight());
        widthGui = Math.max(1, window.getGuiScaledWidth());
        heightGui = Math.max(1, window.getGuiScaledHeight());
        double fit = Math.max(0.78, Math.min(window.getScreenWidth() / 1368.0, window.getScreenHeight() / 768.0));
        boardScale = (float) (0.7 * scalePercent / 100.0 * fit);
        pixelScale = boardScale * window.getPixelDensity();
    }

    public static GuiViewport of(Window window, double scalePercent) {
        return new GuiViewport(window, scalePercent);
    }

    public float width() {
        return widthPixels / pixelScale;
    }

    public float height() {
        return heightPixels / pixelScale;
    }

    public float boardScale() {
        return boardScale;
    }

    public float pixelScale() {
        return pixelScale;
    }

    public float pixel() {
        return 1f / pixelScale;
    }

    public float snap(float coordinate) {
        return Math.round(coordinate * pixelScale) / pixelScale;
    }

    public float designX(double guiX) {
        return (float) (guiX * widthPixels / widthGui / pixelScale);
    }

    public float designY(double guiY) {
        return (float) (guiY * heightPixels / heightGui / pixelScale);
    }
}
