/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public abstract class ModuleRegistry {
    private final ModuleCategory category;
    private final List<Module> modules = new ArrayList<>();

    protected ModuleRegistry(ModuleCategory category) {
        this.category = Objects.requireNonNull(category);
    }

    protected final void register(Module module) {
        modules.add(Objects.requireNonNull(module));
    }

    final ModuleCategory category() {
        return category;
    }

    final List<Module> modules() {
        return List.copyOf(modules);
    }
}
