package com.libromx.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.libromx.LibroMX;
import com.libromx.server.Actions;
import com.libromx.util.Json;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Contenido de todos los libros. Vive en el servidor (libromx.json en la carpeta del mundo) y se sincroniza a los clientes. */
public class BookData {
    public static final int CRAFTS = 0;
    public static final int NOTICES = 1;
    public static final int DIFFICULTY = 2;
    public static final int QUESTS = 3;
    public static final int MAX_PER_BOOK = 60;
    public static final int MAX_CHAPTERS = 30;
    public static final int MAX_QUESTS = 300;
    public static final Gson FILE_GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Gson NET_GSON = new Gson();

    public List<Entry> crafts = new ArrayList<>();
    public List<Entry> notices = new ArrayList<>();
    public List<Entry> difficulties = new ArrayList<>();
    public List<Chapter> chapters = new ArrayList<>();
    public List<Quest> quests = new ArrayList<>();
    /** Marca del "nivel actual" mostrado en el libro (SOLO TEXTO, no cambia la dificultad del mundo). */
    public String currentDifficulty = "";
    public boolean questsSeeded = false;

    private static BookData server = new BookData();

    public static BookData server() {
        return server;
    }

    public List<Entry> list(int book) {
        return book == CRAFTS ? crafts : (book == NOTICES ? notices : difficulties);
    }

    public Quest quest(String id) {
        if (id == null) return null;
        for (Quest q : quests) if (q.id.equals(id)) return q;
        return null;
    }

    public Chapter chapter(String id) {
        if (id == null) return null;
        for (Chapter c : chapters) if (c.id.equals(id)) return c;
        return null;
    }

    public List<Quest> inChapter(String chapterId) {
        List<Quest> r = new ArrayList<>();
        for (Quest q : quests) if (q.chapter.equals(chapterId)) r.add(q);
        return r;
    }

    public String toJson() {
        return NET_GSON.toJson(this);
    }

    public static BookData fromJson(String json) {
        try {
            BookData d = NET_GSON.fromJson(json, BookData.class);
            if (d == null) d = new BookData();
            d.fixNulls();
            return d;
        } catch (Exception e) {
            return new BookData();
        }
    }

    private void fixNulls() {
        if (crafts == null) crafts = new ArrayList<>();
        if (notices == null) notices = new ArrayList<>();
        if (difficulties == null) difficulties = new ArrayList<>();
        if (chapters == null) chapters = new ArrayList<>();
        if (quests == null) quests = new ArrayList<>();
        if (currentDifficulty == null) currentDifficulty = "";
        for (int b = 0; b < 3; b++) {
            list(b).removeIf(ex -> ex == null);
            for (Entry e : list(b)) e.fix();
        }
        chapters.removeIf(c -> c == null);
        quests.removeIf(q -> q == null);
        for (Chapter c : chapters) c.fix();
        for (Quest q : quests) q.fix();
    }

    // ------------------------------------------------------------------ archivos

    public static Path path(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("libromx.json");
    }

    public static void load(MinecraftServer s) {
        Path p = path(s);
        try {
            if (Files.exists(p)) {
                server = fromJson(Files.readString(p));
                if (!server.questsSeeded && server.chapters.isEmpty() && server.quests.isEmpty()) {
                    seedQuests(server);
                    save(s);
                }
            } else {
                server = defaults(s);
                save(s);
            }
        } catch (Exception e) {
            LibroMX.LOGGER.error("No se pudo leer libromx.json", e);
            server = defaults(s);
        }
    }

    public static void save(MinecraftServer s) {
        try {
            Json.writeAtomic(path(s), FILE_GSON.toJson(server));
        } catch (Exception e) {
            LibroMX.LOGGER.error("No se pudo guardar libromx.json", e);
        }
    }

    private static BookData defaults(MinecraftServer s) {
        BookData d = new BookData();

        Entry n1 = new Entry();
        n1.title = "&b&lBienvenido, raza!";
        n1.desc = "Abre los libros con la tecla G. Ahí están las misiones. :estrella:";
        n1.icon = "minecraft:bell";
        n1.color = "55FFFF";
        Entry n2 = new Entry();
        n2.title = "&e&lLotería esta noche";
        n2.desc = "A las 8 pm en la plaza. &dHabrá premios :chile:";
        n2.icon = "minecraft:cake";
        n2.color = "FFD34E";
        n2.sound = "pling";

        // Cambios de dificultad: SOLO TEXTO.
        Entry easy = new Entry();
        easy.title = "&aFácil: Domingo en Coyoacán";
        easy.desc = "Mobs tranquilos y comida de sobra.";
        easy.base = "easy";
        easy.icon = "minecraft:wheat";
        Entry normal = new Entry();
        normal.title = "&6Normal: Tianguis con prisa";
        normal.desc = "El reto de siempre.";
        normal.base = "normal";
        normal.icon = "minecraft:iron_sword";
        Entry hard = new Entry();
        hard.title = "&c&lPesadilla: Noche de Chupacabras";
        hard.desc = "Mobs más fuertes. :calavera:";
        hard.base = "hard";
        hard.icon = "minecraft:skeleton_skull";

        for (Entry e : new Entry[]{n1, n2, easy, normal, hard}) {
            e.fix();
            e.time = System.currentTimeMillis();
        }
        d.notices.add(n1);
        d.notices.add(n2);
        d.difficulties.add(easy);
        d.difficulties.add(normal);
        d.difficulties.add(hard);
        d.currentDifficulty = normal.id;
        server = d;
        Actions.seedCrafts(s);
        seedQuests(d);
        return d;
    }

    /** Capitulo de ejemplo para que el panel no arranque vacio. */
    public static void seedQuests(BookData d) {
        Chapter c = new Chapter();
        c.name = "&eIntroducción";
        c.icon = "minecraft:book";
        c.color = "FFC66B";
        c.fix();
        d.chapters.add(c);

        Quest a = quest(c, "&aPrimeros pasos", "Junta madera para empezar tu aventura. &7(Obtener)", Quest.OBTAIN,
            "minecraft:oak_log*8", "minecraft:bread*5", 10, "");
        Quest b = quest(c, "&6Mesa de trabajo", "Craftea una mesa de crafteo.", Quest.CRAFT,
            "minecraft:crafting_table*1", "minecraft:torch*16", 15, a.id);
        Quest k = quest(c, "&cCazador de zombis", "Elimina zombis que salgan de noche. :calavera:", Quest.KILL,
            "minecraft:zombie*5", "minecraft:iron_ingot*3", 30, b.id);
        Quest m = quest(c, "&dMicho de la raza", "Craftea una cama para saltarte la noche.", Quest.CRAFT,
            "minecraft:white_bed*1", "minecraft:cake*1", 20, b.id);
        k.icon = "minecraft:iron_sword";
        d.quests.add(a);
        d.quests.add(b);
        d.quests.add(k);
        d.quests.add(m);
        d.questsSeeded = true;
    }

    private static Quest quest(Chapter c, String title, String desc, String type, String target, String reward, int xp, String parent) {
        Quest q = new Quest();
        q.chapter = c.id;
        q.title = title;
        q.desc = desc;
        q.type = type;
        q.targets.add(target);
        q.rewards.add(reward);
        q.xp = xp;
        q.parent = parent;
        q.fix();
        return q;
    }
}
