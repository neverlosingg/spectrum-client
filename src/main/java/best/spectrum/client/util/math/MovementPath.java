/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.math;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MovementPath {
    private MovementPath() {
    }

    public static boolean canMove(Entity entity, Vec3 from, Vec3 to, boolean requireGround) {
        Level level = entity.level();
        AABB start = entity.getBoundingBox().move(from.subtract(entity.position()));
        Vec3 movement = to.subtract(from);
        AABB end = start.move(movement);
        AABB swept = start.minmax(end);
        return level.getWorldBorder().isWithinBounds(swept.minX, swept.minZ)
                && level.getWorldBorder().isWithinBounds(swept.maxX, swept.maxZ)
                && level.hasChunksAt(Mth.floor(swept.minX), Mth.floor(swept.minZ),
                Mth.floor(swept.maxX), Mth.floor(swept.maxZ))
                && level.noCollision(entity, end)
                && avoidsOtherFluids(level, swept, start, movement)
                && (!requireGround || hasGround(entity, end))
                && Entity.collideBoundingBox(entity, movement, start, level, level.getEntityCollisions(entity, swept))
                .distanceToSqr(movement) < 1.0E-8D;
    }

    public static boolean hasGround(Entity entity, Vec3 position) {
        return hasGround(entity, entity.getBoundingBox().move(position.subtract(entity.position())));
    }

    private static boolean hasGround(Entity entity, AABB bounds) {
        return entity.level().getBlockCollisions(entity, bounds.move(0D, -0.05D, 0D)).iterator().hasNext();
    }

    private static boolean avoidsOtherFluids(Level level, AABB bounds, AABB start, Vec3 movement) {
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            final FluidState fluid = level.getFluidState(pos);
            if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER)
                    && start.collidedAlongVector(movement, fluid.getShape(level, pos)
                    .move(pos.getX(), pos.getY(), pos.getZ()).toAabbs())) {
                return false;
            }
        }
        return true;
    }
}
