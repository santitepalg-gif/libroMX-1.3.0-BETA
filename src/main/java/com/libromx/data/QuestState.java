package com.libromx.data;

/** Estado de una mision para un jugador. Se calcula igual en cliente y servidor. */
public enum QuestState {
    LOCKED, ACTIVE, READY, CLAIMED;

    public static boolean unlocked(Quest q, Progress p, BookData d) {
        if (q.parent == null || q.parent.isEmpty()) return true;
        Quest parent = d.quest(q.parent);
        if (parent == null) return true; // padre borrado: no bloquea
        return p.claimed.contains(q.parent);
    }

    public static QuestState of(Quest q, Progress p, BookData d) {
        if (p.claimed.contains(q.id)) return CLAIMED;
        if (!unlocked(q, p, d)) return LOCKED;
        if (p.done.contains(q.id)) return READY;
        return ACTIVE;
    }

    /** {avance, total} sumando todos los objetivos (avance limitado al total de cada uno). */
    public static int[] totals(Quest q, Progress p) {
        int[] c = p.peek(q);
        int have = 0, need = 0;
        for (int i = 0; i < q.targets.size(); i++) {
            int n = q.need(i);
            need += n;
            have += Math.min(n, c[i]);
        }
        return new int[]{have, need};
    }
}
