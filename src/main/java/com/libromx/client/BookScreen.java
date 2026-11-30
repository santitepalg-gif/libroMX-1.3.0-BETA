package com.libromx.client;

import com.libromx.data.BookData;
import com.libromx.data.Entry;
import com.libromx.net.EditPacket;
import com.libromx.net.Net;
import com.libromx.util.TextFmt;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Libro con animacion de apertura y de pasar pagina. Se usa para Crafteos, Notificaciones y
 * Cambios de dificultad (que es SOLO TEXTO: nunca cambia la dificultad real del mundo).
 */
public class BookScreen extends Screen implements Refreshable {
    static final int PW = 128;
    static final int PH = 168;
    static final int TOP = 26;
    static final int BOTTOM = 134;
    static final long OPEN_MS = 700L;
    static final long FLIP_MS = 450L;
    static final int TEXT = 0xF3E8C3;
    static final int TEXT_DIM = 0xC9B6A0;
    static final int GOLD = 0xFFC66B;

    private static final ResourceLocation PAGE_L = tex("page_left");
    private static final ResourceLocation PAGE_R = tex("page_right");
    private static final ResourceLocation[] COVER = {tex("cover_0"), tex("cover_1"), tex("cover_2"), tex("cover_3")};
    private static final ResourceLocation[] ICON = {tex("book_0"), tex("book_1"), tex("book_2"), tex("book_3")};
    private static final String[] SUB = {"Recetas especiales de la casa", "Avisos y noticias de la raza", "Textos de cada reto del mundo", "Tus retos"};

    private final int book;
    private final List<List<Block>> pages = new ArrayList<>();
    private int spreads = 1;
    private int spread = 0;
    private final long openStart = Util.getMillis();
    private int flipDir = 0;
    private long flipStart = 0L;
    private float sc = 1.0F;
    private int cxS;
    private int cyS;
    private EditBox box;
    private String boxText = "";
    private ItemStack hoverStack;

    private static ResourceLocation tex(String n) {
        return new ResourceLocation("libromx", "textures/gui/" + n + ".png");
    }

    public BookScreen(int book) {
        super(Component.literal(MenuScreen.NAMES[book]));
        this.book = book;
        playSound(0.8F);
    }

    private void playSound(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onData() {
        if (box != null) boxText = box.getValue();
        rebuildWidgets();
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        if (box != null) boxText = box.getValue();
        super.resize(mc, w, h);
    }

    @Override
    protected void init() {
        float s = Math.min((width - 16) / 256.0F, (height - 58) / 168.0F);
        sc = Math.max(0.5F, Math.min(2.0F, (float) Math.floor(s * 2.0F) / 2.0F));
        cxS = width / 2;
        cyS = (height - 28) / 2;
        int barY = cyS + Math.round(168.0F * sc / 2.0F) + 6;
        int bw = Math.max(250, Math.round(256.0F * sc));
        int bx = cxS - bw / 2;
        addRenderableWidget(new MxButton(bx, barY, 56, 20, Component.literal("Menú"), b -> minecraft.setScreen(new MenuScreen())));
        box = null;
        if (ClientData.admin) {
            if (book == BookData.CRAFTS) {
                String btn = "Añadir receta";
                int btnW = font.width(btn) + 14;
                int x0 = bx + 60;
                int w0 = bw - 60;
                box = new EditBox(font, x0, barY, Math.max(40, w0 - btnW - 4), 20, Component.literal("Item"));
                box.setMaxLength(100);
                box.setHint(Component.literal("Item (minecraft:torch)"));
                box.setValue(boxText);
                addRenderableWidget(box);
                addRenderableWidget(new MxButton(x0 + w0 - btnW, barY, btnW, 20, Component.literal(btn), b -> submitCraft()));
            } else {
                String btn = book == BookData.NOTICES ? "+ Nuevo aviso" : "+ Nuevo texto de dificultad";
                int btnW = font.width(btn) + 16;
                addRenderableWidget(new MxButton(bx + 60, barY, btnW, 20, Component.literal(btn),
                    b -> minecraft.setScreen(new ComposerScreen(this, book, null))).accent(Ui.GREEN));
            }
        }
        layout();
    }

    private void submitCraft() {
        if (box == null) return;
        String s = box.getValue().trim();
        if (s.isEmpty()) return;
        Entry e = new Entry();
        e.result = s;
        Net.CHANNEL.sendToServer(EditPacket.of(EditPacket.ADD, book, -1, e));
        box.setValue("");
        boxText = "";
    }

    // ------------------------------------------------------------------ layout

    private void layout() {
        pages.clear();
        pages.add(Collections.emptyList());
        List<Entry> list = ClientData.data.list(book);
        List<Block> cur = new ArrayList<>();
        int y = TOP;
        for (int i = 0; i < list.size(); i++) {
            Block b = makeBlock(list.get(i), i);
            if (!cur.isEmpty() && y + b.h > BOTTOM) {
                pages.add(cur);
                cur = new ArrayList<>();
                y = TOP;
            }
            b.y = y;
            cur.add(b);
            y += b.h;
        }
        pages.add(cur.isEmpty() ? Collections.emptyList() : cur);
        spreads = (pages.size() + 1) / 2;
        spread = Mth.clamp(spread, 0, spreads - 1);
    }

    private static String ago(long t) {
        if (t <= 0) return "";
        long s = Math.max(0, (System.currentTimeMillis() - t) / 1000);
        if (s < 60) return "hace un momento";
        long m = s / 60;
        if (m < 60) return "hace " + m + " min";
        long h = m / 60;
        if (h < 24) return "hace " + h + " h";
        long d = h / 24;
        return "hace " + d + (d == 1 ? " día" : " días");
    }

    private Block makeBlock(Entry e, int idx) {
        boolean admin = ClientData.admin;
        Block b = new Block();
        b.e = e;
        b.idx = idx;
        b.accent = Ui.argb(book == BookData.DIFFICULTY ? e.accent(e.levelColor()) : e.accent(GOLD));
        b.icon = book == BookData.CRAFTS ? null : Icons.stack(e.icon, 1);
        b.tx = b.icon != null ? 20 : 0;
        int tw = PW - 24 - b.tx;

        Component title;
        if (book == BookData.CRAFTS && e.title.isBlank()) {
            ItemStack out = Icons.stack(Entry.idOf(e.result), 1);
            title = out == null ? Component.empty() : out.getHoverName().copy().withStyle(ChatFormatting.GOLD);
        } else {
            title = TextFmt.parse(e.title);
        }
        b.title = font.split(title, tw);
        b.desc = e.desc.isEmpty() ? Collections.emptyList() : font.split(TextFmt.parse(e.desc), 100);
        int titleH = Math.max(b.title.size() * 10, b.icon != null ? 18 : 0);
        int h = 4 + titleH + b.desc.size() * 10 + 2;

        if (book == BookData.DIFFICULTY) {
            boolean current = e.id.equals(ClientData.data.currentDifficulty);
            b.extra = "Nivel: " + e.levelLabel() + (current ? "  ★ ACTUAL" : "");
            b.extraColor = Ui.argb(current ? 0x55FF55 : e.levelColor());
            h += 10;
        } else if (book == BookData.NOTICES && e.time > 0) {
            b.extra = ago(e.time);
            b.extraColor = 0xFF9C8CAB;
            h += 10;
        }

        if (book == BookData.CRAFTS) {
            b.grid = new ItemStack[9];
            for (int i = 0; i < 9; i++) b.grid[i] = Icons.stack(e.grid.get(i), 1);
            b.result = Icons.stack(Entry.idOf(e.result), Entry.countOf(e.result));
            h += 56;
        }

        b.btns = new ArrayList<>();
        if (admin) {
            int x = 12;
            if (book != BookData.CRAFTS) x = addBtn(b, x, "Editar", 1, 0xFFFFD34E);
            if (book == BookData.NOTICES) x = addBtn(b, x, "Reenviar", 3, 0xFF55FFFF);
            if (book == BookData.DIFFICULTY) x = addBtn(b, x, "Marcar actual", 3, 0xFF55FF55);
            addBtn(b, x, "Quitar", 2, 0xFFFF5555);
            h += 11;
        }
        b.h = h + 8;
        return b;
    }

    private int addBtn(Block b, int x, String label, int action, int color) {
        Btn t = new Btn();
        t.label = label;
        t.x = x;
        t.w = font.width(label) + 4;
        t.action = action;
        t.color = color;
        b.btns.add(t);
        return x + t.w + 4;
    }

    // ------------------------------------------------------------------ dibujo

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long now = Util.getMillis();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.fillGradient(0, 0, width, height, 0x50000000, 0x80000000);
        hoverStack = null;
        float openT = Mth.clamp((now - openStart) / (float) OPEN_MS, 0.0F, 1.0F);
        if (flipDir != 0 && now - flipStart >= FLIP_MS) {
            spread += flipDir;
            flipDir = 0;
        }
        float lx = (mx - cxS) / sc;
        float ly = (my - cyS) / sc + 84.0F;
        g.pose().pushPose();
        g.pose().translate((float) cxS, (float) cyS, 0.0F);
        g.pose().scale(sc, sc, 1.0F);
        g.pose().translate(0.0F, -84.0F, 0.0F);
        if (openT < 1.0F) drawOpening(g, openT);
        else if (flipDir != 0) drawFlip(g, Mth.clamp((now - flipStart) / (float) FLIP_MS, 0.0F, 1.0F));
        else drawSpread(g, lx, ly);
        g.pose().popPose();
        super.render(g, mx, my, pt);
        if (hoverStack != null) g.renderTooltip(font, hoverStack, mx, my);
    }

    private void drawOpening(GuiGraphics g, float t) {
        float e = smooth(t);
        float theta = e * 180.0F;
        g.pose().pushPose();
        g.pose().translate(-64.0F * (1.0F - e), 84.0F, 0.0F);
        float zoom = 0.7F + 0.3F * e;
        g.pose().scale(zoom, zoom, 1.0F);
        g.pose().translate(0.0F, -84.0F, 0.0F);
        if (e > 0.02F) drawPage(g, 1, true, 0.0F, 0.0F, false);
        float cos = (float) Math.cos(Math.toRadians(theta));
        int shade = (int) (Math.sin(Math.toRadians(theta)) * 100.0);
        g.pose().pushPose();
        g.pose().scale(Math.max(0.001F, Math.abs(cos)), 1.0F, 1.0F);
        if (theta < 90.0F) {
            g.blit(COVER[book], 0, 0, 0.0F, 0.0F, PW, PH, PW, PH);
            g.fill(0, 0, PW, PH, shade << 24);
        } else {
            g.pose().translate(-128.0F, 0.0F, 0.0F);
            drawPage(g, 0, false, 0.0F, 0.0F, false);
            g.fill(0, 0, PW, PH, shade << 24);
        }
        g.pose().popPose();
        g.pose().popPose();
    }

    private void drawFlip(GuiGraphics g, float f) {
        float e = smooth(f);
        int a = flipDir > 0 ? spread : spread - 1;
        float theta = (flipDir > 0 ? e : 1.0F - e) * 180.0F;
        g.pose().pushPose();
        g.pose().translate(-128.0F, 0.0F, 0.0F);
        drawPage(g, 2 * a, false, 0.0F, 0.0F, false);
        g.pose().popPose();
        drawPage(g, 2 * a + 3, true, 0.0F, 0.0F, false);
        float cos = (float) Math.cos(Math.toRadians(theta));
        int shade = (int) (Math.sin(Math.toRadians(theta)) * 90.0);
        g.pose().pushPose();
        g.pose().scale(Math.max(0.001F, Math.abs(cos)), 1.0F, 1.0F);
        if (theta < 90.0F) {
            drawPage(g, 2 * a + 1, true, 0.0F, 0.0F, false);
        } else {
            g.pose().translate(-128.0F, 0.0F, 0.0F);
            drawPage(g, 2 * a + 2, false, 0.0F, 0.0F, false);
        }
        g.fill(0, 0, PW, PH, shade << 24);
        g.pose().popPose();
    }

    private void drawSpread(GuiGraphics g, float lx, float ly) {
        int l = spread * 2;
        g.pose().pushPose();
        g.pose().translate(-128.0F, 0.0F, 0.0F);
        drawPage(g, l, false, lx + 128.0F, ly, true);
        g.pose().popPose();
        drawPage(g, l + 1, true, lx, ly, true);
        boolean arrowY = ly >= 150.0F && ly <= 163.0F;
        if (spread > 0) {
            boolean h = arrowY && lx >= -110.0F && lx <= -94.0F;
            g.drawString(font, "<", -104, 154, h ? 0xFFFFFF : GOLD, false);
        }
        if (spread < spreads - 1) {
            boolean h = arrowY && lx >= 94.0F && lx <= 110.0F;
            g.drawString(font, ">", 98, 154, h ? 0xFFFFFF : GOLD, false);
        }
    }

    private void drawPage(GuiGraphics g, int idx, boolean right, float lx, float ly, boolean live) {
        g.blit(right ? PAGE_R : PAGE_L, 0, 0, 0.0F, 0.0F, PW, PH, PW, PH);
        if (idx < 0 || idx >= pages.size()) return;
        if (idx == 0) {
            drawIntro(g, lx, ly, live);
            return;
        }
        List<Block> blocks = pages.get(idx);
        if (blocks.isEmpty()) g.drawCenteredString(font, "Nada por aquí todavía.", 64, 80, TEXT_DIM);
        for (Block b : blocks) drawBlock(g, b, lx, ly, live);
        g.drawCenteredString(font, "- " + idx + " -", 64, 154, GOLD);
    }

    // Botones de la portada de Notificaciones (opciones personales del jugador)
    private boolean optToasts() {
        return ClientConfig.TOASTS.get();
    }

    private boolean optSounds() {
        return ClientConfig.SOUNDS.get();
    }

    private void drawIntro(GuiGraphics g, float lx, float ly, boolean live) {
        g.blit(ICON[book], 44, 20, 40, 40, 0.0F, 0.0F, 32, 32, 32, 32);
        g.pose().pushPose();
        g.pose().translate(64.0F, 66.0F, 0.0F);
        g.pose().scale(1.4F, 1.4F, 1.0F);
        String name = book == BookData.DIFFICULTY ? "Dificultad" : MenuScreen.NAMES[book];
        g.drawCenteredString(font, name, 0, 0, GOLD | 0xFF000000);
        g.pose().popPose();
        int y = 84;
        for (FormattedCharSequence line : font.split(Component.literal(SUB[book]), 104)) {
            int w = font.width(line);
            g.drawString(font, line, (128 - w) / 2, y, TEXT_DIM, false);
            y += 10;
        }
        int n = ClientData.data.list(book).size();
        g.drawCenteredString(font, n + (n == 1 ? " entrada" : " entradas"), 64, y + 4, TEXT);
        y += 18;
        if (book == BookData.DIFFICULTY) {
            for (FormattedCharSequence line : font.split(Component.literal("Solo texto: aquí se anuncia el reto, no cambia la dificultad real del mundo."), 100)) {
                int w = font.width(line);
                g.drawString(font, line, (128 - w) / 2, y, 0xE0B070, false);
                y += 10;
            }
        }
        if (book == BookData.NOTICES) {
            drawToggle(g, 14, 118, "Avisos emergentes: " + (optToasts() ? "SÍ" : "NO"), optToasts(), lx, ly, live);
            drawToggle(g, 14, 132, "Sonidos: " + (optSounds() ? "SÍ" : "NO"), optSounds(), lx, ly, live);
        }
    }

    private void drawToggle(GuiGraphics g, int x, int y, String text, boolean on, float lx, float ly, boolean live) {
        boolean h = live && lx >= x && lx < x + 100 && ly >= y && ly < y + 12;
        g.fill(x, y, x + 100, y + 12, 0xFF000000);
        g.fill(x + 1, y + 1, x + 99, y + 11, h ? 0xFF5A4720 : 0xFF3B2A12);
        g.fill(x + 3, y + 3, x + 9, y + 9, on ? 0xFF55FF55 : 0xFF774444);
        g.drawString(font, text, x + 13, y + 2, h ? 0xFFFFFF : TEXT, false);
    }

    private void drawBlock(GuiGraphics g, Block b, float lx, float ly, boolean live) {
        int x = 12;
        int y = b.y + 2;
        g.fill(9, b.y + 2, 11, b.y + b.h - 6, b.accent);

        int titleH = Math.max(b.title.size() * 10, b.icon != null ? 18 : 0);
        if (b.icon != null) {
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF000000);
            g.fill(x, y, x + 16, y + 16, 0xFF3B2A12);
            g.renderItem(b.icon, x, y);
        }
        int ty = y + (titleH - b.title.size() * 10) / 2;
        for (FormattedCharSequence line : b.title) {
            g.drawString(font, line, x + b.tx, ty, 0xFF000000 | TEXT, false);
            ty += 10;
        }
        y += titleH;
        for (FormattedCharSequence line : b.desc) {
            g.drawString(font, line, x + 2, y, 0xFF000000 | TEXT_DIM, false);
            y += 10;
        }
        if (b.extra != null) {
            g.drawString(font, b.extra, x + 2, y, b.extraColor, false);
            y += 10;
        }

        if (b.grid != null) {
            int gx = x;
            int gy = y + 2;
            for (int i = 0; i < 9; i++) {
                int sx = gx + i % 3 * 18;
                int sy = gy + i / 3 * 18;
                slot(g, sx, sy);
                ItemStack st = b.grid[i];
                if (st != null) {
                    g.renderItem(st, sx + 1, sy + 1);
                    if (live && lx >= sx && lx < sx + 18 && ly >= sy && ly < sy + 18) hoverStack = st;
                }
            }
            int ax = gx + 60;
            int ay = gy + 24;
            g.fill(ax, ay + 3, ax + 10, ay + 5, 0xFFC4A35C);
            g.fill(ax + 10, ay + 1, ax + 11, ay + 7, 0xFFC4A35C);
            g.fill(ax + 11, ay + 2, ax + 12, ay + 6, 0xFFC4A35C);
            g.fill(ax + 12, ay + 3, ax + 13, ay + 5, 0xFFC4A35C);
            int rx = gx + 78;
            int ry = gy + 18;
            slot(g, rx, ry);
            if (b.result != null) {
                g.renderItem(b.result, rx + 1, ry + 1);
                g.renderItemDecorations(font, b.result, rx + 1, ry + 1);
                if (live && lx >= rx && lx < rx + 18 && ly >= ry && ly < ry + 18) hoverStack = b.result;
            }
            y = gy + 56;
        }

        for (Btn t : b.btns) {
            int by = b.y + b.h - 16;
            boolean h = live && lx >= t.x && lx < t.x + t.w && ly >= by && ly < by + 11;
            g.drawString(font, t.label, t.x + 2, by + 1, h ? 0xFFFFFFFF : t.color, false);
            g.fill(t.x + 2, by + 10, t.x + t.w - 2, by + 11, h ? 0xFFFFFFFF : (t.color & 0x00FFFFFF) | 0x66000000);
        }
        g.fill(12, b.y + b.h - 5, 116, b.y + b.h - 4, 0x55000000 | 0x3B2A12);
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF373737);
    }

    // ------------------------------------------------------------------ interaccion

    private boolean animating() {
        return flipDir != 0 || Util.getMillis() - openStart < OPEN_MS;
    }

    private void startFlip(int dir) {
        if (animating()) return;
        if (dir > 0 && spread >= spreads - 1) return;
        if (dir < 0 && spread <= 0) return;
        flipDir = dir;
        flipStart = Util.getMillis();
        playSound(1.0F);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (super.mouseClicked(mx, my, btn)) return true;
        if (btn != 0 || animating()) return false;
        float lx = (float) ((mx - cxS) / sc);
        float ly = (float) ((my - cyS) / sc + 84.0);
        if (ly >= 150.0F && ly <= 163.0F) {
            if (lx >= -110.0F && lx <= -94.0F) {
                startFlip(-1);
                return true;
            }
            if (lx >= 94.0F && lx <= 110.0F) {
                startFlip(1);
                return true;
            }
        }
        if (lx < -128.0F || lx > 128.0F) return false;
        boolean right = lx >= 0.0F;
        int pageIdx = spread * 2 + (right ? 1 : 0);
        float plx = right ? lx : lx + 128.0F;

        // opciones personales en la portada de Notificaciones
        if (pageIdx == 0 && book == BookData.NOTICES) {
            if (plx >= 14 && plx < 114 && ly >= 118 && ly < 130) {
                ClientConfig.TOASTS.set(!optToasts());
                ClientConfig.TOASTS.save();
                playSound(1.2F);
                return true;
            }
            if (plx >= 14 && plx < 114 && ly >= 132 && ly < 144) {
                ClientConfig.SOUNDS.set(!optSounds());
                ClientConfig.SOUNDS.save();
                if (optSounds()) Sounds.preview("chime");
                return true;
            }
        }
        if (!ClientData.admin) return false;
        if (pageIdx <= 0 || pageIdx >= pages.size()) return false;
        for (Block b : pages.get(pageIdx)) {
            int by = b.y + b.h - 16;
            if (ly < by || ly >= by + 11) continue;
            for (Btn t : b.btns) {
                if (plx < t.x || plx >= t.x + t.w) continue;
                switch (t.action) {
                    case 1 -> minecraft.setScreen(new ComposerScreen(this, book, b.e));
                    case 2 -> Net.CHANNEL.sendToServer(EditPacket.of(EditPacket.REMOVE, book, b.idx, null));
                    case 3 -> Net.CHANNEL.sendToServer(EditPacket.of(EditPacket.APPLY, book, b.idx, null));
                    default -> {
                    }
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (delta > 0.0) startFlip(-1);
        else if (delta < 0.0) startFlip(1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = box != null && box.isFocused();
        if (!typing) {
            if (key == 263) {
                startFlip(-1);
                return true;
            }
            if (key == 262) {
                startFlip(1);
                return true;
            }
            if (ClientModEvents.OPEN.matches(key, scan)) {
                onClose();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    private static final class Btn {
        String label;
        int x;
        int w;
        int action;
        int color;
    }

    private static final class Block {
        Entry e;
        int idx;
        int y;
        int h;
        int tx;
        int accent;
        ItemStack icon;
        List<FormattedCharSequence> title = Collections.emptyList();
        List<FormattedCharSequence> desc = Collections.emptyList();
        ItemStack[] grid;
        ItemStack result;
        String extra;
        int extraColor;
        List<Btn> btns = new ArrayList<>();
    }
}
