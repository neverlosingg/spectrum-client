/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.command.CommandManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.SuggestionBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {
    @Shadow @Final private Screen screen;
    @Shadow @Final private EditBox input;
    @Shadow private CompletableFuture<Suggestions> pendingSuggestions;

    @Inject(method = "updateCommandInfo", at = @At("HEAD"))
    private void spectrum$clearSuggestionsBeforePrefix(CallbackInfo ci) {
        if (input.getCursorPosition() == 0 && spectrum$isLocal()) {
            pendingSuggestions = null;
        }
    }

    // Take the command path with the original text so Brigadier ranges include the prefix offset.
    @ModifyExpressionValue(method = "updateCommandInfo", at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/brigadier/StringReader;peek()C"
    ))
    private char spectrum$recognizePrefix(char firstCharacter) {
        return spectrum$isLocal() ? '/' : firstCharacter;
    }

    @WrapOperation(method = { "updateCommandInfo", "fillNodeUsage" }, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;commandSuggestions()Lnet/minecraft/commands/SuggestionBox;"
    ))
    private SuggestionBox spectrum$selectDispatcher(ClientPacketListener connection, Operation<SuggestionBox> original) {
        return spectrum$isLocal() ? CommandManager.suggestionBox() : original.call(connection);
    }

    @ModifyExpressionValue(method = { "updateUsageInfo", "hasAllowedInput" }, at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/gui/components/CommandSuggestions;commandsAllowed:Z"
    ))
    private boolean spectrum$allowLocalCommands(boolean vanillaAllowed) {
        return vanillaAllowed || spectrum$isLocal();
    }

    @Unique
    private boolean spectrum$isLocal() {
        return screen instanceof ChatScreen && CommandManager.isLocal(input.getValue());
    }
}
