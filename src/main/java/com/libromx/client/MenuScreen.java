package com.libromx.client;

import com.libromx.data.BookData;
import com.libromx.data.Quest;
import com.libromx.data.QuestState;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Menu principal: cuatro libros en cruz con animacion de aparicion. */
public class MenuScreen extends Screen implements Refreshable {
    /** Indices = BookData.CRAFTS, NOTICES, DIFFICULTY, QUESTS */
    static final String[] NAMES = {"Crafteos", "Notificaciones", "Cambio de dificultad", "Misiones"};
    static final String[] SUB = {"Recetas especiales de la casa", "Avisos y noticias de la raza", "Textos de cada reto del mundo", "Tus retos, premios y capítulos"};
    private static final int[] LABEL_COLOR = {0x40C9D0, 0xFF6EB4, 0xFFC833, 0x66E08A};
    private static final double[] ANGLE = {180.0, 0.0, 90.0, -90.0};
    private static final int N = 4;
    private static final ResourceLocation[] ICON = new ResourceLocation[N];

    static {
        for (int i = 0; i < N; i++) ICON[i] = new ResourceLocation("libromx", "textures/gui/book_" + i + ".png");
    }

    private final long start = Util.getMillis();
    private long last = start;
    private final float[] hover = new float[N];
    private final float[] bx = new float[N];
    private final float[] by = new float[N];
    private final float[] size = new float[N];
    private int hoverIdx = -1;

    public MenuScreen() {
        super(Component.literal("Libro MX"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onData() {
        // los datos se leen directamente de ClientData en cada frame
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float u = t - 1.0F;
        return 1.0F + c3 * u * u * u + c1 * u * u;
    }

    private int readyQuests() {
        BookData d = ClientData.data;
        int n = 0;
        for (Quest q : d.quests) if (QuestState.of(q, ClientData.progress, d) == QuestState.READY) n++;
        return n;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long now = Util.getMillis();
        float dt = Math.min(100.0F, (float) (now - last));
        last = now;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.fillGradient(0, 0, width, height, 0x38000000, 0x70000000);
        drawGarland(g, now);

        float cx = width / 2.0F;
        float cy = height / 2.0F + 2.0F;
        float t = Mth.clamp((now - start) / 450.0F, 0.0F, 1.0F);
        float spawn = easeOutBack(t);
        float radius = Math.max(50.0F, Math.min(80.0F, Math.min(width, height) * 0.27F));
        float baseSize = Math.max(38.0F, Math.min(54.0F, radius * 0.7F));
        hoverIdx = -1;

        for (int i = 0; i < N; i++) {
            double a = Math.toRadians(ANGLE[i]);
            float bob = (float) Math.sin(now / 520.0 + i * 2.1) * 2.5F;
            bx[i] = cx + (float) Math.cos(a) * radius * 1.25F * spawn;
            by[i] = cy + (float) Math.sin(a) * radius * spawn + bob;
            size[i] = baseSize * (1.0F + 0.22F * hover[i]) * (0.4F + 0.6F * Math.min(1.0F, spawn));
            if (t >= 1.0F && Math.abs(mx - bx[i]) < baseSize * 0.6F && Math.abs(my - by[i]) < baseSize * 0.6F) hoverIdx = i;
        }
        for (int i = 0; i < N; i++) {
            float target = i == hoverIdx ? 1.0F : 0.0F;
            hover[i] += (target - hover[i]) * Math.min(1.0F, dt / 90.0F);
        }

        // titulo y descripcion en el centro
        g.drawCenteredString(font, Component.literal("Libro MX"), (int) cx, (int) cy - 12, Ui.GOLD);
        if (hoverIdx >= 0) {
            int y = (int) cy;
            for (FormattedCharSequence line : font.split(Component.literal(SUB[hoverIdx]), 110)) {
                int w = font.width(line);
                g.drawString(font, line, (int) cx - w / 2, y, Ui.DIM, false);
                y += 10;
            }
        }

        for (int i = 0; i < N; i++) {
            int s = Math.round(size[i]);
            int x = Math.round(bx[i] - s / 2.0F);
            int y = Math.round(by[i] - s / 2.0F);
            g.fill(x + s / 6, y + s + 1, x + s - s / 6, y + s + 3, 0x44000000);
            g.blit(ICON[i], x, y, s, s, 0.0F, 0.0F, 32, 32, 32, 32);
            // etiqueta bajo cada libro
            int ty = y + s + 5;
            int w = font.width(NAMES[i]) + 10;
            boolean h = i == hoverIdx;
            g.fill((int) bx[i] - w / 2, ty - 3, (int) bx[i] + w / 2, ty + 11, h ? 0xA0000000 : 0x60000000);
            g.drawCenteredString(font, Component.literal(NAMES[i]), (int) bx[i], ty, h ? LABEL_COLOR[i] | 0xFF000000 : Ui.DIM);
        }

        // insignia de misiones listas para reclamar
        int ready = readyQuests();
        if (ready > 0 && t >= 1.0F) {
            int i = BookData.QUESTS;
            int s = Math.round(size[i]);
            int x = Math.round(bx[i] + s / 2.0F) - 6;
            int y = Math.round(by[i] - s / 2.0F) - 2;
            String txt = ready > 9 ? "9+" : String.valueOf(ready);
            int bw = Math.max(12, font.width(txt) + 6);
            float pulse = (float) (Math.sin(now / 220.0) * 0.5 + 0.5);
            g.fill(x - 1, y - 1, x + bw + 1, y + 13, 0xFF000000);
            g.fill(x, y, x + bw, y + 12, Ui.mix(0xFFCC2222, 0xFFFF6644, pulse));
            g.drawCenteredString(font, txt, x + bw / 2, y + 2, 0xFFFFFFFF);
        }

        g.drawCenteredString(font, Component.literal("G / ESC para cerrar"), (int) cx, height - 14, 0xFFDDD0BD);
        super.render(g, mx, my, pt);
    }

    private void drawGarland(GuiGraphics g, long now) {
        int sway = (int) Math.round(Math.sin(now / 1400.0) * 2.0);
        Ui.papel(g, 0, 0, width, sway);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0 && hoverIdx >= 0) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
            if (hoverIdx == BookData.QUESTS) minecraft.setScreen(new QuestScreen());
            else minecraft.setScreen(new BookScreen(hoverIdx));
            return true;
        }
        return super.mouseClicked(mx, my, btn);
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
