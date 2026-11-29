/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public record NumericRange(double min, double max) {
    public NumericRange {
        if (!Double.isFinite(min) || !Double.isFinite(max)) {
            throw new IllegalArgumentException("Expected finite range endpoints");
        }
        if (min > max) {
            throw new IllegalArgumentException("Minimum exceeds maximum: " + min + " > " + max);
        }
    }
}
