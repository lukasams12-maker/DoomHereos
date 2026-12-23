package com.doommod;

import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** DoomHeroes - DOOM-Heldenprotokoll: 8 Helden per /hero (nur OP), Kräfte per Taste F (Paper-Plugin). */
public final class DoomPlugin extends JavaPlugin {
    private HeroStore store;
    private HeroManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getDataFolder().mkdirs();
        Fx.init(this);
        HeroItems.init(this);

        store = new HeroStore(getDataFolder(), getLogger());
        store.load();

        PowerEngine engine = new PowerEngine(this, store);
        manager = new HeroManager(this, store, engine);
        engine.setManager(manager);
        Menu menu = new Menu(manager);

        getServer().getPluginManager().registerEvents(menu, this);
        getServer().getPluginManager().registerEvents(new HeroListener(this, manager, engine), this);

        PluginCommand command = Objects.requireNonNull(getCommand("hero"), "Befehl hero fehlt in plugin.yml");
        HeroCommand handler = new HeroCommand(this, manager, menu);
        command.setExecutor(handler);
        command.setTabCompleter(handler);

        getServer().getScheduler().runTaskTimer(this, engine, 1L, 1L);
        // Namensanzeigen regelmäßig prüfen (Teleports werfen sie vom Spieler ab)
        getServer().getScheduler().runTaskTimer(this, manager::tickTags, 20L, 10L);

        // nach /reload die Effekte für Spieler, die schon online sind, wiederherstellen
        for (Player player : Bukkit.getOnlinePlayers()) {
            manager.refresh(player);
        }
        getLogger().info("DoomHeroes geladen. /hero ist nur für Operatoren.");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.removeAllTags();
        }
        if (store != null) {
            store.save();
        }
    }
}
