package com.libromx.util;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;

/**
 * Convierte texto con codigos "&" (&a, &l, &#FF8800...) y emojis (:corazon:) a Component.
 * Tambien entiende "\n" escrito literalmente como salto de linea (se usa en descripciones).
 */
public final class TextFmt {
    public static final ResourceLocation EMOJI_FONT = new ResourceLocation("libromx", "emoji");
    public static final Map<String, Character> EMOJI = new LinkedHashMap<>();

    static {
        EMOJI.put("corazon", '');
        EMOJI.put("estrella", '');
        EMOJI.put("calavera", '');
        EMOJI.put("diamante", '');
        EMOJI.put("chile", '');
        EMOJI.put("cempasuchil", '');
    }

    private TextFmt() {
    }

    private static Component glyph(String name) {
        Character c = EMOJI.get(name);
        return c == null ? Component.empty() : Component.literal(String.valueOf(c)).setStyle(Style.EMPTY.withFont(EMOJI_FONT));
    }

    private static boolean isHex6(String s, int from) {
        if (from + 6 > s.length()) return false;
        for (int k = from; k < from + 6; k++) {
            if (Character.digit(s.charAt(k), 16) < 0) return false;
        }
        return true;
    }

    public static MutableComponent parse(String s) {
        MutableComponent root = Component.empty();
        if (s == null) return root;
        StringBuilder buf = new StringBuilder();
        Style style = Style.EMPTY;
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length()) {
                char n = s.charAt(i + 1);
                if (n == '#' && isHex6(s, i + 2)) {
                    flush(root, buf, style);
                    style = style.withColor(TextColor.fromRgb(Integer.parseInt(s.substring(i + 2, i + 8), 16)));
                    i += 8;
                    continue;
                }
                ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(n));
                if (f != null) {
                    flush(root, buf, style);
                    style = style.applyFormat(f);
                    i += 2;
                    continue;
                }
            }
            if (c == ':') {
                int j = s.indexOf(':', i + 1);
                if (j > i + 1) {
                    String name = s.substring(i + 1, j);
                    if (EMOJI.containsKey(name)) {
                        flush(root, buf, style);
                        root.append(glyph(name));
                        i = j + 1;
                        continue;
                    }
                }
            }
            if (c == '\\' && i + 1 < s.length() && s.charAt(i + 1) == 'n') {
                buf.append('\n');
                i += 2;
                continue;
            }
            buf.append(c);
            i++;
        }
        flush(root, buf, style);
        return root;
    }

    private static void flush(MutableComponent root, StringBuilder buf, Style style) {
        if (buf.length() > 0) {
            root.append(Component.literal(buf.toString()).setStyle(style));
            buf.setLength(0);
        }
    }

    /** Texto sin codigos de color ni emojis. */
    public static String strip(String s) {
        if (s == null) return "";
        String r = s.replaceAll("&#[0-9a-fA-F]{6}", "").replaceAll("&[0-9a-fk-orA-FK-OR]", "");
        for (String k : EMOJI.keySet()) r = r.replace(":" + k + ":", "");
        return r.replace("\\n", " ").trim();
    }

    /** Parte la descripcion en parrafos usando \n. */
    public static String[] paragraphs(String s) {
        if (s == null || s.isEmpty()) return new String[0];
        return s.split("\\\\n");
    }
}
