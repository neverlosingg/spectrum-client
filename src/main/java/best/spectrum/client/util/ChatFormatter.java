/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ChatFormatter {
    private ChatFormatter() {
    }

    public static void info(String message) {
        send(message, ChatFormatting.GRAY);
    }

    public static void warning(String message) {
        send(message, ChatFormatting.YELLOW);
    }

    public static void success(String message) {
        send(message, ChatFormatting.GREEN);
    }

    public static void error(String message) {
        send(message, ChatFormatting.RED);
    }

    private static void send(String message, ChatFormatting color) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }
        client.execute(() -> {
            if (client.gui != null) {
                client.gui.hud.getChat().addClientSystemMessage(Component.empty()
                        .append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal("Spectrum").withStyle(ChatFormatting.AQUA))
                        .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(message).withStyle(color)));
            }
        });
    }
}
