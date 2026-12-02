/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.ui.clickgui;

record Rect(float x, float y, float width, float height) {
    float right() {
        return x + width;
    }

    float bottom() {
        return y + height;
    }

    boolean contains(float px, float py) {
        return px >= x && px < right() && py >= y && py < bottom();
    }

    boolean overlaps(Rect other) {
        return width > 0 && height > 0 && other.width > 0 && other.height > 0
                && x < other.right() && right() > other.x && y < other.bottom() && bottom() > other.y;
    }

    Rect intersect(Rect other) {
        float left = Math.max(x, other.x);
        float top = Math.max(y, other.y);
        return new Rect(left, top, Math.max(0, Math.min(right(), other.right()) - left),
                Math.max(0, Math.min(bottom(), other.bottom()) - top));
    }
}
