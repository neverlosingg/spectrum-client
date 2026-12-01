/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.math;

import net.minecraft.world.phys.Vec3;

public final class FovUtil {
    private FovUtil() {
    }

    public static double angleBetween(Vec3 first, Vec3 second) {
        return Math.toDegrees(Math.atan2(first.cross(second).length(), first.dot(second)));
    }
}
