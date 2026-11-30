package com.libromx.net;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** El cliente pide los datos actuales (al abrir el menu). */
public class RequestPacket {
    public static void encode(RequestPacket m, FriendlyByteBuf b) {
    }

    public static RequestPacket decode(FriendlyByteBuf b) {
        return new RequestPacket();
    }

    public static void handle(RequestPacket m, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p != null) Net.sync(p, false);
        });
        ctx.setPacketHandled(true);
    }
}
