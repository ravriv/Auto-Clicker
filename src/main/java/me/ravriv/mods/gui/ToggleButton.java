package me.ravriv.mods.gui;

import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

public final class ToggleButton extends GuiButton {
    private static final int SWITCH_WIDTH = 20;
    private static final int SWITCH_HEIGHT = 10;
    private static final int THUMB_SIZE = 6;

    private final String description;
    private final BooleanSupplier value;
    private final Runnable onToggle;

    public ToggleButton(int id, int x, int y, int width, int height, String label, String description, BooleanSupplier value, Runnable onToggle) {
        super(id, x, y, width, height, label);
        this.description = description;
        this.value = value;
        this.onToggle = onToggle;
    }

    public void toggle() {
        onToggle.run();
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;

        hovered = super.mousePressed(mc, mouseX, mouseY);
        if (hovered || description != null) {
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, hovered ? GuiStyle.HOVER : GuiStyle.SURFACE);
        }

        int textHeight = description == null ? GuiStyle.LINE_HEIGHT : 2 * GuiStyle.LINE_HEIGHT + 1;
        int labelY = yPosition + (height - textHeight) / 2;
        int labelX = xPosition + GuiStyle.INSET;
        GuiStyle.drawText(mc, displayString, labelX, labelY, enabled ? GuiStyle.TEXT : GuiStyle.MUTED);
        if (description != null) {
            GuiStyle.drawText(mc, description, labelX, labelY + GuiStyle.LINE_HEIGHT + 1, GuiStyle.MUTED);
        }

        boolean on = value.getAsBoolean();
        int right = xPosition + width - GuiStyle.INSET;
        int left = right - SWITCH_WIDTH;
        int top = yPosition + (height - SWITCH_HEIGHT) / 2;
        drawRect(left, top, right, top + SWITCH_HEIGHT, on && enabled ? GuiStyle.ACCENT : GuiStyle.TRACK);
        int thumbX = on ? right - 2 - THUMB_SIZE : left + 2;
        drawRect(thumbX, top + 2, thumbX + THUMB_SIZE, top + 2 + THUMB_SIZE, enabled ? GuiStyle.TEXT : GuiStyle.MUTED);
    }
}
