/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.ui.component;

import best.spectrum.client.module.setting.TextSetting;
import best.spectrum.client.util.render.GuiCanvas;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;

final class TextField extends SettingControl {
    private static final float FIELD_WIDTH = 86;
    private final ValueEditor editor;

    TextField(TextSetting value) {
        super(value);
        editor = new ValueEditor(value::get, value::set);
    }

    private float fieldWidth() {
        return Math.min(FIELD_WIDTH, width);
    }

    private float fieldX() {
        return x + width - fieldWidth();
    }

    private float fieldY() {
        return y + (ROW_HEIGHT - CONTROL_HEIGHT) / 2;
    }

    @Override
    public void draw(GuiCanvas paint, Context context, float mouseX, float mouseY) {
        drawLabel(paint, width - fieldWidth() - 6);
        boolean hover = hit(mouseX, mouseY, fieldX(), fieldY(), fieldWidth(), CONTROL_HEIGHT);
        editor.draw(paint, fieldX(), fieldY(), fieldWidth(), CONTROL_HEIGHT, hover);
    }

    @Override
    public void focusEntered(Context context, boolean backward) {
        editor.layout(fieldX(), fieldY(), fieldWidth(), CONTROL_HEIGHT);
        editor.begin(context, this, true);
    }

    @Override
    public boolean mousePressed(Context context, float mouseX, float mouseY, int button, int modifiers) {
        editor.layout(fieldX(), fieldY(), fieldWidth(), CONTROL_HEIGHT);
        if (editor.mousePressed(context, this, mouseX, mouseY, button, modifiers)) return true;
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        editor.begin(context, this, false);
        return true;
    }

    @Override
    public boolean mouseDragged(Context context, float mouseX, float mouseY, int button, int modifiers) {
        return editor.mouseDragged(mouseX);
    }

    @Override
    public boolean mouseReleased(Context context, float mouseX, float mouseY, int button, int modifiers) {
        return editor.mouseReleased(context, this, button);
    }

    @Override
    public boolean keyPressed(Context context, KeyEvent event) {
        return editor.keyPressed(context, this, event, true);
    }

    @Override
    public boolean charTyped(Context context, String input) {
        return editor.charTyped(input);
    }

    @Override
    public boolean preedit(Context context, String text, int cursor, int selectionLength) {
        return editor.preedit(text, cursor, selectionLength);
    }

    @Override
    public ImeBounds imeBounds() {
        return editor.imeBounds();
    }

    @Override
    public void blur(Context context) {
        editor.blur(context);
    }

    @Override
    public void cancel(Context context) {
        editor.cancel();
    }
}
