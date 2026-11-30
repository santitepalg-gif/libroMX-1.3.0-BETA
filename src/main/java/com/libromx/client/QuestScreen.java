package com.libromx.client;

import com.libromx.data.BookData;
import com.libromx.data.Chapter;
import com.libromx.data.Progress;
import com.libromx.data.Quest;
import com.libromx.data.QuestState;
import com.libromx.util.QuestLayout;
import com.libromx.util.TextFmt;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Panel de misiones: capitulos a la izquierda, arbol de misiones a la derecha (arrastra para mover). */
public class QuestScreen extends Screen implements Refreshable {
    private static final int SPX = 44;
    private static final int SPY = 48;
    private static final int NODE = 26;
    private static final int ROW = 22;

    private static String lastChapter = "";
    private static final Map<String, float[]> PAN = new HashMap<>();

    private int px, py, pw, ph;
    private int sx, sy, sw, sh;
    private int mx0, my0, mw, mh;
    private int chapScroll = 0;
    private Chapter cur;
    private Map<String, float[]> pos = new HashMap<>();
    private float treeMid = 0;
    private boolean dragging, moved;
    private double downX, downY;
    private final Map<String, int[]> stats = new HashMap<>(); // capitulo -> {reclamadas, total, listas}

    public QuestScreen() {
        super(Component.literal("Misiones"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onData() {
        rebuildWidgets();
    }

    @Override
    protected void init() {
        boolean admin = ClientData.admin;
        pw = Mth.clamp(width - 20, 280, 460);
        ph = Mth.clamp(height - 52, 170, 290);
        px = (width - pw) / 2;
        py = (height - ph - 24) / 2;
        sx = px + 6;
        sy = py + 34;
        sw = Mth.clamp(pw / 3, 84, 108);
        sh = ph - 40 - (admin ? 22 : 0);
        mx0 = sx + sw + 6;
        my0 = sy;
        mw = px + pw - 6 - mx0;
        mh = ph - 40;

        addRenderableWidget(new MxButton(px, py + ph + 4, 52, 18, Component.literal("Menú"), b -> minecraft.setScreen(new MenuScreen())));

        BookData d = ClientData.data;
        Progress p = ClientData.progress;
        stats.clear();
        for (Chapter c : d.chapters) stats.put(c.id, new int[3]);
        for (Quest q : d.quests) {
            int[] s = stats.get(q.chapter);
            if (s == null) continue;
            QuestState st = QuestState.of(q, p, d);
            s[1]++;
            if (st == QuestState.CLAIMED) s[0]++;
            if (st == QuestState.READY) s[2]++;
        }
        cur = d.chapter(lastChapter);
        if (cur == null && !d.chapters.isEmpty()) cur = d.chapters.get(0);
        lastChapter = cur == null ? "" : cur.id;
        chapScroll = Mth.clamp(chapScroll, 0, Math.max(0, d.chapters.size() - Math.max(1, sh / ROW)));
        layoutTree();

        if (admin) {
            addRenderableWidget(new MxButton(sx, sy + sh + 4, sw, 18, Component.literal("+ Capítulo"),
                b -> minecraft.setScreen(new ChapterScreen(this, null))).accent(Ui.GREEN));
            if (cur != null) {
                addRenderableWidget(new MxButton(mx0 + mw - 72, my0 + 1, 70, 14, Component.literal("+ Misión"),
                    b -> minecraft.setScreen(new QuestEditorScreen(this, null, cur.id))).accent(Ui.GREEN));
                addRenderableWidget(new MxButton(mx0 + mw - 72 - 62, my0 + 1, 60, 14, Component.literal("Capítulo"),
                    b -> minecraft.setScreen(new ChapterScreen(this, cur))));
            }
        }
    }

    private void layoutTree() {
        pos = new HashMap<>();
        if (cur == null) return;
        BookData d = ClientData.data;
        Progress p = ClientData.progress;
        List<Quest> vis = new ArrayList<>();
        for (Quest q : d.inChapter(cur.id)) {
            if (q.hidden && !QuestState.unlocked(q, p, d) && !ClientData.admin) continue;
            vis.add(q);
        }
        pos = QuestLayout.compute(vis);
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float[] f : pos.values()) {
            min = Math.min(min, f[0]);
            max = Math.max(max, f[0]);
        }
        treeMid = pos.isEmpty() ? 0 : (min + max) / 2.0F;
    }

    private float[] pan() {
        return cur == null ? new float[2] : PAN.computeIfAbsent(cur.id, k -> new float[2]);
    }

    private int originX() {
        return mx0 + mw / 2 - Math.round(treeMid * SPX) + Math.round(pan()[0]);
    }

    private int originY() {
        return my0 + 16 + 30 + Math.round(pan()[1]);
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long now = Util.getMillis();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.fillGradient(0, 0, width, height, 0x60000000, 0xA0000000);
        Ui.panel(g, px, py, pw, ph);
        Ui.papel(g, px + 2, py + 2, pw - 4, (int) Math.round(Math.sin(now / 1400.0) * 2.0));

        BookData d = ClientData.data;
        Progress prog = ClientData.progress;
        int claimed = 0, total = d.quests.size();
        for (Quest q : d.quests) if (prog.claimed.contains(q.id)) claimed++;
        g.drawString(font, "MISIONES", px + 10, py + 21, Ui.GOLD, true);
        String sum = claimed + "/" + total + " reclamadas";
        int sumW = font.width(sum);
        g.drawString(font, sum, px + pw - 10 - sumW, py + 21, Ui.DIM, false);
        Ui.bar(g, px + 62, py + 23, Math.max(20, pw - 62 - sumW - 24), 5, total == 0 ? 0 : claimed / (float) total, 0xFF3FBF6B);

        drawSidebar(g, mx, my, now);
        String hover = drawMap(g, mx, my, now);

        super.render(g, mx, my, pt);

        if (hover != null) {
            Quest q = d.quest(hover);
            if (q != null) drawQuestTooltip(g, q, mx, my);
        }
    }

    private void drawSidebar(GuiGraphics g, int mx, int my, long now) {
        BookData d = ClientData.data;
        Ui.inset(g, sx, sy, sw, sh);
        int rows = Math.max(1, sh / ROW);
        g.enableScissor(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1);
        for (int i = 0; i < rows && i + chapScroll < d.chapters.size(); i++) {
            Chapter c = d.chapters.get(i + chapScroll);
            int y = sy + 1 + i * ROW;
            boolean sel = cur != null && c.id.equals(cur.id);
            boolean h = Ui.in(mx, my, sx + 1, y, sw - 2, ROW);
            int col = Ui.argb(c.rgb());
            if (sel) {
                g.fill(sx + 1, y, sx + sw - 1, y + ROW - 1, (col & 0x00FFFFFF) | 0x50000000);
                g.fill(sx + 1, y, sx + 3, y + ROW - 1, col);
            } else if (h) {
                g.fill(sx + 1, y, sx + sw - 1, y + ROW - 1, 0x30FFFFFF);
            }
            var icon = Icons.stack(c.icon, 1);
            if (icon != null) g.renderItem(icon, sx + 5, y + 2);
            List<FormattedCharSequence> nm = font.split(TextFmt.parse(c.name), sw - 30);
            if (!nm.isEmpty()) g.drawString(font, nm.get(0), sx + 24, y + 3, 0xFFFFFFFF, false);
            int[] s = stats.get(c.id);
            if (s != null) {
                boolean all = s[1] > 0 && s[0] >= s[1];
                g.drawString(font, s[0] + "/" + s[1], sx + 24, y + 12, all ? 0xFF55FF55 : Ui.FAINT, false);
                if (all) Ui.check(g, sx + sw - 14, y + 4, 0xFF55FF55);
                else if (s[2] > 0) {
                    int k = (int) (Math.sin(now / 200.0) * 20 + 235);
                    g.fill(sx + sw - 12, y + 5, sx + sw - 6, y + 11, 0xFF000000 | k << 16 | k << 8);
                }
            }
        }
        g.disableScissor();
        if (d.chapters.isEmpty()) {
            g.drawCenteredString(font, "Sin capítulos", sx + sw / 2, sy + 10, Ui.FAINT);
        }
        if (d.chapters.size() > rows) {
            int th = Math.max(8, sh * rows / d.chapters.size());
            int ty = sy + (sh - th) * chapScroll / Math.max(1, d.chapters.size() - rows);
            g.fill(sx + sw - 3, ty, sx + sw - 1, ty + th, 0xAAFFC66B);
        }
    }

    /** Dibuja el mapa y devuelve el id de la mision bajo el mouse (o null). */
    private String drawMap(GuiGraphics g, int mx, int my, long now) {
        Ui.inset(g, mx0, my0, mw, mh);
        if (cur == null) {
            g.drawCenteredString(font, "Aún no hay capítulos.", mx0 + mw / 2, my0 + mh / 2 - 8, Ui.DIM);
            if (ClientData.admin) g.drawCenteredString(font, "Crea uno con \"+ Capítulo\".", mx0 + mw / 2, my0 + mh / 2 + 4, Ui.FAINT);
            return null;
        }
        BookData d = ClientData.data;
        Progress prog = ClientData.progress;
        int chCol = Ui.argb(cur.rgb());

        // titulo del capitulo
        int maxTitle = mw - (ClientData.admin ? 160 : 20);
        List<FormattedCharSequence> nm = font.split(TextFmt.parse(cur.name), Math.max(40, maxTitle));
        if (!nm.isEmpty()) {
            int w = font.width(nm.get(0));
            int tx = ClientData.admin ? mx0 + 8 : mx0 + (mw - w) / 2;
            g.drawString(font, nm.get(0), tx, my0 + 4, 0xFFFFFFFF, true);
            if (!ClientData.admin) {
                g.fill(tx - 18, my0 + 7, tx - 6, my0 + 9, chCol);
                g.fill(tx + w + 6, my0 + 7, tx + w + 18, my0 + 9, chCol);
            }
        }
        g.fill(mx0 + 1, my0 + 15, mx0 + mw - 1, my0 + 16, (chCol & 0x00FFFFFF) | 0x66000000);

        g.enableScissor(mx0 + 1, my0 + 16, mx0 + mw - 1, my0 + mh - 1);
        // puntitos de fondo que se mueven con el arrastre
        float[] pan = pan();
        int offX = Math.floorMod(Math.round(pan[0]), 16);
        int offY = Math.floorMod(Math.round(pan[1]), 16);
        for (int gx = mx0 + offX; gx < mx0 + mw; gx += 16) {
            for (int gy = my0 + 16 + offY; gy < my0 + mh; gy += 16) g.fill(gx, gy, gx + 1, gy + 1, 0x22FFFFFF);
        }

        int ox = originX(), oy = originY();
        List<Quest> qs = d.inChapter(cur.id);

        // lineas
        for (Quest q : qs) {
            float[] c = pos.get(q.id);
            float[] p = pos.get(q.parent);
            if (c == null || p == null) continue;
            int ccx = ox + Math.round(c[0] * SPX), ccy = oy + Math.round(c[1] * SPY);
            int pcx = ox + Math.round(p[0] * SPX), pcy = oy + Math.round(p[1] * SPY);
            boolean on = prog.claimed.contains(q.parent);
            int col = on ? 0xFF3FBF6B : 0xFF4A4054;
            int midY = pcy + (ccy - pcy) / 2;
            Ui.vline(g, pcx - 1, pcy + NODE / 2, midY, 2, col);
            Ui.hline(g, pcx - 1, ccx - 1, midY - 1, 2, col);
            Ui.vline(g, ccx - 1, midY, ccy - NODE / 2, 2, col);
        }

        // nodos
        String hover = null;
        for (Quest q : qs) {
            float[] c = pos.get(q.id);
            if (c == null) continue;
            int cx = ox + Math.round(c[0] * SPX), cy = oy + Math.round(c[1] * SPY);
            if (cx + NODE < mx0 || cx - NODE > mx0 + mw || cy + NODE < my0 || cy - NODE > my0 + mh) continue;
            QuestState st = QuestState.of(q, prog, d);
            int x = cx - NODE / 2, y = cy - NODE / 2;
            boolean h = Ui.in(mx, my, mx0, my0 + 16, mw, mh - 16) && Ui.in(mx, my, x, y, NODE, NODE);
            if (h) hover = q.id;
            drawNode(g, q, st, x, y, h, chCol, now, prog);
        }
        g.disableScissor();

        if (qs.isEmpty()) {
            g.drawCenteredString(font, "Este capítulo está vacío.", mx0 + mw / 2, my0 + mh / 2 - 4, Ui.DIM);
            if (ClientData.admin) g.drawCenteredString(font, "Usa \"+ Misión\" para agregar la primera.", mx0 + mw / 2, my0 + mh / 2 + 8, Ui.FAINT);
        } else {
            g.drawString(font, "Arrastra para mover", mx0 + 6, my0 + mh - 11, 0x66FFFFFF, false);
        }
        return hover;
    }

    private void drawNode(GuiGraphics g, Quest q, QuestState st, int x, int y, boolean hover, int chCol, long now, Progress prog) {
        int border = switch (st) {
            case LOCKED -> 0xFF4A4054;
            case ACTIVE -> chCol;
            case READY -> Ui.mix(0xFFFFD34E, 0xFF55FF55, (float) (Math.sin(now / 180.0) * 0.5 + 0.5));
            case CLAIMED -> 0xFF3FBF6B;
        };
        g.fill(x - 1, y - 1, x + NODE + 1, y + NODE + 1, 0xFF000000);
        g.fill(x, y, x + NODE, y + NODE, border);
        g.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, st == QuestState.CLAIMED ? 0xFF16301F : 0xFF1A1224);
        g.renderItem(Icons.quest(q), x + 5, y + 5);
        if (st == QuestState.LOCKED) {
            g.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, 0xB0140E1E);
            Ui.lock(g, x + 9, y + 8, 0xFFB8A9C9);
        }
        if (st == QuestState.ACTIVE) {
            int[] t = QuestState.totals(q, prog);
            Ui.bar(g, x + 2, y + NODE + 2, NODE - 4, 4, t[1] == 0 ? 0 : t[0] / (float) t[1], chCol);
        }
        if (st == QuestState.READY) {
            g.fill(x + NODE - 8, y - 6, x + NODE + 4, y + 6, 0xFF000000);
            g.fill(x + NODE - 7, y - 5, x + NODE + 3, y + 5, 0xFFFFD34E);
            g.drawString(font, "!", x + NODE - 3, y - 4, 0xFF000000, false);
        }
        if (st == QuestState.CLAIMED) {
            g.fill(x + NODE - 8, y - 6, x + NODE + 4, y + 6, 0xFF000000);
            g.fill(x + NODE - 7, y - 5, x + NODE + 3, y + 5, 0xFF2E9E4F);
            Ui.check(g, x + NODE - 7, y - 4, 0xFFFFFFFF);
        }
        if (hover) {
            g.fill(x - 2, y - 2, x + NODE + 2, y - 1, 0xFFFFFFFF);
            g.fill(x - 2, y + NODE + 1, x + NODE + 2, y + NODE + 2, 0xFFFFFFFF);
            g.fill(x - 2, y - 1, x - 1, y + NODE + 1, 0xFFFFFFFF);
            g.fill(x + NODE + 1, y - 1, x + NODE + 2, y + NODE + 1, 0xFFFFFFFF);
        }
    }

    private void drawQuestTooltip(GuiGraphics g, Quest q, int mx, int my) {
        BookData d = ClientData.data;
        Progress prog = ClientData.progress;
        QuestState st = QuestState.of(q, prog, d);
        List<Component> tip = new ArrayList<>();
        tip.add(TextFmt.parse(q.title));
        switch (st) {
            case LOCKED -> {
                Quest par = d.quest(q.parent);
                tip.add(Component.literal("Bloqueada").withStyle(net.minecraft.ChatFormatting.RED));
                if (par != null) tip.add(Component.literal("Requiere: ").withStyle(net.minecraft.ChatFormatting.GRAY).append(TextFmt.parse(par.title)));
            }
            case ACTIVE -> {
                int[] t = QuestState.totals(q, prog);
                tip.add(Component.literal("En progreso: " + t[0] + "/" + t[1]).withStyle(net.minecraft.ChatFormatting.YELLOW));
            }
            case READY -> tip.add(Component.literal("¡Lista para reclamar!").withStyle(net.minecraft.ChatFormatting.GREEN));
            case CLAIMED -> tip.add(Component.literal("Completada").withStyle(net.minecraft.ChatFormatting.DARK_GREEN));
        }
        tip.add(Component.literal("Clic para ver los detalles").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        g.renderComponentTooltip(font, tip, mx, my);
    }

    // ------------------------------------------------------------------ interaccion

    private Quest nodeAt(double mx, double my) {
        if (cur == null || !Ui.in(mx, my, mx0, my0 + 16, mw, mh - 16)) return null;
        int ox = originX(), oy = originY();
        BookData d = ClientData.data;
        for (Quest q : d.inChapter(cur.id)) {
            float[] c = pos.get(q.id);
            if (c == null) continue;
            int x = ox + Math.round(c[0] * SPX) - NODE / 2;
            int y = oy + Math.round(c[1] * SPY) - NODE / 2;
            if (Ui.in(mx, my, x, y, NODE, NODE)) return q;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (super.mouseClicked(mx, my, btn)) return true;
        if (btn != 0) return false;
        // capitulos
        if (Ui.in(mx, my, sx, sy, sw, sh)) {
            int i = ((int) my - sy - 1) / ROW + chapScroll;
            List<Chapter> cs = ClientData.data.chapters;
            if (i >= 0 && i < cs.size() && !cs.get(i).id.equals(lastChapter)) {
                lastChapter = cs.get(i).id;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2F));
                rebuildWidgets();
            }
            return true;
        }
        if (Ui.in(mx, my, mx0, my0 + 16, mw, mh - 16)) {
            dragging = true;
            moved = false;
            downX = mx;
            downY = my;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (dragging && btn == 0) {
            if (Math.abs(mx - downX) > 3 || Math.abs(my - downY) > 3) moved = true;
            if (moved) {
                float[] p = pan();
                p[0] += (float) dx;
                p[1] += (float) dy;
            }
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        if (dragging && btn == 0) {
            dragging = false;
            if (!moved) {
                Quest q = nodeAt(mx, my);
                if (q != null) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    minecraft.setScreen(new QuestDetailScreen(this, q.id));
                }
            }
            return true;
        }
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (Ui.in(mx, my, sx, sy, sw, sh)) {
            int rows = Math.max(1, sh / ROW);
            int max = Math.max(0, ClientData.data.chapters.size() - rows);
            chapScroll = Mth.clamp(chapScroll - (int) Math.signum(delta), 0, max);
            return true;
        }
        if (Ui.in(mx, my, mx0, my0, mw, mh)) {
            pan()[1] += (float) (delta * 24.0);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ClientModEvents.OPEN.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
