package com.libromx.client;

import com.libromx.data.BookData;
import com.libromx.data.Progress;
import com.libromx.net.SyncPacket;
import com.libromx.net.ToastPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void reset() {
        ClientData.data = new BookData();
        ClientData.progress = new Progress();
        ClientData.admin = false;
    }

    public static void onSync(SyncPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (!m.bookJson.isEmpty()) ClientData.data = BookData.fromJson(m.bookJson);
        ClientData.progress = Progress.fromJson(m.progressJson);
        ClientData.admin = m.admin;
        Screen screen = mc.screen;
        if (screen instanceof Refreshable r) {
            r.onData();
        } else if (m.open && screen == null) {
            mc.setScreen(new MenuScreen());
        }
    }

    public static void onToast(ToastPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.show && ClientConfig.TOASTS.get()) {
            mc.getToasts().addToast(new MxToast(m.title, m.body, m.icon, m.color, ClientConfig.TOAST_SECONDS.get() * 1000L));
        }
        Sounds.play(m.sound, 1.0F);
    }
}
