package me.ravriv.mods;

import java.io.IOException;

import me.ravriv.mods.gui.CpsSlider;
import me.ravriv.mods.gui.GuiStyle;
import me.ravriv.mods.gui.ToggleButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.MathHelper;

public class acGui extends GuiScreen {
    private static final int MIN_PANEL_WIDTH = 256;
    private static final int MAX_PANEL_WIDTH = 312;
    private static final int PANEL_HEIGHT = 202;
    private static final int SCREEN_MARGIN = 10;
    private static final int PADDING = 12;
    private static final int COLUMN_GAP = 12;
    private static final int CHANNEL_TOP = 80;
    private static final int CLOSE_BUTTON_ID = 99;

    private int panelWidth;
    private int panelLeft;
    private int panelTop;
    private float panelScale;

    @Override
    public void initGui() {
        buttonList.clear();
        int roomWidth = Math.max(1, width - 2 * SCREEN_MARGIN);
        int roomHeight = Math.max(1, height - 2 * SCREEN_MARGIN);
        int preferredWidth = Math.min(roomWidth, roomHeight * 5 / 4);
        panelWidth = MathHelper.clamp_int(preferredWidth, MIN_PANEL_WIDTH, MAX_PANEL_WIDTH);
        panelScale = Math.min(1.0F, Math.min((float) roomWidth / panelWidth, (float) roomHeight / PANEL_HEIGHT));
        panelLeft = (int) ((width - panelWidth * panelScale) / 2);
        panelTop = (int) ((height - PANEL_HEIGHT * panelScale) / 2);

        int contentWidth = panelWidth - 2 * PADDING;
        buttonList.add(new ToggleButton(0, PADDING, 38, contentWidth, 30, "Automation",
                "Hold a mouse button to repeat clicks", () -> acMain.toggled, acGui::toggleAutomation));

        int columnWidth = (contentWidth - COLUMN_GAP) / 2;
        for (Channel channel : Channel.values()) {
            channel.normalizeRange();
            int x = channel == Channel.LEFT ? PADDING : panelWidth - PADDING - columnWidth;
            addChannel(channel, x, columnWidth);
        }
        buttonList.add(new CloseButton(panelWidth - PADDING - GuiStyle.INSET - CloseButton.SIZE, PADDING - 1));
    }

    private void addChannel(Channel channel, int x, int columnWidth) {
        int firstId = 1 + channel.ordinal() * 4;
        buttonList.add(new ToggleButton(firstId, x, CHANNEL_TOP, columnWidth, 22, channel.title, null, channel::isEnabled, channel::toggle));
        buttonList.add(new CpsSlider(firstId + 1, x, CHANNEL_TOP + 28, columnWidth, "Minimum CPS", channel::getMinimum, value -> channel.setBound(true, value)));
        buttonList.add(new CpsSlider(firstId + 2, x, CHANNEL_TOP + 58, columnWidth, "Maximum CPS", channel::getMaximum, value -> channel.setBound(false, value)));
        buttonList.add(new ToggleButton(firstId + 3, x, CHANNEL_TOP + 88, columnWidth, 22, channel.filter, null, channel::isFiltered, channel::toggleFilter));
    }

    private static void toggleAutomation() {
        acMain.toggled = !acMain.toggled;
        if (acMain.toggled) {
            acMain.reg.enable();
        } else {
            acMain.reg.disable();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button instanceof ToggleButton) {
            ((ToggleButton) button).toggle();
        } else if (button.id == CLOSE_BUTTON_ID) {
            mc.displayGuiScreen(null);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, GuiStyle.BACKDROP);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate((float) panelLeft, (float) panelTop, 0.0F);
            GlStateManager.scale(panelScale, panelScale, 1.0F);
            drawRect(0, 0, panelWidth, PANEL_HEIGHT, GuiStyle.PANEL);
            GuiStyle.drawTitle(mc, PADDING + GuiStyle.INSET, PADDING - 1);

            int middle = panelWidth / 2;
            drawRect(middle, CHANNEL_TOP + 4, middle + 1, PANEL_HEIGHT - PADDING - 4, GuiStyle.SURFACE);
            super.drawScreen(localX(mouseX), localY(mouseY), partialTicks);
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private int localX(int mouseX) {
        return (int) Math.floor((mouseX - panelLeft) / panelScale);
    }

    private int localY(int mouseY) {
        return (int) Math.floor((mouseY - panelTop) / panelScale);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(localX(mouseX), localY(mouseY), mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(localX(mouseX), localY(mouseY), state);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        acMain.saveConfig();
    }

    private enum Channel {
        LEFT("Left click", "Weapons only"),
        RIGHT("Right click", "Blocks only");

        private final String title;
        private final String filter;

        Channel(String title, String filter) {
            this.title = title;
            this.filter = filter;
        }

        boolean isEnabled() {
            return this == LEFT ? acMain.leftToggled : acMain.rightToggled;
        }

        void toggle() {
            if (this == LEFT) {
                acMain.leftToggled = !acMain.leftToggled;
            } else {
                acMain.rightToggled = !acMain.rightToggled;
            }
        }

        boolean isFiltered() {
            return this == LEFT ? acMain.checkWeapons : acMain.checkBlocks;
        }

        void toggleFilter() {
            if (this == LEFT) {
                acMain.checkWeapons = !acMain.checkWeapons;
            } else {
                acMain.checkBlocks = !acMain.checkBlocks;
            }
        }

        int getMinimum() {
            return this == LEFT ? acMain.lmin : acMain.rmin;
        }

        int getMaximum() {
            return this == LEFT ? acMain.lmax : acMain.rmax;
        }

        void normalizeRange() {
            int minimum = MathHelper.clamp_int(getMinimum(), CpsSlider.MIN_CPS, CpsSlider.MAX_CPS - 1);
            int maximum = MathHelper.clamp_int(getMaximum(), minimum + 1, CpsSlider.MAX_CPS);
            writeRange(minimum, maximum);
        }

        void setBound(boolean minimum, int value) {
            if (minimum) {
                writeRange(MathHelper.clamp_int(value, CpsSlider.MIN_CPS, getMaximum() - 1), getMaximum());
            } else {
                writeRange(getMinimum(), MathHelper.clamp_int(value, getMinimum() + 1, CpsSlider.MAX_CPS));
            }
        }

        private void writeRange(int minimum, int maximum) {
            if (this == LEFT) {
                acMain.lmin = minimum;
                acMain.lmax = maximum;
            } else {
                acMain.rmin = minimum;
                acMain.rmax = maximum;
            }
        }
    }

    private static final class CloseButton extends GuiButton {
        private static final int SIZE = 18;

        CloseButton(int x, int y) {
            super(CLOSE_BUTTON_ID, x, y, SIZE, SIZE, "Close");
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            hovered = super.mousePressed(mc, mouseX, mouseY);
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height,
                    hovered ? GuiStyle.HOVER : GuiStyle.SURFACE);
            int inset = (SIZE - GuiStyle.CLOSE_ICON_SIZE) / 2;
            GuiStyle.drawCloseIcon(mc, xPosition + inset, yPosition + inset,
                    hovered ? GuiStyle.ACCENT : GuiStyle.TEXT);
        }
    }
}