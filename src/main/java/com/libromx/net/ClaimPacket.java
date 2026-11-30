package com.libromx.net;

import com.libromx.server.QuestLogic;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Cliente -> servidor: reclamar la recompensa de una mision completada. */
public class ClaimPacket {
    public final String questId;

    public ClaimPacket(String questId) {
        this.questId = questId == null ? "" : questId;
    }

    public static void encode(ClaimPacket m, FriendlyByteBuf b) {
        b.writeUtf(m.questId, 64);
    }

    public static ClaimPacket decode(FriendlyByteBuf b) {
        return new ClaimPacket(b.readUtf(64));
    }

    public static void handle(ClaimPacket m, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p != null) QuestLogic.claim(p, m.questId);
        });
        ctx.setPacketHandled(true);
    }
}
