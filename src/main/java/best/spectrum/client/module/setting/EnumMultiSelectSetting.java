/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class EnumMultiSelectSetting<E extends Enum<E>> extends Setting<Set<E>> {
    private final List<E> choices;

    private EnumMultiSelectSetting(Builder<E> builder) {
        Class<E> enumType = builder.enumType;
        super(builder, values -> copyChoices(values, enumType::isInstance));
        choices = List.of(enumType.getEnumConstants());
    }

    public static <E extends Enum<E>> Builder<E> builder(String key, Class<E> enumType) {
        return new Builder<>(key, enumType);
    }

    public List<E> choices() {
        return choices;
    }

    public static final class Builder<E extends Enum<E>> extends Setting.Builder<Set<E>, Builder<E>> {
        private final Class<E> enumType;

        private Builder(String key, Class<E> enumType) {
            super(key, Set.of());
            this.enumType = Objects.requireNonNull(enumType, "enumType");
        }

        @Override
        Builder<E> self() {
            return this;
        }

        public EnumMultiSelectSetting<E> build() {
            return new EnumMultiSelectSetting<>(this);
        }
    }
}
