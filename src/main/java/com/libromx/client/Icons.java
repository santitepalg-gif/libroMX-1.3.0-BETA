package com.libromx.client;

import com.libromx.data.Quest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

public final class Icons {
    private Icons() {
    }

    /** Item por id. null si el id esta vacio; barrera si el id no existe. */
    public static ItemStack stack(String id, int count) {
        if (id == null || id.isBlank()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id.trim().toLowerCase(Locale.ROOT));
        Item it = rl == null ? null : ForgeRegistries.ITEMS.getValue(rl);
        if (it == null || it == Items.AIR) return new ItemStack(Items.BARRIER);
        return new ItemStack(it, Math.max(1, Math.min(count, 64)));
    }

    public static EntityType<?> entity(String id) {
        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id.trim().toLowerCase(Locale.ROOT));
        return rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : null;
    }

    /** Huevo del mob (o una etiqueta si ese mob no tiene huevo). */
    public static ItemStack egg(String entityId) {
        EntityType<?> t = entity(entityId);
        SpawnEggItem egg = t == null ? null : SpawnEggItem.byId(t);
        return egg == null ? new ItemStack(Items.NAME_TAG) : new ItemStack(egg);
    }

    /** Icono de un objetivo segun el tipo de mision. */
    public static ItemStack target(String type, String id) {
        return Quest.KILL.equals(type) ? egg(id) : stack(id, 1);
    }

    public static Component targetName(String type, String id) {
        if (Quest.KILL.equals(type)) {
            EntityType<?> t = entity(id);
            return t == null ? Component.literal(id) : t.getDescription();
        }
        ItemStack s = stack(id, 1);
        return s == null ? Component.literal(id) : s.getHoverName();
    }

    /** Icono de una mision: el elegido o el primer objetivo. */
    public static ItemStack quest(Quest q) {
        String ic = q.icon;
        if (ic != null && !ic.isBlank()) return stack(ic, 1);
        if (!q.targets.isEmpty()) return target(q.type, q.targetId(0));
        return new ItemStack(Items.BOOK);
    }

    public static List<String> listItems() {
        List<String> r = new ArrayList<>();
        for (ResourceLocation k : ForgeRegistries.ITEMS.getKeys()) {
            Item it = ForgeRegistries.ITEMS.getValue(k);
            if (it != null && it != Items.AIR) r.add(k.toString());
        }
        r.sort(String::compareTo);
        return r;
    }

    /** Mobs: los que tienen huevo + algunos jefes/golems sin huevo. */
    public static List<String> listMobs() {
        List<String> r = new ArrayList<>();
        for (ResourceLocation k : ForgeRegistries.ENTITY_TYPES.getKeys()) {
            EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(k);
            if (t == null) continue;
            boolean extra = t == EntityType.WITHER || t == EntityType.ENDER_DRAGON || t == EntityType.IRON_GOLEM || t == EntityType.SNOW_GOLEM;
            if (extra || SpawnEggItem.byId(t) != null) r.add(k.toString());
        }
        r.sort(String::compareTo);
        return r;
    }
}
