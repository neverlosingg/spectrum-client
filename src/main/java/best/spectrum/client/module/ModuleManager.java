/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module;

import best.spectrum.client.SpectrumClient;
import best.spectrum.client.module.impl.client.ClientRegistry;
import best.spectrum.client.module.impl.combat.CombatRegistry;
import best.spectrum.client.module.impl.exploit.ExploitRegistry;
import best.spectrum.client.module.impl.misc.MiscRegistry;
import best.spectrum.client.module.impl.movement.MovementRegistry;
import best.spectrum.client.module.impl.player.PlayerRegistry;
import best.spectrum.client.module.impl.render.RenderRegistry;
import best.spectrum.client.module.input.Keybind;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Module state and lifecycle hooks are owned by the Minecraft client thread. */
public final class ModuleManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpectrumClient.MOD_ID);
    private static final List<ModuleCategory> CATEGORIES = List.of(ModuleCategory.values());
    private static volatile ModuleManager instance;

    private final List<Module> modules;
    private final Map<ModuleCategory, List<Module>> byCategory;
    private final Map<String, Module> byId;
    private final Map<Class<? extends Module>, Module> byClass;

    public static void init() {
        init(Map.of());
    }

    /** Initializes modules once. Saved states by module ID override the declared defaults. */
    public static synchronized void init(Map<String, Boolean> savedEnabledStates) {
        if (instance == null) {
            Map<String, Boolean> savedStates = Map.copyOf(savedEnabledStates);
            registerModules().applyInitialEnabledStates(savedStates);
        }
    }

    /** Registers modules so their settings and binds can be restored before lifecycle hooks run. */
    public static synchronized ModuleManager registerModules() {
        if (instance == null) {
            instance = new ModuleManager(new CombatRegistry(), new MovementRegistry(), new PlayerRegistry(),
                    new RenderRegistry(), new ExploitRegistry(), new MiscRegistry(), new ClientRegistry());
        }
        return instance;
    }

    public static ModuleManager getInstance() {
        ModuleManager current = instance;
        if (current == null) {
            throw new IllegalStateException("Module manager has not been initialized");
        }
        return current;
    }

    ModuleManager(ModuleRegistry... registries) {
        Map<ModuleCategory, List<Module>> categoryModules = new EnumMap<>(ModuleCategory.class);
        for (ModuleRegistry registry : registries) {
            if (categoryModules.putIfAbsent(registry.category(), registry.modules()) != null) {
                throw new IllegalArgumentException("Duplicate registry for " + registry.category());
            }
        }

        List<Module> ordered = new ArrayList<>();
        Map<String, Module> ids = new HashMap<>();
        Map<Class<? extends Module>, Module> classes = new HashMap<>();
        for (ModuleCategory category : CATEGORIES) {
            for (Module module : categoryModules.getOrDefault(category, List.of())) {
                if (ids.putIfAbsent(module.id(), module) != null) {
                    throw new IllegalArgumentException("Duplicate module ID: " + module.id());
                }
                if (classes.putIfAbsent(module.getClass(), module) != null) {
                    throw new IllegalArgumentException("Duplicate module class: " + module.getClass().getName());
                }
                module.validateRegistration();
                ordered.add(module);
            }
        }
        categoryModules.forEach((category, entries) -> entries.forEach(module -> module.register(category)));
        modules = List.copyOf(ordered);
        byCategory = Map.copyOf(categoryModules);
        byId = Map.copyOf(ids);
        byClass = Map.copyOf(classes);
    }

    public List<ModuleCategory> categories() {
        return CATEGORIES;
    }

    public List<Module> modules() {
        return modules;
    }

    public List<Module> modules(ModuleCategory category) {
        return byCategory.getOrDefault(category, List.of());
    }

    public Optional<Module> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public <M extends Module> Optional<M> find(Class<M> type) {
        return Optional.ofNullable(type.cast(byClass.get(type)));
    }

    public void toggle(Module module) {
        setEnabled(module, !module.isEnabled());
    }

    public void setEnabled(Module module, boolean enabled) {
        requireRegistered(module);
        module.setEnabled(enabled);
    }

    public void setKeybind(Module module, Keybind bind) {
        requireRegistered(module);
        module.setKeybind(bind);
    }

    void applyInitialEnabledStates(Map<String, Boolean> savedEnabledStates) {
        for (Module module : modules) {
            boolean enabled = savedEnabledStates.getOrDefault(module.id(), module.enabledByDefault());
            try {
                setEnabled(module, enabled);
            } catch (RuntimeException | Error failure) {
                LOGGER.error("Failed to initialize enabled state for module {}", module.id(), failure);
            }
        }
    }

    public void dispatchKeybind(Keybind pressed) {
        if (!pressed.isBound()) {
            return;
        }
        List<Module> exact = new ArrayList<>();
        List<Module> bare = new ArrayList<>();
        for (Module module : modules) {
            Keybind bind = module.keybind();
            if (bind.equals(pressed)) {
                exact.add(module);
            } else if (bind.modifiers() == 0 && bind.key().equals(pressed.key())) {
                bare.add(module);
            }
        }
        // Resolve all matches before lifecycle hooks can change another module's bind.
        for (Module module : exact.isEmpty() ? bare : exact) {
            try {
                toggle(module);
            } catch (RuntimeException | Error failure) {
                LOGGER.error("Failed to toggle module {} from its keybind", module.id(), failure);
            }
        }
    }

    private void requireRegistered(Module module) {
        if (byClass.get(module.getClass()) != module) {
            throw new IllegalArgumentException("Module is not registered with this manager: " + module.id());
        }
    }
}
