/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.event.AttackEvent;
import best.spectrum.client.event.EventManager;
import best.spectrum.client.event.UseItemEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
    @WrapMethod(method = "attack")
    private void spectrum$attack(Player player, Entity target, Operation<Void> original) {
        if (!(player instanceof LocalPlayer localPlayer)) {
            original.call(player, target);
            return;
        }

        EventManager events = EventManager.getInstance();
        AttackEvent.PRE event = new AttackEvent.PRE(localPlayer, target);
        events.post(event);
        if (event.isCancelled()) {
            return;
        }

        original.call(player, target);
        events.post(new AttackEvent.POST(localPlayer, target));
    }

    @WrapMethod(method = "useItem")
    private InteractionResult spectrum$useItem(Player player, InteractionHand hand,
                                               Operation<InteractionResult> original) {
        if (!(player instanceof LocalPlayer localPlayer)) {
            return original.call(player, hand);
        }

        EventManager events = EventManager.getInstance();
        UseItemEvent.PRE event = new UseItemEvent.PRE(localPlayer, hand);
        events.post(event);
        if (event.isCancelled()) {
            return InteractionResult.FAIL;
        }

        InteractionResult result = original.call(player, hand);
        events.post(new UseItemEvent.POST(localPlayer, hand, result));
        return result;
    }
}
