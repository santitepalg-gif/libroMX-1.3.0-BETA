package com.libromx.net;

import com.libromx.client.ClientHooks;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Servidor -> cliente: mostrar un aviso emergente (toast) y/o reproducir un sonido. */
public class ToastPacket {
    public final String title;
    public final String body;
    public final String icon;
    public final int color;
    public final String sound;
    public final boolean show;

    public ToastPacket(String title, String body, String icon, int color, String sound, boolean show) {
        this.title = title == null ? "" : title;
        this.body = body == null ? "" : body;
        this.icon = icon == null ? "" : icon;
        this.color = color;
        this.sound = sound == null ? "none" : sound;
        this.show = show;
    }

    public static void encode(ToastPacket m, FriendlyByteBuf b) {
        b.writeUtf(m.title, 300);
        b.writeUtf(m.body, 600);
        b.writeUtf(m.icon, 100);
        b.writeInt(m.color);
        b.writeUtf(m.sound, 32);
        b.writeBoolean(m.show);
    }

    public static ToastPacket decode(FriendlyByteBuf b) {
        return new ToastPacket(b.readUtf(300), b.readUtf(600), b.readUtf(100), b.readInt(), b.readUtf(32), b.readBoolean());
    }

    public static void handle(ToastPacket m, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.onToast(m)));
        ctx.setPacketHandled(true);
    }
}
