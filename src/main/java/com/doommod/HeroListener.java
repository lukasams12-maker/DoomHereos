package com.doommod;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;

/** Taste F, Ausrüstung, Tod/Respawn, Fall-Schutz und Aufräumen beim Verlassen. */
public final class HeroListener implements Listener {
    private final JavaPlugin plugin;
    private final HeroManager manager;
    private final PowerEngine engine;

    public HeroListener(JavaPlugin plugin, HeroManager manager, PowerEngine engine) {
        this.plugin = plugin;
        this.manager = manager;
        this.engine = engine;
    }

    /**
     * Taste F (Hände tauschen) = Kraft 1, Schleichen + F = Kraft 2.
     * Ein Plugin sieht nur Tasten, die Minecraft selbst kennt; F wird sonst kaum gebraucht.
     */
    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        HeroProfile profile = manager.store().get(p.getUniqueId());
        if (profile == null) {
            return;
        }
        e.setCancelled(true);
        engine.trigger(p, profile, p.isSneaking() ? 2 : 1);
    }

    /** Rechtsklick mit der Ausrüstung löst ebenfalls die Kräfte aus (Schild: Blocken bleibt normal). */
    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player p = e.getPlayer();
        HeroProfile profile = manager.store().get(p.getUniqueId());
        if (profile == null || profile.hero == Hero.CAPTAIN) {
            return;
        }
        if (HeroItems.heroOf(e.getItem()).filter(h -> h == profile.hero).isEmpty()) {
            return;
        }
        Block clicked = e.getClickedBlock();
        if (a == Action.RIGHT_CLICK_BLOCK && !p.isSneaking() && clicked != null
                && clicked.getType().isInteractable()) {
            e.setUseItemInHand(Event.Result.DENY);
            return;
        }
        e.setCancelled(true);
        engine.trigger(p, profile, p.isSneaking() ? 2 : 1);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (HeroItems.isHeroItem(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (HeroItems.isHeroItem(e.getItemInHand())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> manager.refresh(p));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        manager.removeTag(e.getPlayer());
        engine.forget(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        e.getDrops().removeIf(HeroItems::isHeroItem);
        manager.removeTag(e.getEntity());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            manager.regive(p);
            manager.refresh(p);
        });
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> manager.refresh(p));
    }

    /** Der Server setzt allowFlight beim Wechsel des Spielmodus zurück, deshalb für Falcon neu setzen. */
    @EventHandler
    public void onGameMode(PlayerGameModeChangeEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> manager.refresh(p));
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL || !(e.getEntity() instanceof Player p)) {
            return;
        }
        HeroProfile profile = manager.store().get(p.getUniqueId());
        if (profile != null && profile.hero == Hero.FALCON && profile.on("passive")) {
            e.setCancelled(true);
        }
    }
}
