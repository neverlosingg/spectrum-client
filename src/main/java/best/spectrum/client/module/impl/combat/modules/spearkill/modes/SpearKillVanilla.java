/*
 * Copyright (c) 2026 Spectrum Development
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.impl.combat.modules.spearkill.modes;

import best.spectrum.client.event.ClientTickEndEvent;
import best.spectrum.client.event.EntityDamageEvent;
import best.spectrum.client.event.EventManager;
import best.spectrum.client.event.SendMovementPacketsEvent;
import best.spectrum.client.event.Subscribe;
import best.spectrum.client.event.TeleportEvent;
import best.spectrum.client.event.WorldChangeEvent;
import best.spectrum.client.module.setting.BooleanSetting;
import best.spectrum.client.module.setting.DoubleSetting;
import best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.Plan;
import best.spectrum.client.util.math.FovUtil;
import best.spectrum.client.util.math.MovementPath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.MAX_OFFSET;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.POSITION_STEP;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.aimPoint;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.canFollow;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.canSeeTarget;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.canStrike;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.canTravel;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.closingSpeed;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.descentWaypoints;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.eyesAt;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.findDetour;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.nextFallDistance;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.pitchTo;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.planCharge;
import static best.spectrum.client.module.impl.combat.modules.spearkill.modes.SpearKillPathing.targetOwner;

public final class SpearKillVanilla {
    private static final int AIM_TICKS = 2;
    private static final int HIT_TIMEOUT = 10;
    private static final int APPROACH_TICK_GAP = 2;

    private final Options options;
    private final DisabledReturn disabledReturn = new DisabledReturn();
    private Charge charge;
    private boolean attemptedCharge;
    private boolean withheldTickEnd;
    private int lastUseTicks;
    private int nextPlanTick;

    public SpearKillVanilla(Options options) {
        this.options = options;
    }

    public record Options(BooleanSupplier enabled, BooleanSetting players, BooleanSetting hostiles,
                          DoubleSetting range, DoubleSetting fov, DoubleSetting speed, BooleanSetting returnToStart) {
    }

    public void onSendMovement(SendMovementPacketsEvent.Pre event) {
        LocalPlayer player = event.player();
        if (charge != null && charge.returning) {
            if (!player.isUsingItem() || player.getTicksUsingItem() < lastUseTicks) {
                clearAttempt();
            }
            advanceReturn(player, event);
            return;
        }
        KineticWeapon weapon = player.getUseItem().get(DataComponents.KINETIC_WEAPON);
        int useTicks = player.getTicksUsingItem();
        if (!player.isUsingItem() || weapon == null || weapon.damageConditions().isEmpty() || useTicks < lastUseTicks) {
            clearAttempt();
            finishCharge(player, event);
            return;
        }
        lastUseTicks = useTicks;

        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || Minecraft.getInstance().gui.screen() != null || useTicks > weapon.computeDamageUseDuration()) {
            finishCharge(player, event);
            return;
        }

        if (charge == null) {
            if ((!player.onGround() && !player.isInWater()) || attemptedCharge || player.tickCount < nextPlanTick
                    || useTicks < weapon.delayTicks() - AIM_TICKS) {
                return;
            }
            Entity target = closestTarget(player);
            if (target == null) {
                return;
            }
            Plan plan = planCharge(player, target, weapon, options.speed().get());
            charge = plan == null ? null : new Charge(player, target, plan);
            if (charge == null) {
                nextPlanTick = player.tickCount + 4;
            } else {
                attemptedCharge = true;
                if (charge.isRouted()) {
                    advanceApproach(player, event);
                    return;
                }
                Vec3 initial = charge.plan.departure();
                double distance = charge.plan.start().distanceTo(charge.plan.departure());
                if (distance > MAX_OFFSET) {
                    initial = charge.plan.start().lerp(charge.plan.departure(), MAX_OFFSET / distance);
                    charge.stagePending = true;
                }
                charge.moveTo(initial);
                event.replaceWith(positionPacket(player, initial, charge.yaw, charge.pitch));
            }
            return;
        }

        if (charge.player != player || movedAwayFromStart(player)) {
            finishCharge(player, event);
            return;
        }
        if (charge.isRouted() && charge.nextWaypoint < charge.plan.approach().size()) {
            advanceApproach(player, event);
            return;
        }
        if (charge.stagePending) {
            if (!isEligible(player, charge.target) || !canSeeTarget(player, charge.target)
                    || !MovementPath.canMove(player, charge.plan.start(), charge.plan.departure(), player.onGround())
                    || !MovementPath.canMove(player, charge.plan.departure(), charge.plan.impact(), player.onGround())) {
                finishCharge(player, event);
                return;
            }
            updateAim(player, charge);
            charge.stagePending = false;
            charge.stageTick = player.tickCount;
            for (int i = 0; i < 2; i++) {
                player.connection.getConnection().send(new ServerboundMovePlayerPacket.Rot(charge.yaw, charge.pitch, player.onGround(), false), null, false);
            }
            charge.moveTo(charge.plan.departure());
            event.replaceWith(positionPacket(player, charge.plan.departure(), charge.yaw, charge.pitch));
            return;
        }
        if (charge.strikeTick >= 0) {
            if (player.tickCount - charge.strikeTick >= HIT_TIMEOUT) {
                finishCharge(player, event);
            } else {
                event.cancel();
            }
            return;
        }
        if (!isEligible(player, charge.target) || (!charge.isRouted() && !canSeeTarget(player, charge.target))) {
            finishCharge(player, event);
            return;
        }
        boolean aimChanged = updateAim(player, charge);
        boolean onGround = charge.isRouted() ? MovementPath.hasGround(player, charge.plan.departure()) : player.onGround();
        // The client advances its use timer before sending movement; the server may
        // still be one tick behind when it evaluates the weapon.
        // Flying dragon parts can keep changing angle through the entire damage window.
        if ((aimChanged && !(charge.target instanceof EnderDragonPart))
                || player.tickCount - charge.stageTick < AIM_TICKS || useTicks < weapon.delayTicks() + 2) {
            if (aimChanged) {
                player.connection.send(new ServerboundMovePlayerPacket.Rot(charge.yaw, charge.pitch, onGround, false));
            }
            event.cancel();
            return;
        }

        AttackRange reach = player.getAttackRangeWith(player.getUseItem());
        Vec3 eyes = eyesAt(player, charge.plan.impact());
        Vec3 movement = charge.plan.impact().subtract(charge.plan.departure());
        float pitch = charge.pitch;
        Vec3 look = Vec3.directionFromRotation(pitch, charge.yaw);
        double closingSpeed = closingSpeed(look, movement, KineticWeapon.getMotion(targetOwner(charge.target)));
        if (!canStrike(player, charge.target, eyes, look, movement, closingSpeed, reach, weapon,
                useTicks - weapon.delayTicks(), charge.prediction)
                || !canTravel(player, charge.plan.departure(), charge.plan.impact(), reach.hitboxMargin(), !charge.isRouted() && player.onGround())
                || (charge.isRouted() ? !canFollow(player, charge.plan.impact(), charge.plan.retreat(), reach.hitboxMargin())
                : !canTravel(player, charge.plan.impact(), player.position(), reach.hitboxMargin(), player.onGround()))) {
            finishCharge(player, event);
            return;
        }

        charge.strikeTick = player.tickCount;
        for (int i = 0; i < 3; i++) {
            player.connection.getConnection().send(new ServerboundMovePlayerPacket.Rot(charge.yaw, pitch, onGround, false), null, false);
        }
        charge.moveTo(charge.plan.impact());
        if (charge.isRouted()) {
            event.replaceWith(routePacket(player, charge.plan.impact(), charge.yaw, pitch));
        } else {
            event.replaceWith(positionPacket(player, charge.plan.impact(), charge.yaw, pitch));
        }
    }

    private void advanceApproach(LocalPlayer player, SendMovementPacketsEvent.Pre event) {
        if (charge.nextWaypoint > 0 && player.tickCount - charge.stageTick < APPROACH_TICK_GAP) {
            event.cancel();
            return;
        }
        Vec3 next = charge.plan.approach().get(charge.nextWaypoint);
        if (!isEligible(player, charge.target)
                || !canTravel(player, charge.lastSentPosition, next, charge.plan.hitboxMargin(), false)) {
            finishCharge(player, event);
            return;
        }
        charge.nextWaypoint++;
        charge.moveTo(next);
        updateAim(player, charge);
        charge.stageTick = player.tickCount;
        event.replaceWith(routePacket(player, next, charge.yaw, charge.pitch));
    }

    private void finishCharge(LocalPlayer player, SendMovementPacketsEvent.Pre event) {
        if (charge == null || charge.player != player || canUseDirectReturn(player)) {
            stop();
            return;
        }
        releaseTickEnd();
        charge.returning = true;
        charge.followPlayerOnReturn = charge.isRouted() && movedAwayFromStart(player);
        advanceReturn(player, event);
    }

    private boolean movedAwayFromStart(LocalPlayer player) {
        return player.position().distanceToSqr(charge.plan.start()) > POSITION_STEP * POSITION_STEP;
    }

    private boolean canUseDirectReturn(LocalPlayer player) {
        return !charge.isRouted() && canTravel(player, charge.lastSentPosition, player.position(),
                charge.plan.hitboxMargin(), player.onGround());
    }

    private void advanceReturn(LocalPlayer player, SendMovementPacketsEvent.Pre event) {
        if (charge.player != player || !player.isAlive() || player.isSpectator() || player.isPassenger()) {
            stop();
            return;
        }
        Vec3 destination = charge.followPlayerOnReturn ? player.position() : charge.plan.start();
        if (charge.followPlayerOnReturn && (charge.returnPath == null
                || (charge.nextReturnWaypoint == charge.returnPath.size() - 1
                && !destination.equals(charge.returnPath.getLast())))) {
            charge.returnPath = descentWaypoints(player, charge.lastSentPosition, List.of(destination), charge.fallDistance);
            charge.nextReturnWaypoint = 0;
            charge.returnDetourAttempted = false;
        } else if (charge.returnPath == null) {
            if (!charge.isRouted()) {
                charge.returnPath = descentWaypoints(player, charge.lastSentPosition, List.of(charge.plan.start()), charge.fallDistance);
            } else if (charge.strikeTick >= 0) {
                charge.returnPath = charge.plan.retreat();
            } else {
                List<Vec3> backtrack = new ArrayList<>(charge.plan.approach().subList(0, Math.max(0, charge.nextWaypoint - 1)).reversed());
                backtrack.add(charge.plan.start());
                charge.returnPath = descentWaypoints(player, charge.lastSentPosition, backtrack, charge.fallDistance);
            }
        }
        Vec3 next = charge.returnPath.isEmpty() ? null : charge.returnPath.get(charge.nextReturnWaypoint);
        if (next == null || !canTravel(player, charge.lastSentPosition, next, charge.plan.hitboxMargin(), false)) {
            if (charge.returnDetourAttempted) {
                stopAtLastPosition(player);
                return;
            }
            charge.returnDetourAttempted = true;
            List<Vec3> detour = findDetour(player, charge.lastSentPosition, destination, charge.plan.hitboxMargin());
            charge.returnPath = descentWaypoints(player, charge.lastSentPosition, detour, charge.fallDistance);
            charge.nextReturnWaypoint = 0;
            if (charge.returnPath.isEmpty() || !canFollow(player, charge.lastSentPosition, charge.returnPath, charge.plan.hitboxMargin())) {
                stopAtLastPosition(player);
                return;
            }
            next = charge.returnPath.getFirst();
        }
        charge.moveTo(next);
        event.replaceWith(routePacket(player, next, player.getYRot(), player.getXRot()));
        if (++charge.nextReturnWaypoint == charge.returnPath.size()) {
            if (!charge.followPlayerOnReturn) {
                player.setPos(next);
                player.setOnGround(MovementPath.hasGround(player, next));
            }
            stop();
        }
    }

    private void stopAtLastPosition(LocalPlayer player) {
        player.setPos(charge.lastSentPosition);
        player.setOnGround(MovementPath.hasGround(player, charge.lastSentPosition));
        stop();
    }

    private Entity closestTarget(LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double maxRange = options.range().get();
        double maxRangeSquared = maxRange * maxRange;
        double maxAngle = options.fov().get();
        Entity best = null;
        double bestAngle = Double.POSITIVE_INFINITY;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Entity target : player.level().getEntities(player, player.getBoundingBox().inflate(maxRange),
                entity -> isEligible(player, entity))) {
            Vec3 offset = aimPoint(target).subtract(eyes);
            double distance = offset.lengthSqr();
            if (distance > maxRangeSquared) {
                continue;
            }
            double angle = FovUtil.angleBetween(look, offset);
            if (angle <= maxAngle && (angle < bestAngle || (angle == bestAngle && distance < bestDistance))
                    && canSeeTarget(player, target)) {
                best = target;
                bestAngle = angle;
                bestDistance = distance;
            }
        }
        return best;
    }

    public void onClientTickEnd(ClientTickEndEvent event) {
        if (charge != null && charge.player == event.player() && !charge.returning && charge.strikeTick >= 0
                && charge.player.tickCount - charge.strikeTick <= 2) {
            event.cancel();
            withheldTickEnd = true;
        } else {
            withheldTickEnd = false;
        }
    }

    public void onDamage(EntityDamageEvent event) {
        if (charge != null && !charge.returning && charge.strikeTick >= 0 && event.target() == targetOwner(charge.target)
                && event.source().getEntity() == charge.player && event.source().is(DamageTypes.SPEAR)) {
            if (!options.returnToStart().get()) {
                charge.player.setPos(charge.plan.impact());
                if (charge.isRouted()) {
                    charge.player.setOnGround(MovementPath.hasGround(charge.player, charge.plan.impact()));
                }
                stop();
            } else if (canUseDirectReturn(charge.player)) {
                stop();
            } else {
                releaseTickEnd();
                charge.returning = true;
            }
        }
    }

    public void onWorldChange(WorldChangeEvent event) {
        reset();
    }

    public void onTeleport(TeleportEvent event) {
        if (charge != null && event.player() == charge.player) {
            stop();
        }
    }

    public void onDisable() {
        if (charge == null || Minecraft.getInstance().player != charge.player || canUseDirectReturn(charge.player)) {
            reset();
            return;
        }
        clearAttempt();
        releaseTickEnd();
        charge.returning = true;
        // Complete the return after the module's normal event handlers are disabled.
        EventManager.getInstance().register(disabledReturn);
    }

    private final class DisabledReturn {
        @Subscribe
        private void onMovement(SendMovementPacketsEvent.Pre event) {
            if (!options.enabled().getAsBoolean() && charge != null) {
                advanceReturn(event.player(), event);
            }
        }

        @Subscribe
        private void onCorrection(TeleportEvent event) {
            onTeleport(event);
        }

        @Subscribe
        private void onWorldSwitch(WorldChangeEvent event) {
            reset();
        }
    }

    private boolean isEligible(LocalPlayer player, Entity target) {
        Entity owner = targetOwner(target);
        return ((options.players().get() && owner instanceof Player)
                || (options.hostiles().get() && owner instanceof Enemy
                && (!(owner instanceof NeutralMob) || (owner instanceof Enderman enderman && enderman.isCreepy()))))
                && owner.isAttackable() && PiercingWeapon.canHitEntity(player, target)
                && (!(target instanceof EnderDragonPart part) || (owner.isAlive()
                && part.parentMob.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.DYING));
    }

    private static boolean updateAim(LocalPlayer player, Charge charge) {
        Vec3 position = charge.target.getClientPosition();
        int tick = player.tickCount;
        if (position.distanceToSqr(charge.lastTargetPosition) > 1.0E-6D && tick > charge.lastTargetTick) {
            Vec3 delta = position.subtract(charge.lastTargetPosition);
            charge.targetVelocity = delta.lengthSqr() > 1D
                    ? Vec3.ZERO : delta.scale(1D / (tick - charge.lastTargetTick));
            charge.lastTargetPosition = position;
            charge.lastTargetTick = tick;
        }
        Vec3 prediction = tick - charge.lastTargetTick <= 4 ? charge.targetVelocity.scale(2D) : Vec3.ZERO;
        if (prediction.lengthSqr() > 1D) {
            prediction = prediction.normalize();
        }
        charge.prediction = prediction;
        Vec3 offset = aimPoint(charge.target).add(prediction).subtract(eyesAt(player, charge.plan.impact()));
        float yaw = offset.horizontalDistanceSqr() < 1.0E-8D
                ? charge.yaw : (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
        float pitch = pitchTo(offset);
        boolean changed = Math.abs(Mth.wrapDegrees(yaw - charge.yaw)) > 0.5F
                || Math.abs(pitch - charge.pitch) > 0.5F;
        charge.yaw = yaw;
        charge.pitch = pitch;
        return changed;
    }

    private static ServerboundMovePlayerPacket.PosRot positionPacket(LocalPlayer player, Vec3 position, float yaw, float pitch) {
        return new ServerboundMovePlayerPacket.PosRot(position, yaw, pitch, player.onGround(), false);
    }

    private static ServerboundMovePlayerPacket.PosRot routePacket(LocalPlayer player, Vec3 position, float yaw, float pitch) {
        return new ServerboundMovePlayerPacket.PosRot(position, yaw, pitch, MovementPath.hasGround(player, position), false);
    }

    private void clearAttempt() {
        attemptedCharge = false;
        lastUseTicks = 0;
        nextPlanTick = 0;
    }

    private void reset() {
        clearAttempt();
        stop();
    }

    private void stop() {
        if (charge != null) {
            releaseTickEnd();
            charge = null;
            EventManager.getInstance().unregister(disabledReturn);
        }
    }

    private void releaseTickEnd() {
        if (withheldTickEnd && Minecraft.getInstance().player == charge.player) {
            charge.player.connection.send(ServerboundClientTickEndPacket.INSTANCE);
        }
        withheldTickEnd = false;
    }

    private static final class Charge {
        private final LocalPlayer player;
        private final Entity target;
        private final Plan plan;
        private Vec3 lastSentPosition;
        private double fallDistance;
        private boolean returning;
        private boolean followPlayerOnReturn;
        private int nextWaypoint;
        private List<Vec3> returnPath;
        private int nextReturnWaypoint;
        private boolean returnDetourAttempted;
        private float yaw;
        private float pitch;
        private int stageTick;
        private boolean stagePending;
        private Vec3 lastTargetPosition;
        private Vec3 targetVelocity = Vec3.ZERO;
        private Vec3 prediction = Vec3.ZERO;
        private int lastTargetTick;
        private int strikeTick = -1;

        private Charge(LocalPlayer player, Entity target, Plan plan) {
            this.player = player;
            this.target = target;
            this.plan = plan;
            this.lastSentPosition = plan.start();
            this.fallDistance = player.fallDistance;
            this.yaw = plan.yaw();
            this.pitch = plan.pitch();
            this.stageTick = player.tickCount;
            this.lastTargetPosition = target.getClientPosition();
            this.lastTargetTick = player.tickCount;
        }

        private void moveTo(Vec3 position) {
            fallDistance = nextFallDistance(fallDistance, lastSentPosition, position);
            lastSentPosition = position;
        }

        private boolean isRouted() {
            return plan.isRouted();
        }
    }
}
