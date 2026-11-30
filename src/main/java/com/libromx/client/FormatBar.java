package com.libromx.client;

import com.libromx.util.TextFmt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Barra de "Colores y formato": paleta de 16 colores, N/K/S/R y emojis.
 * Inserta los codigos (&a, &l, :corazon:...) en el cuadro de texto que tenia el foco.
 * Se dibuja y se maneja a mano para NO quitarle el foco al cuadro de texto.
 */
public final class FormatBar {
    public static final String[] CODES = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "a", "b", "c", "d", "e", "f"};
    public static final int[] RGB = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    private static final String[][] FMT = {{"N", "&l", "Negrita"}, {"K", "&o", "Cursiva"}, {"S", "&n", "Subrayado"}, {"R", "&r", "Restablecer"}};

    private final List<EditBox> boxes = new ArrayList<>();
    private EditBox last;
    private String tip = null;

    public static final int SW = 12;     // lado de cada color
    public static final int GAP = 2;

    /** Ancho total de la barra (paleta + botones de formato). */
    public static int width() {
        return 8 * (SW + GAP) + 6 + 2 * 18;
    }

    public static int height() {
        return 2 * (SW + GAP) + 18;
    }

    public FormatBar add(EditBox... bs) {
        for (EditBox b : bs) {
            boxes.add(b);
            if (last == null) last = b;
        }
        return this;
    }

    public void clear() {
        boxes.clear();
        last = null;
    }

    /** Llamar una vez por frame ANTES de dibujar: recuerda cual cuadro tiene el foco. */
    public void track() {
        for (EditBox b : boxes) if (b.isFocused()) last = b;
    }

    private void insert(String s) {
        if (last == null) return;
        last.insertText(s);
        last.setFocused(true);
    }

    public void render(GuiGraphics g, int x, int y, int mx, int my) {
        Font f = Minecraft.getInstance().font;
        tip = null;
        for (int i = 0; i < 16; i++) {
            int cx = x + (i % 8) * (SW + GAP);
            int cy = y + (i / 8) * (SW + GAP);
            boolean h = Ui.in(mx, my, cx, cy, SW, SW);
            g.fill(cx - 1, cy - 1, cx + SW + 1, cy + SW + 1, h ? 0xFFFFFFFF : 0xFF000000);
            g.fill(cx, cy, cx + SW, cy + SW, Ui.argb(RGB[i]));
            if (h) tip = "&" + CODES[i];
        }
        int fx = x + 8 * (SW + GAP) + 6;
        for (int i = 0; i < 4; i++) {
            int bx = fx + (i % 2) * 18;
            int by = y + (i / 2) * (SW + GAP);
            boolean h = Ui.in(mx, my, bx, by, 16, SW);
            g.fill(bx, by, bx + 16, by + SW, 0xFF000000);
            g.fill(bx + 1, by + 1, bx + 15, by + SW - 1, h ? 0xFF4A3668 : 0xFF33244A);
            String label = FMT[i][0];
            Component c = Component.literal(label);
            if (i == 0) c = Component.literal(label).withStyle(net.minecraft.ChatFormatting.BOLD);
            if (i == 1) c = Component.literal(label).withStyle(net.minecraft.ChatFormatting.ITALIC);
            if (i == 2) c = Component.literal(label).withStyle(net.minecraft.ChatFormatting.UNDERLINE);
            g.drawCenteredString(f, c, bx + 8, by + 2, Ui.TEXT);
            if (h) tip = FMT[i][2] + " (" + FMT[i][1] + ")";
        }
        // emojis
        int ey = y + 2 * (SW + GAP) + 2;
        int i = 0;
        for (String name : TextFmt.EMOJI.keySet()) {
            int ex = x + i * 18;
            boolean h = Ui.in(mx, my, ex, ey, 16, 14);
            g.fill(ex, ey, ex + 16, ey + 14, 0xFF000000);
            g.fill(ex + 1, ey + 1, ex + 15, ey + 13, h ? 0xFF4A3668 : 0xFF33244A);
            g.drawCenteredString(f, TextFmt.parse(":" + name + ":"), ex + 8, ey + 3, 0xFFFFFFFF);
            if (h) tip = ":" + name + ":";
            i++;
        }
        if (tip != null) {
            int tw = f.width(tip) + 6;
            int tx = Math.min(mx + 8, Minecraft.getInstance().getWindow().getGuiScaledWidth() - tw - 2);
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.fill(tx, my - 14, tx + tw, my - 2, 0xF0100010);
            g.drawString(f, tip, tx + 3, my - 12, 0xFFFFFFFF, false);
            g.pose().popPose();
        }
    }

    /** true si el clic fue sobre la barra (y por tanto ya se uso). */
    public boolean click(int x, int y, double mx, double my) {
        for (int i = 0; i < 16; i++) {
            int cx = x + (i % 8) * (SW + GAP);
            int cy = y + (i / 8) * (SW + GAP);
            if (Ui.in(mx, my, cx, cy, SW, SW)) {
                insert("&" + CODES[i]);
                return true;
            }
        }
        int fx = x + 8 * (SW + GAP) + 6;
        for (int i = 0; i < 4; i++) {
            int bx = fx + (i % 2) * 18;
            int by = y + (i / 2) * (SW + GAP);
            if (Ui.in(mx, my, bx, by, 16, SW)) {
                insert(FMT[i][1]);
                return true;
            }
        }
        int ey = y + 2 * (SW + GAP) + 2;
        int i = 0;
        for (String name : TextFmt.EMOJI.keySet()) {
            if (Ui.in(mx, my, x + i * 18, ey, 16, 14)) {
                insert(":" + name + ":");
                return true;
            }
            i++;
        }
        return false;
    }
}
