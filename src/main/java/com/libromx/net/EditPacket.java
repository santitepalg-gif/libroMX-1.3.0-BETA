package com.libromx.net;

import com.libromx.data.BookData;
import com.libromx.data.Chapter;
import com.libromx.data.Entry;
import com.libromx.data.Quest;
import com.libromx.server.Actions;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Cliente -> servidor: ediciones de administrador. Siempre se valida el permiso en el servidor. */
public class EditPacket {
    public static final int ADD = 0;            // crear o editar entrada (avisos / dificultad / crafteo)
    public static final int REMOVE = 1;         // quitar entrada por indice
    public static final int APPLY = 2;          // dificultad: marcar actual y anunciar (solo texto) / avisos: reenviar
    public static final int QUEST_SAVE = 3;     // crear o editar mision (entry = json de Quest)
    public static final int QUEST_DELETE = 4;   // entry = id
    public static final int CHAPTER_SAVE = 5;   // entry = json de Chapter
    public static final int CHAPTER_DELETE = 6; // entry = id

    public final int action;
    public final int book;
    public final int index;
    public final String entry;

    public EditPacket(int action, int book, int index, String entry) {
        this.action = action;
        this.book = book;
        this.index = index;
        this.entry = entry == null ? "" : entry;
    }

    public static EditPacket of(int action, int book, int index, Object obj) {
        return new EditPacket(action, book, index, obj == null ? "" : BookData.NET_GSON.toJson(obj));
    }

    public static EditPacket id(int action, int book, String id) {
        return new EditPacket(action, book, -1, id);
    }

    public static void encode(EditPacket m, FriendlyByteBuf b) {
        b.writeByte(m.action);
        b.writeByte(m.book);
        b.writeInt(m.index);
        b.writeUtf(m.entry, 32767);
    }

    public static EditPacket decode(FriendlyByteBuf b) {
        return new EditPacket(b.readByte(), b.readByte(), b.readInt(), b.readUtf(32767));
    }

    private static void fail(ServerPlayer p, String err) {
        if (err != null) p.sendSystemMessage(Component.literal(err).withStyle(ChatFormatting.RED));
    }

    public static void handle(EditPacket m, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null || !Actions.isAdmin(p)) return;
            MinecraftServer s = p.getServer();
            if (s == null) return;
            try {
                switch (m.action) {
                    case ADD -> {
                        Entry e = BookData.NET_GSON.fromJson(m.entry, Entry.class);
                        if (e == null) return;
                        e.fix();
                        fail(p, Actions.saveEntry(s, m.book, e));
                    }
                    case REMOVE -> Actions.remove(s, m.book, m.index);
                    case APPLY -> Actions.apply(s, m.book, m.index);
                    case QUEST_SAVE -> {
                        Quest q = BookData.NET_GSON.fromJson(m.entry, Quest.class);
                        if (q == null) return;
                        q.fix();
                        fail(p, Actions.saveQuest(s, q));
                    }
                    case QUEST_DELETE -> Actions.deleteQuest(s, m.entry);
                    case CHAPTER_SAVE -> {
                        Chapter c = BookData.NET_GSON.fromJson(m.entry, Chapter.class);
                        if (c == null) return;
                        fail(p, Actions.saveChapter(s, c));
                    }
                    case CHAPTER_DELETE -> Actions.deleteChapter(s, m.entry);
                    default -> {
                    }
                }
            } catch (RuntimeException ex) {
                // JSON mal formado u otro dato invalido: se ignora, nunca debe tumbar el servidor
            }
        });
        ctx.setPacketHandled(true);
    }
}
