/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.color;

import java.util.HexFormat;

public record Rgba(int red, int green, int blue, int alpha) {
    private static final HexFormat HEX = HexFormat.of().withUpperCase();

    public Rgba {
        requireChannel(red);
        requireChannel(green);
        requireChannel(blue);
        requireChannel(alpha);
    }

    public static Rgba fromArgb(int argb) {
        return new Rgba(argb >>> 16 & 0xFF, argb >>> 8 & 0xFF, argb & 0xFF, argb >>> 24);
    }

    public int argb() {
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    public static Rgba parseHex(String hex) {
        if (hex == null || hex.length() != 9 || hex.charAt(0) != '#') {
            throw new IllegalArgumentException("Expected #RRGGBBAA");
        }
        int rgba = HexFormat.fromHexDigits(hex, 1, hex.length());
        return new Rgba(rgba >>> 24, rgba >>> 16 & 0xFF, rgba >>> 8 & 0xFF, rgba & 0xFF);
    }

    public String toHex() {
        return "#" + HEX.toHexDigits(red << 24 | green << 16 | blue << 8 | alpha);
    }

    private static void requireChannel(int channel) {
        if (channel < 0 || channel > 255) {
            throw new IllegalArgumentException("Color channel outside [0, 255]: " + channel);
        }
    }
}
