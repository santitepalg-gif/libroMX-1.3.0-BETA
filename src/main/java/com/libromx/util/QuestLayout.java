package com.libromx.util;

import com.libromx.data.Quest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Acomoda las misiones de un capitulo como un arbol: la fila (y) es la profundidad
 * y la columna (x) se reparte para que cada padre quede centrado sobre sus hijas.
 */
public final class QuestLayout {
    private QuestLayout() {
    }

    /** id -> {x, y} en unidades de nodo. */
    public static Map<String, float[]> compute(List<Quest> qs) {
        Map<String, Quest> byId = new LinkedHashMap<>();
        for (Quest q : qs) byId.put(q.id, q);
        Map<String, List<Quest>> kids = new HashMap<>();
        List<Quest> roots = new ArrayList<>();
        for (Quest q : qs) {
            if (!q.parent.isEmpty() && byId.containsKey(q.parent) && !q.parent.equals(q.id)) {
                kids.computeIfAbsent(q.parent, k -> new ArrayList<>()).add(q);
            } else {
                roots.add(q);
            }
        }
        Map<String, float[]> pos = new HashMap<>();
        float[] nextX = {0};
        Set<String> seen = new HashSet<>();
        for (Quest r : roots) place(r, 0, kids, pos, nextX, seen);
        for (Quest q : qs) if (!seen.contains(q.id)) place(q, 0, kids, pos, nextX, seen); // por si hay ciclos
        return pos;
    }

    private static void place(Quest q, int depth, Map<String, List<Quest>> kids, Map<String, float[]> pos, float[] nextX, Set<String> seen) {
        if (!seen.add(q.id)) return;
        List<Quest> ch = kids.getOrDefault(q.id, List.of());
        float first = 0, last = 0;
        boolean any = false;
        for (Quest c : ch) {
            place(c, depth + 1, kids, pos, nextX, seen);
            float[] p = pos.get(c.id);
            if (p == null) continue;
            if (!any) {
                first = p[0];
                any = true;
            }
            last = p[0];
        }
        float x = any ? (first + last) / 2.0F : nextX[0]++;
        pos.put(q.id, new float[]{x, depth});
    }
}
