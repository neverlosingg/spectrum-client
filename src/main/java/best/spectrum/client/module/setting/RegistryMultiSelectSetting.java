/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

import net.minecraft.core.Registry;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

public final class RegistryMultiSelectSetting<T> extends Setting<Set<T>> {
    private final Registry<T> registry;
    private final List<T> choices;

    private RegistryMultiSelectSetting(Builder<T> builder) {
        Registry<T> registry = builder.registry;
        Predicate<? super T> filter = builder.filter;
        super(builder, values -> copyChoices(values, choice -> registry.getResourceKey(choice).isPresent()
                && filter.test(choice)));
        this.registry = registry;
        choices = registry.stream().filter(filter).toList();
    }

    public static <T> Builder<T> builder(String key, Registry<T> registry) {
        return new Builder<>(key, registry);
    }

    public Registry<T> registry() {
        return registry;
    }

    public List<T> choices() {
        return choices;
    }

    public static final class Builder<T> extends Setting.Builder<Set<T>, Builder<T>> {
        private final Registry<T> registry;
        private Predicate<? super T> filter = choice -> true;

        private Builder(String key, Registry<T> registry) {
            super(key, Set.of());
            this.registry = Objects.requireNonNull(registry, "registry");
        }

        @Override
        Builder<T> self() {
            return this;
        }

        public Builder<T> filterChoices(Predicate<? super T> filter) {
            this.filter = Objects.requireNonNull(filter, "filter");
            return this;
        }

        public RegistryMultiSelectSetting<T> build() {
            return new RegistryMultiSelectSetting<>(this);
        }
    }
}
