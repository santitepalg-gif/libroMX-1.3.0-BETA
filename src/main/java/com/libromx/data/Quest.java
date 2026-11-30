package com.libromx.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Una mision. Los objetivos y recompensas se guardan como "namespace:id*cantidad".
 * El tipo decide como se cuenta el progreso:
 * kill = matar mobs, obtain = tener items en el inventario, craft = craftear items.
 */
public class Quest {
    public static final String KILL = "kill";
    public static final String OBTAIN = "obtain";
    public static final String CRAFT = "craft";
    public static final int MAX_TARGETS = 27;
    public static final int MAX_REWARDS = 18;
    public static final int MAX_COUNT = 100000;

    public String id = "";
    public String chapter = "";
    public String title = "";
    public String desc = "";
    /** Item de icono; vacio = usa el primer objetivo. */
    public String icon = "";
    public String type = KILL;
    public List<String> targets = new ArrayList<>();
    public List<String> rewards = new ArrayList<>();
    /** Puntos de experiencia que se entregan al reclamar. */
    public int xp = 0;
    /** Solo obtain: al reclamar se quitan los items del inventario. */
    public boolean consume = false;
    /** Id de la mision que hay que reclamar antes. Vacio = disponible desde el inicio. */
    public String parent = "";
    /** Si es true, no se ve en el mapa hasta que se desbloquea. */
    public boolean hidden = false;

    public static String newId() {
        return "q" + UUID.randomUUID().toString().substring(0, 7);
    }

    public void fix() {
        if (id == null || id.isBlank()) id = newId();
        if (chapter == null) chapter = "";
        if (title == null) title = "";
        if (desc == null) desc = "";
        if (icon == null) icon = "";
        if (type == null || !(type.equals(KILL) || type.equals(OBTAIN) || type.equals(CRAFT))) type = KILL;
        if (targets == null) targets = new ArrayList<>();
        if (rewards == null) rewards = new ArrayList<>();
        if (parent == null) parent = "";
        targets.removeIf(s -> s == null || s.isBlank());
        rewards.removeIf(s -> s == null || s.isBlank());
        if (xp < 0) xp = 0;
    }

    public static int countOf(String s) {
        if (s == null) return 1;
        int i = s.indexOf('*');
        if (i < 0) return 1;
        try {
            return Math.max(1, Math.min(MAX_COUNT, Integer.parseInt(s.substring(i + 1).trim())));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public int need(int i) {
        return countOf(targets.get(i));
    }

    public String targetId(int i) {
        return Entry.idOf(targets.get(i));
    }

    /** Icono efectivo: el elegido o, si no hay, el primer objetivo (como item). */
    public String iconId() {
        if (icon != null && !icon.isBlank()) return icon;
        if (!targets.isEmpty() && !type.equals(KILL)) return targetId(0);
        return "";
    }
}
