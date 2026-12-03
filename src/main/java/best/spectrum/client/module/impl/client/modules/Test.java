/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.impl.client.modules;

import best.spectrum.client.module.Module;
import best.spectrum.client.module.setting.BooleanSetting;
import best.spectrum.client.module.setting.ColorSetting;
import best.spectrum.client.module.setting.DoubleSetting;
import best.spectrum.client.module.setting.EnumMultiSelectSetting;
import best.spectrum.client.module.setting.EnumSetting;
import best.spectrum.client.module.setting.FloatSetting;
import best.spectrum.client.module.setting.IntSetting;
import best.spectrum.client.module.setting.KeybindSetting;
import best.spectrum.client.module.setting.LongSetting;
import best.spectrum.client.module.setting.NumericRange;
import best.spectrum.client.module.setting.RangeSetting;
import best.spectrum.client.module.setting.RegistryMultiSelectSetting;
import best.spectrum.client.module.setting.RegistrySetting;
import best.spectrum.client.module.setting.SettingGroup;
import best.spectrum.client.module.setting.TextSetting;
import best.spectrum.client.util.color.Rgba;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.Set;

public final class Test extends Module {
    public Test() {
        super("Test", "Try Spectrum settings, from numeric sliders and registry selections to the RGBA color picker.");
        addGroup(SettingGroup.builder("color")
                .add(ColorSetting.builder("tint").defaultValue(new Rgba(150, 204, 245, 204))
                        .description("Red, green, blue and alpha").build())
                .build());
        addGroup(SettingGroup.builder("general")
                .add(BooleanSetting.builder("boolean").defaultValue(true).build())
                .add(TextSetting.builder("text").defaultValue("Spectrum").build())
                .add(KeybindSetting.builder("keybind").build())
                .build());
        addGroup(SettingGroup.builder("numbers")
                .add(IntSetting.builder("integer").defaultValue(12).bounds(0, 30).build())
                .add(LongSetting.builder("long").defaultValue(2_147_483_712L)
                        .bounds(2_147_483_600L, 2_147_483_800L).build())
                .add(FloatSetting.builder("float").defaultValue(0.125F).bounds(0F, 1F).precision(3).build())
                .add(DoubleSetting.builder("double").defaultValue(0.123456D).bounds(0D, 1D).precision(6).build())
                .add(RangeSetting.builder("range").defaultValue(new NumericRange(2.5, 7.5))
                        .bounds(0, 10).step(0.1).precision(1).build())
                .build());
        addGroup(SettingGroup.builder("choices")
                .add(EnumSetting.builder("enum", Mode.class).defaultValue(Mode.VANILLA).build())
                .add(EnumMultiSelectSetting.builder("enum-multi", Mode.class).defaultValue(Set.of(Mode.SMOOTH)).build())
                .add(RegistrySetting.builder("registry", BuiltInRegistries.BLOCK).defaultValue(Blocks.STONE).build())
                .add(RegistryMultiSelectSetting.builder("registry-multi", BuiltInRegistries.ITEM)
                        .defaultValue(Set.of(Items.APPLE)).build())
                .build());
    }

    private enum Mode {
        VANILLA,
        SMOOTH,
        INSTANT
    }
}
