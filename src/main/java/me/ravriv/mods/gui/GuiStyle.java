package me.ravriv.mods.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class GuiStyle {
    public static final int INSET = 6;
    public static final int LINE_HEIGHT = 11;
    public static final int CLOSE_ICON_SIZE = 8;

    public static final int BACKDROP = 0x90000000;
    public static final int PANEL = 0xFF1A1819;
    public static final int SURFACE = 0xFF2A2627;
    public static final int HOVER = 0xFF342F30;
    public static final int TRACK = 0xFF80797A;
    public static final int ACCENT = 0xFFFF3344;
    public static final int TEXT = 0xFFF7F4F4;
    public static final int MUTED = 0xFFB9B1B2;

    private static final ResourceLocation LETTERING = new ResourceLocation("acmod", "textures/gui/lettering.png");
    private static final int SHEET_SIZE = 512;
    private static final int DENSITY = 4;
    private static final int CELL = LINE_HEIGHT * DENSITY;
    private static final int COLUMNS = 11;

    private static final byte[] ADVANCE = {
            11, 8, 15, 26, 28, 38, 27, 9, 14, 15, 19, 27, 7, 15, 8, 18,
            24, 15, 24, 25, 24, 23, 24, 20, 23, 23, 8, 8, 27, 27, 27, 20,
            37, 24, 27, 28, 29, 26, 24, 30, 29, 12, 22, 26, 23, 35, 30, 30,
            25, 31, 28, 24, 24, 29, 25, 36, 23, 23, 25, 15, 17, 14, 21, 25,
            8, 23, 23, 21, 23, 24, 12, 23, 22, 9, 10, 20, 9, 33, 23, 23,
            23, 23, 14, 20, 12, 22, 19, 27, 19, 18, 19, 17, 8, 17, 28
    };

    private GuiStyle() {}

    public static float textWidth(Minecraft mc, String text) {
        int width = atlasWidth(text);
        return width < 0 ? mc.fontRendererObj.getStringWidth(text) : (float) width / DENSITY;
    }

    private static int atlasWidth(String text) {
        if (text == null) return 0;
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            int glyph = text.charAt(i) - ' ';
            if (glyph < 0 || glyph >= ADVANCE.length) return -1;
            width += ADVANCE[glyph];
        }
        return width;
    }

    public static void drawText(Minecraft mc, String text, float x, float y, int color) {
        int width = atlasWidth(text);
        if (width == 0) return;
        if (width < 0) {
            mc.fontRendererObj.drawString(text, x, y, color, false);
            return;
        }

        WorldRenderer vertices = begin(mc, color);
        float pen = x - 0.5F;
        for (int i = 0; i < text.length(); i++) {
            int glyph = text.charAt(i) - ' ';
            if (glyph != 0) {
                quad(vertices, pen, y, glyph % COLUMNS * CELL, glyph / COLUMNS * CELL, CELL, CELL);
            }
            pen += (float) ADVANCE[glyph] / DENSITY;
        }
        finish();
    }

    public static void drawTitle(Minecraft mc, int x, int y) {
        WorldRenderer vertices = begin(mc, ACCENT);
        quad(vertices, x, y, 0, 400, 472, 72);
        finish();
    }

    public static void drawCloseIcon(Minecraft mc, int x, int y, int color) {
        WorldRenderer vertices = begin(mc, color);
        quad(vertices, x, y, 476, 400, CLOSE_ICON_SIZE * DENSITY, CLOSE_ICON_SIZE * DENSITY);
        finish();
    }

    private static WorldRenderer begin(Minecraft mc, int color) {
        mc.getTextureManager().bindTexture(LETTERING);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableAlpha();
        GlStateManager.color((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (color >>> 24) / 255F);
        WorldRenderer vertices = Tessellator.getInstance().getWorldRenderer();
        vertices.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        return vertices;
    }

    private static void quad(WorldRenderer vertices, float x, float y, int u, int v, int w, int h) {
        float right = x + (float) w / DENSITY;
        float bottom = y + (float) h / DENSITY;
        float u0 = (float) u / SHEET_SIZE;
        float v0 = (float) v / SHEET_SIZE;
        float u1 = (float) (u + w) / SHEET_SIZE;
        float v1 = (float) (v + h) / SHEET_SIZE;
        vertices.pos(x, bottom, 0).tex(u0, v1).endVertex();
        vertices.pos(right, bottom, 0).tex(u1, v1).endVertex();
        vertices.pos(right, y, 0).tex(u1, v0).endVertex();
        vertices.pos(x, y, 0).tex(u0, v0).endVertex();
    }

    private static void finish() {
        Tessellator.getInstance().draw();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }
}