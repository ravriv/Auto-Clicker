package me.ravriv.mods.gui;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.MathHelper;

public final class CpsSlider extends GuiButton {
    public static final int MIN_CPS = 1;
    public static final int MAX_CPS = 50;

    private static final int THUMB_HALF_WIDTH = 2;
    private static final int TRACK_INSET = GuiStyle.INSET + THUMB_HALF_WIDTH;

    private final IntSupplier value;
    private final IntConsumer onChange;
    private boolean dragging;
    private int lastDragX;
    private int displayedCps = -1;
    private String valueText;

    public CpsSlider(int id, int x, int y, int width, String label,
                     IntSupplier value, IntConsumer onChange) {
        super(id, x, y, width, 24, label);
        this.value = value;
        this.onChange = onChange;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;

        hovered = super.mousePressed(mc, mouseX, mouseY);
        updateDrag(mouseX);
        if (hovered || dragging) {
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, GuiStyle.HOVER);
        }

        int cps = MathHelper.clamp_int(value.getAsInt(), MIN_CPS, MAX_CPS);
        if (cps != displayedCps) {
            displayedCps = cps;
            valueText = Integer.toString(cps);
        }
        int right = xPosition + width - GuiStyle.INSET;
        GuiStyle.drawText(mc, displayString, xPosition + GuiStyle.INSET, yPosition + 1, GuiStyle.MUTED);
        GuiStyle.drawText(mc, valueText, right - GuiStyle.textWidth(mc, valueText), yPosition + 1, GuiStyle.TEXT);

        int start = xPosition + TRACK_INSET;
        int length = trackLength();
        int thumb = start + Math.round((cps - MIN_CPS) * length / (float) (MAX_CPS - MIN_CPS));
        int y = yPosition + 16;
        drawRect(start, y, thumb, y + 2, enabled ? GuiStyle.ACCENT : GuiStyle.TRACK);
        drawRect(thumb, y, start + length, y + 2, GuiStyle.TRACK);
        drawRect(thumb - THUMB_HALF_WIDTH, y - 2, thumb + THUMB_HALF_WIDTH, y + 4,
                enabled ? GuiStyle.TEXT : GuiStyle.MUTED);
    }

    private int trackLength() {
        return Math.max(1, width - 2 * TRACK_INSET);
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (!super.mousePressed(mc, mouseX, mouseY)) return false;
        dragging = true;
        setFromMouse(mouseX);
        return true;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        updateDrag(mouseX);
        dragging = false;
    }

    private void updateDrag(int mouseX) {
        if (dragging && mouseX != lastDragX) {
            setFromMouse(mouseX);
        }
    }

    private void setFromMouse(int mouseX) {
        lastDragX = mouseX;
        int length = trackLength();
        int offset = MathHelper.clamp_int(mouseX - xPosition - TRACK_INSET, 0, length);
        int cps = MIN_CPS + Math.round(offset * (MAX_CPS - MIN_CPS) / (float) length);
        if (cps != value.getAsInt()) onChange.accept(cps);
    }
}
