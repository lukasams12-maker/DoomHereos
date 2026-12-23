package com.doommod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Kisten-Menü im Tech-Stil: Heldenwahl (8 Helden) und Einstellungen. */
public final class Menu implements Listener {
    private static final int[] HERO_SLOTS = {10, 12, 14, 16, 28, 30, 32, 34};
    private static final int[] SETTING_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int MAIN_SIZE = 45;
    private static final int SLOT_OFF = 40;
    private static final int SLOT_BACK = 18;
    private static final int SLOT_ACTIVATE = 22;
    private static final int SLOT_ITEMS = 26;

    private enum Type { MAIN, SETTINGS }

    private static final class MenuHolder implements InventoryHolder {
        final Type type;
        final Hero hero;
        Inventory inventory;

        MenuHolder(Type type, Hero hero) {
            this.type = type;
            this.hero = hero;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final HeroManager manager;
    private final Map<UUID, HeroProfile> drafts = new HashMap<>();

    public Menu(HeroManager manager) {
        this.manager = manager;
    }

    // ------------------------------------------------------------ Aufbau

    private static ItemStack icon(Material material, Component name, List<Component> lore, boolean glint) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(name);
        if (lore != null) {
            meta.lore(lore);
        }
        if (glint) {
            meta.setEnchantmentGlintOverride(true);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    /** Helden-Symbol mit dem Aussehen aus dem Resource Pack. */
    private static ItemStack heroIcon(Hero hero, Component name, List<Component> lore) {
        ItemStack stack = HeroItems.visual(hero);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private static void frame(Inventory inv) {
        for (int i = 0; i < inv.getSize(); i++) {
            Material m = (i % 2 == 0) ? Material.CYAN_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE;
            inv.setItem(i, icon(m, Component.text(" "), null, false));
        }
    }

    public void openMain(Player p) {
        MenuHolder holder = new MenuHolder(Type.MAIN, null);
        Inventory inv = Bukkit.createInventory(holder, MAIN_SIZE,
                Txt.c("◢◤ DOOM // HELDENPROTOKOLL ◥◣", "#00E5FF", true));
        holder.inventory = inv;
        frame(inv);
        inv.setItem(4, icon(Material.REDSTONE_LAMP, Txt.c("▌ SYSTEM ONLINE ▐", "#39FF88", true),
                List.of(Txt.c("Linksklick: Held aktivieren", "#7FDBFF", false),
                        Txt.c("Rechtsklick: Einstellungen", "#7FDBFF", false),
                        Txt.c("Bedienung im Spiel: F / Schleichen + F", "#7FDBFF", false)), true));
        HeroProfile current = manager.store().get(p.getUniqueId());
        Hero[] heroes = Hero.values();
        for (int i = 0; i < heroes.length && i < HERO_SLOTS.length; i++) {
            Hero h = heroes[i];
            List<Component> lore = new ArrayList<>();
            lore.add(Txt.c("F  ▸  " + h.ability1, "#BFEFFF", false));
            lore.add(Txt.c("Shift + F  ▸  " + h.ability2, "#BFEFFF", false));
            lore.add(Component.empty());
            lore.add(Txt.c("Linksklick: Aktivieren", "#39FF88", false));
            lore.add(Txt.c("Rechtsklick: Einstellungen", "#7FDBFF", false));
            if (current != null && current.hero == h) {
                lore.add(Txt.c("● AKTIV", "#FFC857", true));
            }
            inv.setItem(HERO_SLOTS[i], heroIcon(h, Txt.c("▸ " + h.displayName.toUpperCase(), h.color, true), lore));
        }
        inv.setItem(SLOT_OFF, icon(Material.BARRIER, Txt.c("■ Protokoll beenden", "#FF5555", true),
                List.of(Txt.c("Alle Kräfte und Ausrüstung entfernen", "#BFEFFF", false)), false));
        p.openInventory(inv);
    }

    private void openSettings(Player p, Hero hero) {
        HeroProfile existing = manager.store().get(p.getUniqueId());
        HeroProfile draft = (existing != null && existing.hero == hero) ? existing.copy() : new HeroProfile(hero);
        drafts.put(p.getUniqueId(), draft);

        MenuHolder holder = new MenuHolder(Type.SETTINGS, hero);
        Inventory inv = Bukkit.createInventory(holder, 27,
                Txt.c("◢ " + hero.displayName.toUpperCase() + " ◣ KONFIGURATION", hero.color, true));
        holder.inventory = inv;
        frame(inv);
        render(inv, hero, draft);
        inv.setItem(SLOT_BACK, icon(Material.ARROW, Txt.c("◀ Zurück", "#BFEFFF", true), null, false));
        inv.setItem(SLOT_ACTIVATE, icon(Material.BEACON, Txt.c("▶ AKTIVIEREN & SPEICHERN", hero.color, true),
                List.of(Txt.c("Wendet die Einstellungen an", "#BFEFFF", false)), true));
        inv.setItem(SLOT_ITEMS, heroIcon(hero, Txt.c("⟳ Ausrüstung neu erhalten", "#7FDBFF", true),
                List.of(Txt.c("Gibt dir das Ausrüstungs-Item zurück", "#BFEFFF", false))));
        p.openInventory(inv);
    }

    private void render(Inventory inv, Hero hero, HeroProfile draft) {
        List<Hero.Setting> settings = hero.settings;
        for (int i = 0; i < settings.size() && i < SETTING_SLOTS.length; i++) {
            Hero.Setting s = settings.get(i);
            int value = draft.get(s.key());
            ItemStack stack;
            if (s.isToggle()) {
                stack = icon(value != 0 ? Material.LIME_DYE : Material.GRAY_DYE,
                        Txt.c(s.label() + ": " + (value != 0 ? "AN" : "AUS"), value != 0 ? "#39FF88" : "#8FA3B8", true),
                        List.of(Txt.c("Klick: umschalten", "#7FDBFF", false)), false);
            } else {
                stack = icon(Material.COMPARATOR, Txt.c(s.label() + ": " + value, hero.color, true),
                        List.of(Txt.c("Linksklick: +1   Rechtsklick: -1", "#7FDBFF", false),
                                Txt.c("Shift: ±5   (Bereich " + s.min() + "–" + s.max() + ")", "#7FDBFF", false)),
                        false);
                stack.setAmount(Math.max(1, Math.min(64, value)));
            }
            inv.setItem(SETTING_SLOTS[i], stack);
        }
    }

    // ------------------------------------------------------------ Klicks

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof MenuHolder holder)) {
            return;
        }
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        if (!p.hasPermission("doom.admin")) {
            p.closeInventory();
            return;
        }
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(e.getInventory())) {
            return;
        }
        int slot = e.getSlot();
        if (holder.type == Type.MAIN) {
            clickMain(p, slot, e.getClick().isRightClick());
        } else {
            clickSettings(p, holder, slot, e);
        }
    }

    private void clickMain(Player p, int slot, boolean right) {
        if (slot == SLOT_OFF) {
            p.closeInventory();
            p.sendMessage(manager.deactivate(p) ? Txt.prefixed("Heldenprotokoll beendet.") : Txt.prefixed("Kein Held aktiv."));
            return;
        }
        Hero[] heroes = Hero.values();
        for (int i = 0; i < HERO_SLOTS.length && i < heroes.length; i++) {
            if (HERO_SLOTS[i] != slot) {
                continue;
            }
            Hero hero = heroes[i];
            if (right) {
                openSettings(p, hero);
            } else {
                HeroProfile existing = manager.store().get(p.getUniqueId());
                HeroProfile profile = (existing != null && existing.hero == hero) ? existing.copy() : new HeroProfile(hero);
                p.closeInventory();
                manager.activate(p, profile);
            }
            return;
        }
    }

    private void clickSettings(Player p, MenuHolder holder, int slot, InventoryClickEvent e) {
        Hero hero = holder.hero;
        HeroProfile draft = drafts.computeIfAbsent(p.getUniqueId(), k -> new HeroProfile(hero));
        if (slot == SLOT_BACK) {
            openMain(p);
            return;
        }
        if (slot == SLOT_ACTIVATE) {
            p.closeInventory();
            manager.activate(p, draft.copy());
            return;
        }
        if (slot == SLOT_ITEMS) {
            HeroProfile active = manager.store().get(p.getUniqueId());
            if (active != null && active.hero == hero) {
                manager.regive(p);
                p.sendMessage(Txt.prefixed("Ausrüstung neu erhalten."));
            } else {
                p.sendMessage(Txt.prefixed("Erst aktivieren, dann gibt es die Ausrüstung."));
            }
            return;
        }
        for (int i = 0; i < hero.settings.size() && i < SETTING_SLOTS.length; i++) {
            if (SETTING_SLOTS[i] != slot) {
                continue;
            }
            Hero.Setting s = hero.settings.get(i);
            int value = draft.get(s.key());
            if (s.isToggle()) {
                value = value == 0 ? 1 : 0;
            } else {
                int step = e.getClick().isShiftClick() ? 5 : 1;
                value += e.getClick().isRightClick() ? -step : step;
            }
            draft.put(s.key(), value);
            render(holder.inventory, hero, draft);
            return;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof MenuHolder) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        drafts.remove(e.getPlayer().getUniqueId());
    }
}
