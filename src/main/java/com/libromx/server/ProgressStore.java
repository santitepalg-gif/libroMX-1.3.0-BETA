package com.libromx.server;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.libromx.LibroMX;
import com.libromx.data.Progress;
import com.libromx.util.Json;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Progreso de todos los jugadores del mundo. Funciona igual en servidor dedicado y en un mundo individual. */
public final class ProgressStore {
    private static final Gson GSON = new Gson();
    private static final Type TYPE = new TypeToken<Map<String, Progress>>() {
    }.getType();
    private static Map<UUID, Progress> all = new HashMap<>();
    private static boolean dirty = false;

    private ProgressStore() {
    }

    private static Path path(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("libromx_progress.json");
    }

    public static void load(MinecraftServer s) {
        all = new HashMap<>();
        dirty = false;
        Path p = path(s);
        try {
            if (Files.exists(p)) {
                Map<String, Progress> raw = GSON.fromJson(Files.readString(p), TYPE);
                if (raw != null) {
                    for (Map.Entry<String, Progress> e : raw.entrySet()) {
                        try {
                            Progress pr = e.getValue() == null ? new Progress() : e.getValue();
                            pr.fixNulls();
                            all.put(UUID.fromString(e.getKey()), pr);
                        } catch (IllegalArgumentException ignored) {
                            // uuid invalido: se ignora
                        }
                    }
                }
            }
        } catch (Exception e) {
            LibroMX.LOGGER.error("No se pudo leer libromx_progress.json", e);
        }
    }

    public static void save(MinecraftServer s) {
        if (!dirty) return;
        try {
            Map<String, Progress> raw = new HashMap<>();
            for (Map.Entry<UUID, Progress> e : all.entrySet()) raw.put(e.getKey().toString(), e.getValue());
            Json.writeAtomic(path(s), GSON.toJson(raw, TYPE));
            dirty = false;
        } catch (Exception e) {
            LibroMX.LOGGER.error("No se pudo guardar libromx_progress.json", e);
        }
    }

    public static Progress get(UUID id) {
        return all.computeIfAbsent(id, k -> new Progress());
    }

    public static void reset(UUID id) {
        all.put(id, new Progress());
        dirty = true;
    }

    public static void markDirty() {
        dirty = true;
    }
}
