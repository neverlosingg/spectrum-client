/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.command.impl;

import best.spectrum.client.command.ClientCommand;
import best.spectrum.client.module.Module;
import best.spectrum.client.module.ModuleManager;
import best.spectrum.client.module.input.BindCapture;
import best.spectrum.client.util.ChatFormatter;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.suggestions.SuggestionContext;

public final class BindCommand implements ClientCommand {
    @Override public String name() { return "bind"; }
    @Override public String description() { return "Bind a module to a key."; }

    @Override public void build(LiteralArgumentBuilder<SuggestionContext> command) {
        command.then(RequiredArgumentBuilder.<SuggestionContext, String>argument("module", StringArgumentType.word())
                .suggests((context, builder) -> SuggestionContext.suggest(
                        ModuleManager.getInstance().modules().stream().filter(Module::isToggleable).map(Module::id), builder))
                .executes(context -> {
                    String id = StringArgumentType.getString(context, "module");
                    Module module = ModuleManager.getInstance().find(id).orElse(null);
                    if (module == null) {
                        ChatFormatter.error("Unknown module: " + id + ".");
                        return 0;
                    }
                    if (!module.isToggleable()) {
                        ChatFormatter.error(module.name() + " is a settings-only module and cannot be bound.");
                        return 0;
                    }
                    BindCapture.start(module);
                    return 1;
                }));
    }
}
