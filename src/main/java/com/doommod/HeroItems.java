package com.doommod;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Erzeugt und erkennt die Helden-Ausrüstung (Markierung über PersistentDataContainer).
 * Mit dem Resource Pack bekommt jedes Item über das Item-Modell "doomheroes:&lt;held&gt;" sein eigenes Aussehen.
 */
final class HeroItems {
    private static NamespacedKey key;
    private static JavaPlugin plugin;

    private HeroItems() {}

    static void init(JavaPlugin p) {
        plugin = p;
        key = new NamespacedKey(p, "hero_item");
    }

    /** Echtes Ausrüstungs-Item (markiert, kann nicht gedroppt werden). */
    static ItemStack create(Hero hero) {
        return build(hero, true);
    }

    /** Nur zur Anzeige (z. B. im Menü), ohne Markierung. */
    static ItemStack visual(Hero hero) {
        return build(hero, false);
    }

    private static ItemStack build(Hero hero, boolean marked) {
        ItemStack stack = new ItemStack(hero.tool);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Txt.c(hero.toolName, hero.color, true));
        List<Component> lore = new ArrayList<>();
        lore.add(Txt.c("F  ▸  " + hero.ability1, "#BFEFFF", false));
        lore.add(Txt.c("Shift + F  ▸  " + hero.ability2, "#BFEFFF", false));
        lore.add(Component.empty());
        lore.add(Txt.c("Ausrüstung: " + hero.displayName, hero.color, false));
        meta.lore(lore);
        meta.setUnbreakable(true);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
        meta.setItemModel(new NamespacedKey("doomheroes", hero.id));
        if (marked) {
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, hero.id);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    /** Welchem Helden gehört dieses Item? (leer = kein Helden-Item) */
    static Optional<Hero> heroOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return Optional.empty();
        }
        String id = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return Hero.byId(id);
    }

    static boolean isHeroItem(ItemStack stack) {
        return heroOf(stack).isPresent();
    }

    static boolean hasAny(Player p) {
        for (ItemStack stack : p.getInventory().getContents()) {
            if (isHeroItem(stack)) {
                return true;
            }
        }
        return false;
    }

    static void clearAll(Player p) {
        PlayerInventory inv = p.getInventory();
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isHeroItem(contents[i])) {
                inv.setItem(i, null);
            }
        }
        if (isHeroItem(p.getItemOnCursor())) {
            p.setItemOnCursor(null);
        }
    }

    static void give(Player p, Hero hero) {
        if (!plugin.getConfig().getBoolean("items.give", true)) {
            return;
        }
        var leftover = p.getInventory().addItem(create(hero));
        for (ItemStack rest : leftover.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rest);
        }
    }
}
