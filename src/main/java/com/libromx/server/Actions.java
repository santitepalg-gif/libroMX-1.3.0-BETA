package com.libromx.server;

import com.libromx.data.BookData;
import com.libromx.data.Chapter;
import com.libromx.data.Entry;
import com.libromx.data.Quest;
import com.libromx.net.Net;
import com.libromx.net.ToastPacket;
import com.libromx.util.TextFmt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;

/** Todas las operaciones de edicion de los libros (solo se llaman desde el servidor, ya validado el permiso). */
public final class Actions {
    public static final List<String> BASES = List.of("peaceful", "easy", "normal", "hard", "custom");
    public static final List<String> SOUNDS = List.of("none", "chime", "bell", "pling", "levelup", "orb", "complete");

    private Actions() {
    }

    /** Admin = operador (nivel 2) o el dueno de un mundo individual (aunque no tenga trucos activados). */
    public static boolean isAdmin(ServerPlayer p) {
        MinecraftServer s = p.getServer();
        return p.hasPermissions(2) || (s != null && s.isSingleplayerOwner(p.getGameProfile()));
    }

    private static String clip(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static String hex(String s) {
        if (s == null) return "";
        String t = s.trim().replace("#", "").toUpperCase(Locale.ROOT);
        if (t.length() != 6) return "";
        for (int i = 0; i < 6; i++) if (Character.digit(t.charAt(i), 16) < 0) return "";
        return t;
    }

    private static String validItem(String id) {
        if (id == null || id.isBlank()) return "";
        ResourceLocation rl = ResourceLocation.tryParse(id.trim().toLowerCase(Locale.ROOT));
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return "";
        Item it = ForgeRegistries.ITEMS.getValue(rl);
        return it == null || it == Items.AIR ? "" : rl.toString();
    }

    private static void changed(MinecraftServer s) {
        BookData.save(s);
        Net.syncAll(s);
    }

    // ============================================================ avisos y dificultad (texto)

    private static Entry clean(Entry e, int book) {
        Entry c = new Entry();
        c.id = e.id == null || e.id.isBlank() ? Entry.newId() : clip(e.id, 16);
        c.title = clip(e.title, 100);
        c.desc = clip(e.desc, 300);
        c.icon = validItem(e.icon);
        c.color = hex(e.color);
        c.sound = e.sound != null && SOUNDS.contains(e.sound) ? e.sound : "chime";
        c.toast = e.toast;
        c.chat = e.chat;
        if (book == BookData.DIFFICULTY) {
            String b = e.base == null ? "normal" : e.base.toLowerCase(Locale.ROOT);
            c.base = BASES.contains(b) ? b : "normal";
            c.label = clip(e.label, 24);
        }
        c.fix();
        return c;
    }

    /** Crea o edita (si el id ya existe) una entrada de Notificaciones o Cambios de dificultad. Devuelve error o null. */
    public static String saveEntry(MinecraftServer s, int book, Entry e) {
        if (book == BookData.CRAFTS) return addCraft(s, e.result);
        if (book != BookData.NOTICES && book != BookData.DIFFICULTY) return "Libro inválido.";
        Entry c = clean(e, book);
        if (c.title.isBlank()) return "Escribe un título.";
        List<Entry> l = BookData.server().list(book);
        int at = -1;
        for (int i = 0; i < l.size(); i++) if (l.get(i).id.equals(c.id)) at = i;
        if (at >= 0) {
            c.time = l.get(at).time;
            l.set(at, c);
            changed(s);
            return null;
        }
        if (l.size() >= BookData.MAX_PER_BOOK) return "El libro está lleno.";
        c.time = System.currentTimeMillis();
        l.add(c);
        if (book == BookData.NOTICES) announce(s, c, "[Aviso] ", 0xFFAA00);
        changed(s);
        return null;
    }

    /** Atajo para comandos: aviso rapido solo con texto. */
    public static boolean add(MinecraftServer s, int book, Entry e) {
        return saveEntry(s, book, e) == null;
    }

    /** Muestra la entrada en el chat y como toast a todos los jugadores, segun su configuracion. */
    private static void announce(MinecraftServer s, Entry c, String prefix, int fallbackColor) {
        int accent = c.accent(fallbackColor);
        if (c.chat) {
            MutableComponent line = Component.literal(prefix).setStyle(Style.EMPTY.withColor(accent).withBold(true));
            line.append(TextFmt.parse(c.title));
            s.getPlayerList().broadcastSystemMessage(line, false);
            if (!c.desc.isEmpty()) s.getPlayerList().broadcastSystemMessage(TextFmt.parse(c.desc).withStyle(ChatFormatting.GRAY), false);
        }
        boolean silent = c.sound.equals("none");
        if (c.toast || !silent) {
            String body = c.base.equals("normal") || !c.desc.isEmpty() ? c.desc : "";
            Net.toastAll(s, new ToastPacket(c.title, body, c.icon, accent, c.sound, c.toast));
        }
    }

    /**
     * "Aplicar" en Cambios de dificultad: SOLO anuncia el texto y lo marca como actual en el libro.
     * NUNCA cambia la dificultad real del servidor ni del mundo.
     */
    public static boolean applyDifficulty(MinecraftServer s, int idx) {
        List<Entry> l = BookData.server().difficulties;
        if (idx < 0 || idx >= l.size()) return false;
        Entry d = l.get(idx);
        BookData.server().currentDifficulty = d.id;
        if (d.chat) {
            MutableComponent line = Component.literal("[Dificultad] ").setStyle(Style.EMPTY.withColor(d.levelColor()).withBold(true));
            line.append(TextFmt.parse(d.title));
            line.append(Component.literal("  (" + d.levelLabel() + ")").withStyle(ChatFormatting.GRAY));
            s.getPlayerList().broadcastSystemMessage(line, false);
            if (!d.desc.isEmpty()) s.getPlayerList().broadcastSystemMessage(TextFmt.parse(d.desc).withStyle(ChatFormatting.GRAY), false);
        }
        if (d.toast || !d.sound.equals("none")) {
            Net.toastAll(s, new ToastPacket(d.title, d.levelLabel() + (d.desc.isEmpty() ? "" : " - " + d.desc), d.icon, d.accent(d.levelColor()), d.sound, d.toast));
        }
        changed(s);
        return true;
    }

    /** Reenvia un aviso del libro (chat + toast) a todos. */
    public static boolean resendNotice(MinecraftServer s, int idx) {
        List<Entry> l = BookData.server().notices;
        if (idx < 0 || idx >= l.size()) return false;
        announce(s, l.get(idx), "[Aviso] ", 0xFFAA00);
        return true;
    }

    public static boolean apply(MinecraftServer s, int book, int idx) {
        if (book == BookData.DIFFICULTY) return applyDifficulty(s, idx);
        if (book == BookData.NOTICES) return resendNotice(s, idx);
        return false;
    }

    public static boolean remove(MinecraftServer s, int book, int idx) {
        if (book < 0 || book > 2) return false;
        List<Entry> l = BookData.server().list(book);
        if (idx < 0 || idx >= l.size()) return false;
        l.remove(idx);
        changed(s);
        return true;
    }

    // ============================================================ crafteos

    public static String addCraft(MinecraftServer s, String text) {
        ResourceLocation rl = ResourceLocation.tryParse(Entry.idOf(text).toLowerCase(Locale.ROOT));
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return "Ese item no existe.";
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        if (item == null || item == Items.AIR) return "Ese item no existe.";
        List<Entry> l = BookData.server().crafts;
        if (l.size() >= BookData.MAX_PER_BOOK) return "El libro de crafteos está lleno.";
        Entry c = recipeEntry(s, item);
        if (c == null) return "No hay receta de crafteo para ese item.";
        l.add(c);
        changed(s);
        return null;
    }

    public static void seedCrafts(MinecraftServer s) {
        for (Item it : new Item[]{Items.TORCH, Items.CAKE}) {
            Entry c = recipeEntry(s, it);
            if (c != null) BookData.server().crafts.add(c);
        }
    }

    private static Entry recipeEntry(MinecraftServer s, Item item) {
        for (CraftingRecipe r : s.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack out = r.getResultItem(s.registryAccess());
            if (out.isEmpty() || out.getItem() != item) continue;
            Entry c = new Entry();
            c.id = Entry.newId();
            c.desc = "Mesa de crafteo";
            c.result = key(item) + "*" + out.getCount();
            c.time = System.currentTimeMillis();
            String[] grid = new String[9];
            Arrays.fill(grid, "");
            List<Ingredient> ings = r.getIngredients();
            if (r instanceof ShapedRecipe sr && sr.getWidth() <= 3 && sr.getHeight() <= 3) {
                for (int y = 0; y < sr.getHeight(); y++) {
                    for (int x = 0; x < sr.getWidth(); x++) {
                        int k = y * sr.getWidth() + x;
                        if (k < ings.size()) grid[y * 3 + x] = first(ings.get(k));
                    }
                }
            } else {
                for (int k = 0; k < Math.min(9, ings.size()); k++) grid[k] = first(ings.get(k));
            }
            c.grid = Arrays.asList(grid);
            c.fix();
            return c;
        }
        return null;
    }

    private static String first(Ingredient ing) {
        ItemStack[] items = ing.getItems();
        return items.length == 0 ? "" : key(items[0].getItem());
    }

    private static String key(Item item) {
        ResourceLocation k = ForgeRegistries.ITEMS.getKey(item);
        return k == null ? "" : k.toString();
    }

    // ============================================================ misiones

    /** Valida y normaliza una lista "id*n". Para entities=true valida contra mobs, si no contra items. Junta repetidos. */
    private static List<String> cleanList(List<String> in, boolean entities, int max, int maxCount) {
        Map<String, Integer> merged = new LinkedHashMap<>();
        if (in != null) {
            for (String raw : in) {
                String id = Entry.idOf(raw).toLowerCase(Locale.ROOT);
                ResourceLocation rl = ResourceLocation.tryParse(id);
                if (rl == null) continue;
                if (entities) {
                    if (!ForgeRegistries.ENTITY_TYPES.containsKey(rl)) continue;
                } else if (validItem(id).isEmpty()) {
                    continue;
                }
                int n = Math.min(maxCount, Quest.countOf(raw));
                merged.merge(rl.toString(), n, (a, b) -> Math.min(maxCount, a + b));
            }
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : merged.entrySet()) {
            if (out.size() >= max) break;
            out.add(e.getKey() + "*" + e.getValue());
        }
        return out;
    }

    public static String saveQuest(MinecraftServer s, Quest in) {
        BookData d = BookData.server();
        Quest q = new Quest();
        q.id = in.id == null || in.id.isBlank() ? Quest.newId() : clip(in.id, 24);
        if (d.chapter(in.chapter) != null) q.chapter = in.chapter;
        else if (!d.chapters.isEmpty()) q.chapter = d.chapters.get(0).id;
        else return "Crea un capítulo primero.";
        q.title = clip(in.title, 80);
        if (q.title.isBlank()) return "Escribe un título para la misión.";
        q.desc = clip(in.desc, 400);
        q.type = Quest.OBTAIN.equals(in.type) ? Quest.OBTAIN : Quest.CRAFT.equals(in.type) ? Quest.CRAFT : Quest.KILL;
        q.icon = validItem(in.icon);
        q.targets = cleanList(in.targets, q.type.equals(Quest.KILL), Quest.MAX_TARGETS, Quest.MAX_COUNT);
        if (q.targets.isEmpty()) return "Agrega al menos un objetivo válido.";
        q.rewards = cleanList(in.rewards, false, Quest.MAX_REWARDS, 64 * 36);
        q.xp = Math.max(0, Math.min(1_000_000, in.xp));
        q.consume = in.consume && q.type.equals(Quest.OBTAIN);
        q.hidden = in.hidden;

        // requisito: debe existir, ser otra mision y no formar un ciclo
        q.parent = "";
        Quest p = d.quest(in.parent);
        if (p != null && !p.id.equals(q.id)) {
            boolean cycle = false;
            Quest walk = p;
            for (int guard = 0; walk != null && guard < 500; guard++) {
                if (walk.id.equals(q.id)) {
                    cycle = true;
                    break;
                }
                walk = d.quest(walk.parent);
            }
            if (!cycle) q.parent = p.id;
        }
        q.fix();

        for (int i = 0; i < d.quests.size(); i++) {
            if (d.quests.get(i).id.equals(q.id)) {
                d.quests.set(i, q);
                changed(s);
                return null;
            }
        }
        if (d.quests.size() >= BookData.MAX_QUESTS) return "Se alcanzó el máximo de misiones.";
        d.quests.add(q);
        changed(s);
        return null;
    }

    public static boolean deleteQuest(MinecraftServer s, String id) {
        BookData d = BookData.server();
        Quest q = d.quest(id);
        if (q == null) return false;
        d.quests.remove(q);
        for (Quest o : d.quests) if (q.id.equals(o.parent)) o.parent = q.parent;
        changed(s);
        return true;
    }

    public static String saveChapter(MinecraftServer s, Chapter in) {
        BookData d = BookData.server();
        Chapter c = new Chapter();
        c.id = in.id == null || in.id.isBlank() ? Chapter.newId() : clip(in.id, 24);
        c.name = clip(in.name, 40);
        if (c.name.isBlank()) return "Escribe un nombre para el capítulo.";
        String ic = validItem(in.icon);
        c.icon = ic.isEmpty() ? "minecraft:book" : ic;
        String col = hex(in.color);
        c.color = col.isEmpty() ? "FFC66B" : col;
        c.fix();
        for (int i = 0; i < d.chapters.size(); i++) {
            if (d.chapters.get(i).id.equals(c.id)) {
                d.chapters.set(i, c);
                changed(s);
                return null;
            }
        }
        if (d.chapters.size() >= BookData.MAX_CHAPTERS) return "Se alcanzó el máximo de capítulos.";
        d.chapters.add(c);
        changed(s);
        return null;
    }

    /** Borra el capitulo y todas sus misiones. */
    public static boolean deleteChapter(MinecraftServer s, String id) {
        BookData d = BookData.server();
        Chapter c = d.chapter(id);
        if (c == null) return false;
        d.chapters.remove(c);
        d.quests.removeIf(q -> q.chapter.equals(id));
        for (Quest q : d.quests) if (d.quest(q.parent) == null) q.parent = "";
        changed(s);
        return true;
    }
}
