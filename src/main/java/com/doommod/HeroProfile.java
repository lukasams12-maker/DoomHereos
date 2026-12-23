package com.doommod;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Gewählter Held und dessen Einstellungen für einen Spieler. */
public final class HeroProfile {
    public final Hero hero;
    private final Map<String, Integer> values = new HashMap<>();

    public HeroProfile(Hero hero) {
        this.hero = hero;
    }

    public HeroProfile copy() {
        HeroProfile c = new HeroProfile(hero);
        c.values.putAll(values);
        return c;
    }

    public int get(String key) {
        Integer v = values.get(key);
        if (v != null) {
            return v;
        }
        return hero.setting(key).map(Hero.Setting::def).orElse(0);
    }

    public boolean on(String key) {
        return get(key) != 0;
    }

    public void put(String key, int value) {
        hero.setting(key).ifPresent(s -> values.put(key, s.clamp(value)));
    }

    public Map<String, Integer> raw() {
        return values;
    }

    /** Liest "key=value key=value" (Werte: Zahl, true/false). */
    public void parse(String args) {
        if (args == null || args.isBlank()) {
            return;
        }
        for (String token : args.trim().split("\\s+")) {
            int eq = token.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = token.substring(0, eq).toLowerCase(Locale.ROOT);
            String val = token.substring(eq + 1);
            try {
                if (val.equalsIgnoreCase("true")) {
                    put(key, 1);
                } else if (val.equalsIgnoreCase("false")) {
                    put(key, 0);
                } else {
                    put(key, (int) Math.round(Double.parseDouble(val)));
                }
            } catch (NumberFormatException ignored) {
                // ungültiger Wert wird ignoriert
            }
        }
    }
}
