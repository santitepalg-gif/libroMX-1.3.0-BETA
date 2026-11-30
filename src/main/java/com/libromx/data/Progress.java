package com.libromx.data;

import com.google.gson.Gson;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Progreso de misiones de UN jugador. Se guarda por UUID en libromx_progress.json (dentro del mundo). */
public class Progress {
    private static final Gson GSON = new Gson();

    /** questId -> avance de cada objetivo (mismo orden que Quest.targets). */
    public Map<String, int[]> counts = new HashMap<>();
    /** Misiones completadas (listas para reclamar o ya reclamadas). */
    public Set<String> done = new LinkedHashSet<>();
    /** Misiones con recompensa ya reclamada. */
    public Set<String> claimed = new LinkedHashSet<>();

    /** Devuelve el arreglo de avance, ajustandolo si la mision cambio de cantidad de objetivos. */
    public int[] counts(Quest q) {
        int[] c = counts.get(q.id);
        int n = q.targets.size();
        if (c == null || c.length != n) {
            int[] nc = new int[n];
            if (c != null) System.arraycopy(c, 0, nc, 0, Math.min(c.length, n));
            counts.put(q.id, nc);
            c = nc;
        }
        return c;
    }

    public int[] peek(Quest q) {
        int[] c = counts.get(q.id);
        int n = q.targets.size();
        if (c != null && c.length == n) return c;
        int[] nc = new int[n];
        if (c != null) System.arraycopy(c, 0, nc, 0, Math.min(c.length, n));
        return nc;
    }

    public void fixNulls() {
        if (counts == null) counts = new HashMap<>();
        if (done == null) done = new LinkedHashSet<>();
        if (claimed == null) claimed = new LinkedHashSet<>();
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static Progress fromJson(String json) {
        try {
            Progress p = GSON.fromJson(json, Progress.class);
            if (p == null) p = new Progress();
            p.fixNulls();
            return p;
        } catch (Exception e) {
            return new Progress();
        }
    }
}
