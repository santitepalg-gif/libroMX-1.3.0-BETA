package com.libromx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Boton plano con el estilo Libro MX. */
public class MxButton extends Button {
    private int accent = Ui.GOLD;
    private boolean selected = false;

    public MxButton(int x, int y, int w, int h, Component msg, OnPress press) {
        super(x, y, w, h, msg, press, DEFAULT_NARRATION);
    }

    public MxButton accent(int argb) {
        this.accent = argb;
        return this;
    }

    public MxButton selected(boolean sel) {
        this.selected = sel;
        return this;
    }

    @Override
    public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        boolean hover = this.active && this.isHoveredOrFocused();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int border = !this.active ? 0xFF4A4054 : (selected || hover ? accent : Ui.GOLD_DK);
        int fill = !this.active ? 0xFF241B2E : selected ? Ui.mix(0xFF2A1D3C, accent, 0.35F) : hover ? 0xFF4A3668 : 0xFF33244A;
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, border);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
        if (this.active) g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x22FFFFFF);
        Font f = Minecraft.getInstance().font;
        int color = !this.active ? 0xFF7B6E88 : (selected || hover ? 0xFFFFFFFF : Ui.TEXT);
        g.drawCenteredString(f, getMessage(), x + w / 2, y + (h - 8) / 2, color);
    }
}
