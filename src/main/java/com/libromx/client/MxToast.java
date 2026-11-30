package com.libromx.client;

import com.libromx.util.TextFmt;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Aviso emergente propio: barra de color de acento, icono, titulo y una linea de texto. */
public class MxToast implements Toast {
    private final Component title;
    private final Component body;
    private final ItemStack icon;
    private final int accent;
    private final long durationMs;

    public MxToast(String title, String body, String icon, int accent, long durationMs) {
        this.title = TextFmt.parse(title);
        this.body = TextFmt.parse(body);
        this.icon = Icons.stack(icon, 1);
        this.accent = Ui.argb(accent);
        this.durationMs = durationMs;
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent tc, long time) {
        Font f = tc.getMinecraft().font;
        g.fill(0, 0, 160, 32, 0xFF000000);
        g.fill(1, 1, 159, 31, Ui.PANEL | 0xFF000000);
        g.fill(1, 1, 4, 31, accent);
        g.fill(1, 1, 159, 2, Ui.mix(accent, 0xFFFFFFFF, 0.25F) & 0x88FFFFFF);
        int tx = 10;
        if (icon != null) {
            g.fill(8, 7, 26, 25, 0xFF000000);
            g.fill(9, 8, 25, 24, 0xFF2A2036);
            g.renderItem(icon, 9, 8);
            tx = 32;
        }
        int w = 160 - tx - 6;
        List<FormattedCharSequence> t = f.split(title, w);
        if (!t.isEmpty()) g.drawString(f, t.get(0), tx, 6, Ui.argb(accent), true);
        List<FormattedCharSequence> b = f.split(body, w);
        if (!b.isEmpty()) g.drawString(f, b.get(0), tx, 18, 0xFFE9E0D0, false);
        return time >= durationMs ? Visibility.HIDE : Visibility.SHOW;
    }
}
