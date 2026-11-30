package com.libromx.net;

import com.libromx.data.BookData;
import com.libromx.server.Actions;
import com.libromx.server.ProgressStore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    /** Sube este numero cuando cambie el formato de los paquetes (cliente y servidor deben coincidir). */
    private static final String PROTOCOL = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("libromx", "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private Net() {
    }

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, RequestPacket.class, RequestPacket::encode, RequestPacket::decode, RequestPacket::handle);
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
        CHANNEL.registerMessage(id++, EditPacket.class, EditPacket::encode, EditPacket::decode, EditPacket::handle);
        CHANNEL.registerMessage(id++, ClaimPacket.class, ClaimPacket::encode, ClaimPacket::decode, ClaimPacket::handle);
        CHANNEL.registerMessage(id++, ToastPacket.class, ToastPacket::encode, ToastPacket::decode, ToastPacket::handle);
    }

    private static String progressJson(ServerPlayer p) {
        return ProgressStore.get(p.getUUID()).toJson();
    }

    /** Libros + progreso del jugador. */
    public static void sync(ServerPlayer p, boolean open) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
            new SyncPacket(BookData.server().toJson(), progressJson(p), Actions.isAdmin(p), open));
    }

    /** Solo el progreso (ligero). */
    public static void syncProgress(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
            new SyncPacket("", progressJson(p), Actions.isAdmin(p), false));
    }

    public static void syncAll(MinecraftServer s) {
        String json = BookData.server().toJson();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SyncPacket(json, progressJson(p), Actions.isAdmin(p), false));
        }
    }

    public static void toast(ServerPlayer p, ToastPacket t) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), t);
    }

    public static void toastAll(MinecraftServer s, ToastPacket t) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), t);
    }
}
