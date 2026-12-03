/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.input;

import best.spectrum.client.SpectrumClient;
import best.spectrum.client.config.ConfigManager;
import best.spectrum.client.module.Module;
import best.spectrum.client.module.ModuleManager;
import best.spectrum.client.util.ChatFormatter;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BindCapture {
    private static Module target;
    private static boolean awaitingEnter;
    private static boolean gameplayStarted;
    private static final Set<Integer> pressedKeys = new HashSet<>();
    private static final Set<Integer> pressedButtons = new HashSet<>();

    private BindCapture() {}

    public static boolean isActive() {
        return target != null;
    }

    public static void start(Module module) {
        target = module;
        awaitingEnter = true;
        gameplayStarted = false;
        pressedKeys.clear();
        pressedButtons.clear();
        ChatFormatter.info("Press a key to bind " + module.name() + "; Escape to cancel.");
    }

    public static void tick(Minecraft minecraft) {
        if (target == null) return;
        if (ModuleInput.isGameplayInput(minecraft, minecraft.getWindow().handle())) {
            gameplayStarted = true;
        } else if (gameplayStarted) {
            target = null;
            ChatFormatter.info("Bind capture cancelled.");
        }
    }

    public static boolean keyboard(int action, KeyEvent event) {
        if (target == null) return false;
        if (!validContext()) return false;
        if (awaitingEnter) {
            if (action == InputConstants.RELEASE
                    && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
                awaitingEnter = false;
            }
            return action != InputConstants.RELEASE;
        }
        if (action == InputConstants.PRESS && !event.repeat()) {
            pressedKeys.add(event.key());
        }
        if (action != InputConstants.RELEASE) return true;
        if (!pressedKeys.remove(event.key())) return false;
        if (event.key() == InputConstants.KEY_ESCAPE) {
            finish(Keybind.UNBOUND);
            return true;
        }
        InputConstants.Key key = InputConstants.getKey(event);
        if (key.equals(InputConstants.UNKNOWN)) return true;
        int modifiers = event.modifiers() & (InputConstants.MOD_CONTROL | InputConstants.MOD_ALT | InputConstants.MOD_SHIFT | InputConstants.MOD_SUPER);
        int ownModifier = switch (event.key()) {
            case InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL -> InputConstants.MOD_CONTROL;
            case InputConstants.KEY_LALT, InputConstants.KEY_RALT -> InputConstants.MOD_ALT;
            case InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT -> InputConstants.MOD_SHIFT;
            case InputConstants.KEY_LGUI, InputConstants.KEY_RGUI -> InputConstants.MOD_SUPER;
            default -> 0;
        };
        if (ownModifier != 0 && (modifiers & ~ownModifier) != 0) return true;
        if (event.key() == InputConstants.KEY_PERIOD && modifiers == 0) {
            ChatFormatter.error("Period is reserved for opening chat; choose another key.");
            return true;
        }
        finish(Keybind.fromInput(key, modifiers & ~ownModifier));
        return true;
    }

    public static boolean mouse(int action, MouseButtonInfo event) {
        if (target == null) return false;
        if (!validContext()) return false;
        if (awaitingEnter) return action != InputConstants.RELEASE;
        if (action == InputConstants.PRESS) {
            pressedButtons.add(event.button());
        }
        if (action == InputConstants.RELEASE && !pressedButtons.remove(event.button())) return false;
        if (action == InputConstants.RELEASE && !event.isLeftMouse() && !event.isRightMouse()) {
            finish(Keybind.fromInput(InputConstants.Type.MOUSE.getOrCreate(event.button()), 0));
        }
        return true;
    }

    private static boolean validContext() {
        Minecraft minecraft = Minecraft.getInstance();
        if (ModuleInput.isGameplayInput(minecraft, minecraft.getWindow().handle())) {
            gameplayStarted = true;
            return true;
        }
        target = null;
        ChatFormatter.info("Bind capture cancelled.");
        return false;
    }

    private static String describe(Keybind bind) {
        List<String> keys = new ArrayList<>();
        if ((bind.modifiers() & InputConstants.MOD_CONTROL) != 0) {
            keys.add("Ctrl");
        }
        if ((bind.modifiers() & InputConstants.MOD_ALT) != 0) {
            keys.add("Alt");
        }
        if ((bind.modifiers() & InputConstants.MOD_SHIFT) != 0) {
            keys.add("Shift");
        }
        if ((bind.modifiers() & InputConstants.MOD_SUPER) != 0) {
            keys.add("Super");
        }
        keys.add(bind.key().getDisplayName().getString());
        return String.join(" + ", keys);
    }

    private static void finish(Keybind bind) {
        Module module = target;
        target = null;
        ModuleManager.getInstance().setKeybind(module, bind);
        try {
            ConfigManager.getInstance().saveActive();
            ChatFormatter.success(bind.isBound() ? "Bound " + module.name() + " to " + describe(bind) + "." : "Cleared bind for " + module.name() + ".");
        } catch (IOException failure) {
            SpectrumClient.LOGGER.error("Could not save bind for {}", module.id(), failure);
            ChatFormatter.error("Bind changed, but could not save the active config.");
        }
    }
}
