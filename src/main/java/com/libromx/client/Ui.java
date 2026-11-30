package com.libromx.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Colores y dibujo comun del estilo Libro MX (morado noche + dorado + papel picado). */
public final class Ui {
    public static final int GOLD = 0xFFFFC66B;
    public static final int GOLD_DK = 0xFFB8862E;
    public static final int TEXT = 0xFFF3E8C3;
    public static final int DIM = 0xFFC9B6A0;
    public static final int FAINT = 0xFF8C7A9C;
    public static final int PANEL = 0xF0201530;
    public static final int PANEL_LT = 0xF02E1F44;
    public static final int INK = 0xFF120B1C;
    public static final int GREEN = 0xFF55FF55;
    public static final int RED = 0xFFFF5555;
    public static final int TEAL = 0xFF26B5A8;

    public static final ResourceLocation PAPEL = new ResourceLocation("libromx", "textures/gui/papel_picado.png");

    private Ui() {
    }

    /** Marco dorado con fondo morado. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        g.fill(x, y, x + w, y + h, GOLD_DK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF3B2A12);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x22FFFFFF);
    }

    /** Caja interior mas oscura. */
    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, INK);
    }

    /** Casilla de inventario 18x18. */
    public static void slot(GuiGraphics g, int x, int y, boolean selected) {
        g.fill(x, y, x + 18, y + 18, selected ? 0xFFFFC66B : 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + 17, y + 17, selected ? 0xFF5A4720 : 0xFF373737);
    }

    /** Fila de papel picado (banderitas) de ancho w. */
    public static void papel(GuiGraphics g, int x, int y, int w, int sway) {
        g.enableScissor(x, y, x + w, y + 16);
        for (int tx = x - 64 + sway; tx < x + w; tx += 64) {
            g.blit(PAPEL, tx, y, 0.0F, 0.0F, 64, 16, 64, 16);
        }
        g.disableScissor();
    }

    public static void hline(GuiGraphics g, int x1, int x2, int y, int th, int c) {
        g.fill(Math.min(x1, x2), y, Math.max(x1, x2) + th, y + th, c);
    }

    public static void vline(GuiGraphics g, int x, int y1, int y2, int th, int c) {
        g.fill(x, Math.min(y1, y2), x + th, Math.max(y1, y2) + th, c);
    }

    /** Palomita dibujada con pixeles (no depende de la fuente). 9x7. */
    public static void check(GuiGraphics g, int x, int y, int c) {
        g.fill(x, y + 3, x + 2, y + 5, c);
        g.fill(x + 1, y + 4, x + 3, y + 6, c);
        g.fill(x + 2, y + 5, x + 4, y + 7, c);
        g.fill(x + 3, y + 4, x + 5, y + 6, c);
        g.fill(x + 4, y + 3, x + 6, y + 5, c);
        g.fill(x + 5, y + 2, x + 7, y + 4, c);
        g.fill(x + 6, y + 1, x + 8, y + 3, c);
        g.fill(x + 7, y, x + 9, y + 2, c);
    }

    /** Candado 8x9. */
    public static void lock(GuiGraphics g, int x, int y, int c) {
        g.fill(x + 2, y, x + 6, y + 1, c);
        g.fill(x + 1, y + 1, x + 2, y + 4, c);
        g.fill(x + 6, y + 1, x + 7, y + 4, c);
        g.fill(x, y + 4, x + 8, y + 9, c);
        g.fill(x + 3, y + 5, x + 5, y + 7, 0xFF000000);
    }

    /** Barra de progreso. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF2A2036);
        int fw = Math.round((w - 2) * Math.max(0.0F, Math.min(1.0F, frac)));
        if (fw > 0) g.fill(x + 1, y + 1, x + 1 + fw, y + h - 1, color);
    }

    public static int argb(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        int r = Math.round(ar + (br - ar) * t), gg = Math.round(ag + (bg - ag) * t), bl = Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | r << 16 | gg << 8 | bl;
    }

    /** Recorta con "..." para que quepa en w pixeles. */
    public static String fit(Font f, String s, int w) {
        if (f.width(s) <= w) return s;
        String t = s;
        while (!t.isEmpty() && f.width(t + "...") > w) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
