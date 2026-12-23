package com.doommod;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Speichert die Heldenwahl pro Spieler in plugins/DoomHeroes/heroes.yml. */
public final class HeroStore {
    private final Map<UUID, HeroProfile> profiles = new HashMap<>();
    private final File file;
    private final Logger log;

    public HeroStore(File dataFolder, Logger log) {
        this.file = new File(dataFolder, "heroes.yml");
        this.log = log;
    }

    public synchronized void load() {
        profiles.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection sec = yaml.getConfigurationSection(key);
            if (sec == null) {
                continue;
            }
            try {
                UUID id = UUID.fromString(key);
                Hero.byId(sec.getString("hero")).ifPresent(hero -> {
                    HeroProfile p = new HeroProfile(hero);
                    ConfigurationSection st = sec.getConfigurationSection("settings");
                    if (st != null) {
                        for (String k : st.getKeys(false)) {
                            p.put(k, st.getInt(k));
                        }
                    }
                    profiles.put(id, p);
                });
            } catch (IllegalArgumentException ignored) {
                // kaputte UUID überspringen
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, HeroProfile> e : profiles.entrySet()) {
            String base = e.getKey().toString();
            yaml.set(base + ".hero", e.getValue().hero.id);
            for (Map.Entry<String, Integer> s : e.getValue().raw().entrySet()) {
                yaml.set(base + ".settings." + s.getKey(), s.getValue());
            }
        }
        try {
            file.getParentFile().mkdirs();
            yaml.save(file);
        } catch (IOException ex) {
            log.warning("heroes.yml konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    public synchronized HeroProfile get(UUID id) {
        return profiles.get(id);
    }

    public synchronized void set(UUID id, HeroProfile profile) {
        profiles.put(id, profile);
        save();
    }

    public synchronized void remove(UUID id) {
        profiles.remove(id);
        save();
    }
}
