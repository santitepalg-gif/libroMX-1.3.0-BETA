package com.libromx.data;

import java.util.UUID;

/** Capitulo de misiones (una pestana del panel). */
public class Chapter {
    public String id = "";
    public String name = "";
    /** Item usado como icono. */
    public String icon = "minecraft:book";
    /** Color de acento en hex sin '#'. */
    public String color = "FFC66B";

    public static String newId() {
        return "c" + UUID.randomUUID().toString().substring(0, 6);
    }

    public void fix() {
        if (id == null || id.isBlank()) id = newId();
        if (name == null) name = "";
        if (icon == null || icon.isBlank()) icon = "minecraft:book";
        if (color == null || color.length() != 6) color = "FFC66B";
    }

    public int rgb() {
        return Entry.hex(color, 0xFFC66B);
    }
}
