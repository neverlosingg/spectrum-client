/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.suggestions.SuggestionContext;

import java.util.List;

public interface ClientCommand {
    String name();

    String description();

    default List<String> aliases() {
        return List.of();
    }

    void build(LiteralArgumentBuilder<SuggestionContext> command);
}
