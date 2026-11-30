package com.libromx.server;

import com.libromx.data.BookData;
import com.libromx.data.Entry;
import com.libromx.data.Progress;
import com.libromx.data.Quest;
import com.libromx.data.QuestState;
import com.libromx.net.Net;
import com.libromx.net.ToastPacket;
import com.libromx.util.TextFmt;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Reglas de las misiones: cuenta el avance, marca completadas y entrega recompensas.
 * Todo es del lado del servidor, asi que funciona igual en servidores y en mundos individuales.
 */
public final class QuestLogic {
    private static final Set<UUID> DIRTY = new HashSet<>();
    private static int tick = 0;

    private QuestLogic() {
    }

    private static Progress prog(ServerPlayer p) {
        return ProgressStore.get(p.getUUID());
    }

    private static void mark(ServerPlayer p) {
        DIRTY.add(p.getUUID());
        ProgressStore.markDirty();
    }

    // ------------------------------------------------------------------ eventos

    public static void onKill(ServerPlayer p, LivingEntity victim) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
        if (key != null) add(p, Quest.KILL, key.toString(), 1);
    }

    public static void onCraft(ServerPlayer p, ItemStack st) {
        if (st.isEmpty()) return;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (key != null) add(p, Quest.CRAFT, key.toString(), st.getCount());
    }

    private static boolean open(Quest q, Progress pr, BookData d) {
        return !pr.claimed.contains(q.id) && !pr.done.contains(q.id) && QuestState.unlocked(q, pr, d);
    }

    /** Suma avance a las misiones de ese tipo que tengan ese id como objetivo. */
    private static void add(ServerPlayer p, String type, String id, int amount) {
        BookData d = BookData.server();
        Progress pr = prog(p);
        boolean any = false;
        for (Quest q : d.quests) {
            if (!q.type.equals(type) || !open(q, pr, d)) continue;
            int[] c = pr.counts(q);
            boolean changed = false;
            for (int i = 0; i < q.targets.size(); i++) {
                if (!q.targetId(i).equals(id)) continue;
                int nv = Math.min(q.need(i), c[i] + amount);
                if (nv != c[i]) {
                    c[i] = nv;
                    changed = true;
                }
            }
            if (changed) {
                any = true;
                checkDone(p, q, pr);
            }
        }
        if (any) mark(p);
    }

    /** Cuenta lo que lleva el jugador en el inventario para las misiones de tipo "obtener". */
    public static void scanObtain(ServerPlayer p) {
        BookData d = BookData.server();
        Progress pr = prog(p);
        Map<String, Integer> have = null;
        boolean any = false;
        for (Quest q : d.quests) {
            if (!q.type.equals(Quest.OBTAIN) || !open(q, pr, d)) continue;
            if (have == null) have = inventoryCounts(p);
            int[] c = pr.counts(q);
            boolean changed = false;
            for (int i = 0; i < q.targets.size(); i++) {
                int nv = Math.min(q.need(i), have.getOrDefault(q.targetId(i), 0));
                if (nv != c[i]) {
                    c[i] = nv;
                    changed = true;
                }
            }
            if (changed) {
                any = true;
                checkDone(p, q, pr);
            }
        }
        if (any) mark(p);
    }

    private static Map<String, Integer> inventoryCounts(ServerPlayer p) {
        Map<String, Integer> m = new HashMap<>();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            ResourceLocation k = ForgeRegistries.ITEMS.getKey(st.getItem());
            if (k != null) m.merge(k.toString(), st.getCount(), Integer::sum);
        }
        return m;
    }

    private static void checkDone(ServerPlayer p, Quest q, Progress pr) {
        int[] c = pr.counts(q);
        for (int i = 0; i < q.targets.size(); i++) if (c[i] < q.need(i)) return;
        if (!pr.done.add(q.id)) return;
        MutableComponent msg = Component.literal("[Misión] ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
            .append(Component.literal("¡Completada! ").withStyle(ChatFormatting.GREEN))
            .append(TextFmt.parse(q.title))
            .append(Component.literal("  Abre el libro (G) para reclamar.").withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(msg);
        Net.toast(p, new ToastPacket("¡Misión completada!", q.title, q.iconId(), 0x55FF55, "complete", true));
    }

    // ------------------------------------------------------------------ reclamar

    public static boolean claim(ServerPlayer p, String id) {
        BookData d = BookData.server();
        Quest q = d.quest(id);
        if (q == null) return false;
        Progress pr = prog(p);
        QuestState st = QuestState.of(q, pr, d);
        if (st != QuestState.READY) {
            p.sendSystemMessage(Component.literal(st == QuestState.CLAIMED ? "Ya reclamaste esta misión." : "Aún no completas esta misión.").withStyle(ChatFormatting.RED));
            return false;
        }
        if (q.consume && q.type.equals(Quest.OBTAIN)) {
            Map<String, Integer> have = inventoryCounts(p);
            for (int i = 0; i < q.targets.size(); i++) {
                if (have.getOrDefault(q.targetId(i), 0) < q.need(i)) {
                    p.sendSystemMessage(Component.literal("Te faltan items en el inventario para entregar.").withStyle(ChatFormatting.RED));
                    pr.done.remove(q.id);
                    pr.counts.remove(q.id);
                    mark(p);
                    Net.syncProgress(p);
                    return false;
                }
            }
            for (int i = 0; i < q.targets.size(); i++) take(p, q.targetId(i), q.need(i));
        }
        for (String r : q.rewards) {
            ResourceLocation rl = ResourceLocation.tryParse(Entry.idOf(r).toLowerCase(Locale.ROOT));
            Item item = rl == null ? null : ForgeRegistries.ITEMS.getValue(rl);
            if (item == null) continue;
            int left = Quest.countOf(r);
            while (left > 0) {
                ItemStack stack = new ItemStack(item);
                int n = Math.min(left, Math.max(1, stack.getMaxStackSize()));
                stack.setCount(n);
                ItemHandlerHelper.giveItemToPlayer(p, stack);
                left -= n;
            }
        }
        if (q.xp > 0) p.giveExperiencePoints(q.xp);
        pr.claimed.add(q.id);
        mark(p);
        Net.toast(p, new ToastPacket("Recompensa reclamada", q.title, q.iconId(), 0xFFC66B, "levelup", true));
        scanObtain(p); // las hijas pueden estar ya completas
        Net.syncProgress(p);
        return true;
    }

    private static void take(ServerPlayer p, String id, int amount) {
        var inv = p.getInventory();
        int left = amount;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            ResourceLocation k = ForgeRegistries.ITEMS.getKey(st.getItem());
            if (k == null || !k.toString().equals(id)) continue;
            int n = Math.min(left, st.getCount());
            st.shrink(n);
            left -= n;
        }
        inv.setChanged();
    }

    // ------------------------------------------------------------------ administracion

    public static void reset(ServerPlayer p) {
        ProgressStore.reset(p.getUUID());
        Net.syncProgress(p);
    }

    /** Marca como completada (lista para reclamar) una mision, para pruebas o premios manuales. */
    public static boolean forceComplete(ServerPlayer p, String id) {
        BookData d = BookData.server();
        Quest q = d.quest(id);
        if (q == null) return false;
        Progress pr = prog(p);
        int[] c = pr.counts(q);
        for (int i = 0; i < q.targets.size(); i++) c[i] = q.need(i);
        checkDone(p, q, pr);
        mark(p);
        return true;
    }

    // ------------------------------------------------------------------ tick

    public static void tick(MinecraftServer s) {
        tick++;
        if (tick % 20 == 0) {
            boolean obtain = false;
            for (Quest q : BookData.server().quests) {
                if (q.type.equals(Quest.OBTAIN)) {
                    obtain = true;
                    break;
                }
            }
            if (obtain) for (ServerPlayer p : s.getPlayerList().getPlayers()) scanObtain(p);
        }
        if (tick % 5 == 0 && !DIRTY.isEmpty()) {
            for (UUID id : DIRTY) {
                ServerPlayer p = s.getPlayerList().getPlayer(id);
                if (p != null) Net.syncProgress(p);
            }
            DIRTY.clear();
        }
        if (tick % 1200 == 0) ProgressStore.save(s);
    }
}
