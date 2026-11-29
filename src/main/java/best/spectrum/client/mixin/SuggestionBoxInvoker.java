/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SuggestionBox.class)
public interface SuggestionBoxInvoker {
    @Invoker("<init>")
    static SuggestionBox spectrum$create(CommandDispatcher<SuggestionContext> dispatcher) {
        throw new AssertionError();
    }
}
