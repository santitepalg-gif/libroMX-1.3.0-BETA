package com.libromx.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entrada generica de los libros de Crafteos, Notificaciones y Cambios de dificultad.
 * Compatible con los libromx.json de versiones anteriores (los campos nuevos tienen valor por defecto).
 */
public class Entry {
    public static final String[] LEVELS = {"peaceful", "easy", "normal", "hard", "custom"};
    public static final String[] LEVEL_LABEL = {"Pacífico", "Fácil", "Normal", "Difícil", "Personalizado"};
    public static final int[] LEVEL_COLOR = {0x7FDBFF, 0x66FF66, 0xFFD34E, 0xFF5555, 0xD88BFF};

    public String id = "";
    public String title = "";
    public String desc = "";
    /** Solo Cambios de dificultad: nivel mostrado (TEXTO, no cambia la dificultad real del mundo). */
    public String base = "normal";
    /** Solo Cambios de dificultad: etiqueta propia cuando base = custom. */
    public String label = "";
    public String result = "";
    public List<String> grid = new ArrayList<>();

    // --- personalizacion (v1.4) ---
    /** Item usado como icono (ej. minecraft:bell). Vacio = sin icono. */
    public String icon = "";
    /** Color de acento en hex sin '#', ej. FFAA00. Vacio = automatico. */
    public String color = "";
    /** none, chime, bell, pling, levelup, orb, complete */
    public String sound = "chime";
    public boolean toast = true;
    public boolean chat = true;
    /** Milisegundos desde epoch en que se creo. 0 = desconocido. */
    public long time = 0L;

    public static String newId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public void fix() {
        if (id == null || id.isBlank()) id = newId();
        if (title == null) title = "";
        if (desc == null) desc = "";
        if (base == null) base = "normal";
        if (label == null) label = "";
        if (result == null) result = "";
        if (icon == null) icon = "";
        if (color == null) color = "";
        if (sound == null) sound = "chime";
        if (grid == null) grid = new ArrayList<>();
        List<String> g = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            String s = i < grid.size() ? grid.get(i) : "";
            g.add(s == null ? "" : s);
        }
        grid = g;
    }

    public int levelIndex() {
        for (int i = 0; i < LEVELS.length; i++) if (LEVELS[i].equals(base)) return i;
        return 2;
    }

    public String levelLabel() {
        int i = levelIndex();
        if (i == 4) return label.isBlank() ? "Especial" : label;
        return LEVEL_LABEL[i];
    }

    public int levelColor() {
        return LEVEL_COLOR[levelIndex()];
    }

    /** Color de acento RGB (sin alfa). */
    public int accent(int fallback) {
        return hex(color, fallback);
    }

    public static int hex(String s, int fallback) {
        if (s == null) return fallback;
        String t = s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (t.length() != 6) return fallback;
        try {
            return Integer.parseInt(t, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static String idOf(String s) {
        if (s == null) return "";
        int i = s.indexOf('*');
        return (i < 0 ? s : s.substring(0, i)).trim();
    }

    public static int countOf(String s) {
        if (s == null) return 1;
        int i = s.indexOf('*');
        if (i < 0) return 1;
        try {
            return Math.max(1, Math.min(64, Integer.parseInt(s.substring(i + 1).trim())));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
