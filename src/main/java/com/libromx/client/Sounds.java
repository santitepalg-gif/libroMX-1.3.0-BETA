package com.libromx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Sonidos elegibles para los avisos. */
public final class Sounds {
    public static final String[] KEYS = {"none", "chime", "bell", "pling", "levelup", "orb", "complete"};
    public static final String[] LABELS = {"Silencio", "Cristal", "Campana", "Tintineo", "Nivel", "Orbe", "Logro"};

    private Sounds() {
    }

    public static SoundEvent get(String key) {
        if (key == null) return null;
        return switch (key) {
            case "chime" -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case "bell" -> SoundEvents.BELL_BLOCK;
            case "pling" -> SoundEvents.UI_TOAST_IN;
            case "levelup" -> SoundEvents.PLAYER_LEVELUP;
            case "orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "complete" -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
            default -> null;
        };
    }

    public static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return 1;
    }

    /** Reproduce respetando la opcion de sonido del jugador. */
    public static void play(String key, float pitch) {
        SoundEvent ev = get(key);
        if (ev == null || !ClientConfig.SOUNDS.get()) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch));
    }

    /** Vista previa ignorando la opcion (para los botones de prueba). */
    public static void preview(String key) {
        SoundEvent ev = get(key);
        if (ev != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, 1.0F));
    }
}
