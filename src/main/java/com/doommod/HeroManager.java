package com.doommod;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Aktivieren, Beenden, Ausrüstung, Flug und schwebender Heldenname – von Befehl und Menü genutzt. */
public final class HeroManager {
    private final JavaPlugin plugin;
    private final HeroStore store;
    private final PowerEngine engine;
    private final Map<UUID, TextDisplay> tags = new HashMap<>();

    public HeroManager(JavaPlugin plugin, HeroStore store, PowerEngine engine) {
        this.plugin = plugin;
        this.store = store;
        this.engine = engine;
    }

    public HeroStore store() {
        return store;
    }

    // ------------------------------------------------------------ Aktivieren / Beenden

    public void activate(Player p, HeroProfile profile) {
        HeroProfile old = store.get(p.getUniqueId());
        if (old != null) {
            clearEffects(p, old.hero);
        }
        HeroItems.clearAll(p);
        removeTag(p);
        store.set(p.getUniqueId(), profile);
        engine.forget(p.getUniqueId());
        HeroItems.give(p, profile.hero);
        syncFlight(p);
        ensureTag(p);

        Hero hero = profile.hero;
        p.showTitle(Title.title(
                Txt.c(hero.displayName.toUpperCase(), hero.color, true),
                Txt.c("Heldenprotokoll aktiviert", "#BFEFFF", false),
                Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(2200), Duration.ofMillis(750))));
        p.sendMessage(Txt.prefixed(hero.displayName + " aktiviert.  F: " + hero.ability1
                + "  |  Schleichen + F: " + hero.ability2));
        playActivation(p, hero);
    }

    /** Große Aktivierungs-Animation: Blitz, Spirale, Druckwellen. */
    private void playActivation(Player p, Hero hero) {
        Color main = Fx.rgb(hero.color);
        World w = p.getWorld();
        Location base = p.getLocation();
        w.strikeLightningEffect(base);
        Fx.helix(p::getLocation, 1.1, 2.6, 24, main, Color.WHITE);
        Fx.expandingRing(base.clone().add(0, 0.15, 0), 6, 14, main, Color.WHITE);
        plugin.getServer().getScheduler().runTaskLater(plugin,
                () -> Fx.expandingRing(base.clone().add(0, 0.15, 0), 4, 10, Color.WHITE, main), 6L);
        Fx.sphere(base.clone().add(0, 1, 0), 1.6, 60, main, Color.WHITE);
        w.spawnParticle(Particle.ELECTRIC_SPARK, base.clone().add(0, 1, 0), 100, 0.5, 1.0, 0.5, 0.4);
        w.spawnParticle(Particle.FIREWORK, base.clone().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.15);
        w.playSound(base, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.3f);
        w.playSound(base, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1.6f);
    }

    public boolean deactivate(Player p) {
        HeroProfile old = store.get(p.getUniqueId());
        if (old == null) {
            return false;
        }
        Color main = Fx.rgb(old.hero.color);
        clearEffects(p, old.hero);
        HeroItems.clearAll(p);
        removeTag(p);
        store.remove(p.getUniqueId());
        engine.forget(p.getUniqueId());
        syncFlight(p);
        Location l = p.getLocation().add(0, 1, 0);
        p.getWorld().spawnParticle(Particle.REVERSE_PORTAL, l, 80, 0.4, 0.8, 0.4, 0.3);
        Fx.sphere(l, 1.3, 40, main, Color.BLACK);
        p.getWorld().playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.6f);
        return true;
    }

    /** Ausrüstung neu verteilen (Duplikate werden vorher entfernt). */
    public boolean regive(Player p) {
        HeroProfile profile = store.get(p.getUniqueId());
        if (profile == null) {
            return false;
        }
        HeroItems.clearAll(p);
        HeroItems.give(p, profile.hero);
        return true;
    }

    /** Stellt Passiv-Effekte und Namensanzeige wieder her (Join, Respawn, Reload, Weltwechsel). */
    public void refresh(Player p) {
        if (store.get(p.getUniqueId()) == null) {
            return;
        }
        syncFlight(p);
        ensureTag(p);
    }

    private void clearEffects(Player p, Hero hero) {
        for (PotionEffectType type : hero.effects) {
            p.removePotionEffect(type);
        }
    }

    // ------------------------------------------------------------ Flug

    /** Setzt Flugrecht und Fluggeschwindigkeit passend zum Helden (Falcon fliegt dauerhaft, Thor beim Sturmflug). */
    public void syncFlight(Player p) {
        HeroProfile profile = store.get(p.getUniqueId());
        boolean falcon = profile != null && profile.hero == Hero.FALCON && profile.on("passive");
        if (falcon) {
            p.setAllowFlight(true);
            float speed = 0.05f * profile.get("flyspeed");
            p.setFlySpeed(Math.max(0.01f, Math.min(1.0f, speed)));
            return;
        }
        if (engine.isStormFlying(p.getUniqueId())) {
            p.setAllowFlight(true);
            return;
        }
        GameMode mode = p.getGameMode();
        if (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE) {
            if (p.isFlying()) {
                p.setFlying(false);
            }
            p.setAllowFlight(false);
        }
        p.setFlySpeed(0.1f);
    }

    // ------------------------------------------------------------ Schwebender Heldenname

    /**
     * Sorgt dafür, dass der Heldenname als schwebender Text über dem Spielernamen steht.
     * Der Text ist ein TextDisplay, das auf dem Spieler "mitreitet". Wird der Spieler teleportiert,
     * fällt es herunter; der Wiederholungs-Task im Plugin setzt es dann neu.
     */
    public void ensureTag(Player p) {
        HeroProfile profile = store.get(p.getUniqueId());
        if (profile == null || !plugin.getConfig().getBoolean("nametag.enabled", true)) {
            removeTag(p);
            return;
        }
        if (!p.isOnline() || p.isDead() || p.getGameMode() == GameMode.SPECTATOR
                || p.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
            removeTag(p);
            return;
        }
        TextDisplay tag = tags.get(p.getUniqueId());
        if (tag != null && tag.isValid() && tag.getWorld().equals(p.getWorld())
                && p.getPassengers().contains(tag)) {
            return;
        }
        removeTag(p);

        Hero hero = profile.hero;
        float offset = (float) plugin.getConfig().getDouble("nametag.height-offset", 0.75);
        TextDisplay created = p.getWorld().spawn(p.getLocation(), TextDisplay.class);
        created.text(Txt.c(hero.displayName, hero.color, true));
        created.setBillboard(Display.Billboard.CENTER);
        created.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        created.setShadowed(true);
        created.setSeeThrough(false);
        created.setViewRange(0.5f);
        created.setPersistent(false);
        created.setTransformation(new Transformation(
                new Vector3f(0f, offset, 0f),
                new AxisAngle4f(),
                new Vector3f(1f, 1f, 1f),
                new AxisAngle4f()));
        p.addPassenger(created);
        // Der Spieler selbst muss sein eigenes Schild nicht sehen
        p.hideEntity(plugin, created);
        tags.put(p.getUniqueId(), created);
    }

    public void removeTag(Player p) {
        TextDisplay tag = tags.remove(p.getUniqueId());
        if (tag != null) {
            tag.remove();
        }
    }

    public void removeAllTags() {
        for (TextDisplay tag : tags.values()) {
            tag.remove();
        }
        tags.clear();
    }

    /** Wird regelmäßig aufgerufen und repariert Namensanzeigen (z. B. nach Teleports). */
    public void tickTags() {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (store.get(p.getUniqueId()) != null) {
                ensureTag(p);
            }
        }
    }
}
