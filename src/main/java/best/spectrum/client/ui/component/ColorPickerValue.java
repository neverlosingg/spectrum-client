/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.ui.component;

import best.spectrum.client.util.color.Rgba;

import java.util.HexFormat;

record ColorPickerValue(Rgba rgba, double hue, double saturation, double brightness) {
    static ColorPickerValue from(Rgba rgba) {
        return new ColorPickerValue(new Rgba(0, 0, 0, 0), 0, 0, 0).withRgba(rgba);
    }

    ColorPickerValue withRgba(Rgba next) {
        int red = next.red();
        int green = next.green();
        int blue = next.blue();
        if (red == rgba.red() && green == rgba.green() && blue == rgba.blue()) {
            return new ColorPickerValue(next, hue, saturation, brightness);
        }

        int max = Math.max(red, Math.max(green, blue));
        int delta = max - Math.min(red, Math.min(green, blue));
        double newHue = hue;
        if (delta != 0) {
            double sector;
            if (max == red) {
                sector = (green - blue) / (double) delta;
            } else if (max == green) {
                sector = (blue - red) / (double) delta + 2;
            } else {
                sector = (red - green) / (double) delta + 4;
            }
            newHue = (sector * 60 + 360) % 360;
            if (newHue == 0 && hue == 360) {
                newHue = 360;
            }
        }

        // Preserve hue in gray and saturation in black so the picker can restore them.
        return new ColorPickerValue(next, newHue, max == 0 ? saturation : delta / (double) max, max / 255d);
    }

    ColorPickerValue withHue(double next) {
        return new ColorPickerValue(rgb(next, saturation, brightness, rgba.alpha()), next, saturation, brightness);
    }

    ColorPickerValue withSurface(double saturation, double brightness) {
        return new ColorPickerValue(rgb(hue, saturation, brightness, rgba.alpha()), hue, saturation, brightness);
    }

    static Rgba rgb(double hue, double saturation, double brightness, int alpha) {
        double sector = hue / 60 % 6;
        double chroma = brightness * saturation;
        double x = chroma * (1 - Math.abs(sector % 2 - 1));
        double base = brightness - chroma;
        return switch ((int) sector) {
            case 0 -> new Rgba(byteAt(chroma, base), byteAt(x, base), byteAt(0, base), alpha);
            case 1 -> new Rgba(byteAt(x, base), byteAt(chroma, base), byteAt(0, base), alpha);
            case 2 -> new Rgba(byteAt(0, base), byteAt(chroma, base), byteAt(x, base), alpha);
            case 3 -> new Rgba(byteAt(0, base), byteAt(x, base), byteAt(chroma, base), alpha);
            case 4 -> new Rgba(byteAt(x, base), byteAt(0, base), byteAt(chroma, base), alpha);
            case 5 -> new Rgba(byteAt(chroma, base), byteAt(0, base), byteAt(x, base), alpha);
            default -> throw new IllegalArgumentException("Invalid HSV hue: " + hue);
        };
    }

    private static int byteAt(double chroma, double base) {
        return (int) Math.round((chroma + base) * 255);
    }

    static String hexDigits(String text) {
        String digits = text.strip();
        return digits.startsWith("#") ? digits.substring(1) : digits;
    }

    static Rgba parseHex(String text, int alpha) {
        String digits = hexDigits(text);
        return switch (digits.length()) {
            case 3 -> new Rgba(nibble(digits, 0), nibble(digits, 1), nibble(digits, 2), alpha);
            case 4 -> new Rgba(nibble(digits, 0), nibble(digits, 1), nibble(digits, 2), nibble(digits, 3));
            case 6 -> Rgba.parseHex("#" + digits + HexFormat.of().toHexDigits((byte) alpha));
            case 8 -> Rgba.parseHex("#" + digits);
            default -> throw new IllegalArgumentException("Use 3, 4, 6 or 8 hex digits.");
        };
    }

    private static int nibble(String digits, int index) {
        return HexFormat.fromHexDigit(digits.charAt(index)) * 17;
    }

    static int parseWholeNumber(String text, int max) {
        String digits = text.strip();
        if (digits.isEmpty() || digits.length() > 3 || !digits.chars().allMatch(c -> c >= '0' && c <= '9')) {
            throw new IllegalArgumentException("Expected a whole number from 0 to " + max);
        }
        int value = Integer.parseInt(digits, 0, digits.length(), 10);
        if (value > max) {
            throw new IllegalArgumentException("Expected a whole number from 0 to " + max);
        }
        return value;
    }
}
