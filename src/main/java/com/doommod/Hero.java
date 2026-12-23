package com.doommod;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffectType;

/** Die acht Helden inklusive ihrer einstellbaren Werte. Kraft 1 = Taste F, Kraft 2 = Schleichen + F. */
public enum Hero {
    THOR("thor", "Thor", "#00E5FF", Material.MACE, "Sturmhammer ▪ Sturm-Kern",
            "Donnerschlag", "Sturmflug", 40, 200,
            new PotionEffectType[] {PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE, PotionEffectType.SPEED,
                    PotionEffectType.HEALTH_BOOST, PotionEffectType.FIRE_RESISTANCE},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("strength", "Stärke-Stufe", 1, 3, 2),
                    new Setting("bolts", "Blitze pro Schlag", 1, 5, 3),
                    new Setting("flight", "Sturmflug", 0, 1, 1),
                    new Setting("flightspeed", "Fluggeschwindigkeit", 1, 5, 3),
                    new Setting("flighttime", "Flugdauer (s)", 1, 10, 4)),
            "mjolnir"),
    LOKI("loki", "Loki", "#39FF88", Material.BLAZE_ROD, "Chaos-Stab ▪ Tesserakt-Kern",
            "Blink", "Chaos-Magie", 20, 100,
            new PotionEffectType[] {PotionEffectType.SPEED, PotionEffectType.JUMP_BOOST,
                    PotionEffectType.INVISIBILITY, PotionEffectType.RESISTANCE},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("stealth", "Tarnung", 0, 1, 0),
                    new Setting("blink", "Blink-Reichweite", 4, 24, 12),
                    new Setting("chaosduration", "Chaos-Dauer (s)", 2, 10, 5),
                    new Setting("chaosradius", "Chaos-Radius", 3, 12, 8))),
    SPIDERMAN("spiderman", "Spider-Man", "#FF3B4E", Material.CLOCK, "Web-Shooter MK-II",
            "Netz-Schwung", "Netz-Falle", 15, 60,
            new PotionEffectType[] {PotionEffectType.SPEED, PotionEffectType.JUMP_BOOST, PotionEffectType.RESISTANCE},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("jump", "Sprungkraft-Stufe", 1, 3, 2),
                    new Setting("climb", "Wandklettern", 0, 1, 1),
                    new Setting("sense", "Spinnensinn", 0, 1, 1),
                    new Setting("swing", "Schwung-Stärke", 1, 5, 3)),
            "spider", "peter"),
    CAPTAIN("captain", "Captain America", "#4DA3FF", Material.SHIELD, "Vibranium-Schild ▪ Typ A",
            "Schildwurf", "Schildwall", 50, 160,
            new PotionEffectType[] {PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE, PotionEffectType.SPEED,
                    PotionEffectType.JUMP_BOOST, PotionEffectType.REGENERATION},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("strength", "Stärke-Stufe", 1, 3, 2),
                    new Setting("shielddamage", "Schildwurf-Schaden", 4, 20, 10),
                    new Setting("serum", "Super-Soldaten-Serum", 0, 1, 1)),
            "cap", "steve"),
    FALCON("falcon", "Falcon", "#FF9F1C", Material.FEATHER, "Flügel-Pack ▪ Redwing",
            "Boost-Flug", "Redwing-Schlag", 40, 100,
            new PotionEffectType[] {PotionEffectType.SPEED},
            List.of(
                    new Setting("passive", "Flug & Passive Kräfte", 0, 1, 1),
                    new Setting("flyspeed", "Flugtempo", 1, 5, 2),
                    new Setting("dash", "Boost-Stärke", 1, 5, 3),
                    new Setting("redwing", "Redwing-Schaden", 2, 20, 6)),
            "falke", "sam"),
    STRANGE("strange", "Doctor Strange", "#FFB000", Material.ENDER_EYE, "Zeit-Amulett ▪ Sling-Ring",
            "Sling-Ring-Portal", "Zeitstein", 60, 400,
            new PotionEffectType[] {PotionEffectType.SLOW_FALLING, PotionEffectType.RESISTANCE},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("range", "Portal-Reichweite", 8, 50, 30),
                    new Setting("freezetime", "Zeitstein-Dauer (s)", 2, 10, 5),
                    new Setting("freezeradius", "Zeitstein-Radius", 4, 16, 10)),
            "drstrange", "doctor", "stephen"),
    SCARLET("scarlet", "Scarlet Witch", "#FF2D55", Material.NETHER_STAR, "Chaos-Kugel",
            "Chaos-Strahl", "Realitätsverzerrung", 30, 200,
            new PotionEffectType[] {PotionEffectType.STRENGTH, PotionEffectType.SPEED},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("boltdamage", "Strahl-Schaden", 2, 20, 8),
                    new Setting("warpradius", "Verzerrung-Radius", 4, 14, 8),
                    new Setting("warpdamage", "Verzerrung-Schaden", 0, 12, 4)),
            "scarlett", "scarlettwitch", "scarlettwich", "wich", "witch", "wanda"),
    CYCLOPS("cyclops", "Cyclops", "#FF1E1E", Material.RED_STAINED_GLASS_PANE, "Rubinquarz-Visier",
            "Optischer Strahl", "Voller Strahl", 40, 300,
            new PotionEffectType[] {PotionEffectType.RESISTANCE, PotionEffectType.SPEED},
            List.of(
                    new Setting("passive", "Passive Kräfte", 0, 1, 1),
                    new Setting("beamdamage", "Strahl-Schaden", 2, 20, 8),
                    new Setting("powerdamage", "Voller-Strahl-Schaden", 4, 30, 16),
                    new Setting("breakblocks", "Blöcke zerstören", 0, 1, 0)),
            "cycops", "scott");

    /** Eine einstellbare Ganzzahl (Schalter = 0/1). */
    public record Setting(String key, String label, int min, int max, int def) {
        public boolean isToggle() {
            return min == 0 && max == 1;
        }

        public int clamp(int value) {
            return Math.max(min, Math.min(max, value));
        }
    }

    public final String id;
    public final String displayName;
    public final String color;
    public final Material tool;
    public final String toolName;
    public final String ability1;
    public final String ability2;
    public final int cooldown1;
    public final int cooldown2;
    public final PotionEffectType[] effects;
    public final List<Setting> settings;
    private final String[] aliases;

    Hero(String id, String displayName, String color, Material tool, String toolName, String ability1,
            String ability2, int cooldown1, int cooldown2, PotionEffectType[] effects, List<Setting> settings,
            String... aliases) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.tool = tool;
        this.toolName = toolName;
        this.ability1 = ability1;
        this.ability2 = ability2;
        this.cooldown1 = cooldown1;
        this.cooldown2 = cooldown2;
        this.effects = effects;
        this.settings = settings;
        this.aliases = aliases;
    }

    /** Name der Fähigkeit: Slot 1 = Taste F, Slot 2 = Schleichen + F. */
    public String abilityName(int slot) {
        return slot == 1 ? ability1 : ability2;
    }

    public Optional<Setting> setting(String key) {
        for (Setting s : settings) {
            if (s.key().equals(key)) {
                return Optional.of(s);
            }
        }
        return Optional.empty();
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    /** Findet einen Helden anhand von Eingaben wie "falcon", "dr strange", "scarlett_witch" oder "cycops". */
    public static Optional<Hero> byId(String input) {
        if (input == null) {
            return Optional.empty();
        }
        String n = normalize(input);
        if (n.isEmpty()) {
            return Optional.empty();
        }
        for (Hero h : values()) {
            if (h.id.equals(n) || normalize(h.displayName).equals(n)) {
                return Optional.of(h);
            }
            for (String alias : h.aliases) {
                if (alias.equals(n)) {
                    return Optional.of(h);
                }
            }
        }
        return Optional.empty();
    }
}
