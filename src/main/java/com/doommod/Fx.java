package com.doommod;

import java.util.function.Supplier;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/** Partikel-Animationen: Strahlen, Ringe, Spiralen, Portale, Uhren und Spuren. */
final class Fx {
    private static JavaPlugin plugin;

    private Fx() {}

    static void init(JavaPlugin p) {
        plugin = p;
    }

    static Color rgb(String hex) {
        try {
            return Color.fromRGB(Integer.parseInt(hex.replace("#", ""), 16));
        } catch (NumberFormatException ex) {
            return Color.WHITE;
        }
    }

    // ------------------------------------------------------------ Bausteine

    /** Ein Farbverlauf-Partikel (von a nach b). */
    static void dust(Location l, Color a, Color b, float size) {
        l.getWorld().spawnParticle(Particle.DUST_COLOR_TRANSITION, l, 1, 0, 0, 0, 0,
                new Particle.DustTransition(a, b, size));
    }

    static void burst(Location l, Particle particle, int count, double spread, double speed) {
        l.getWorld().spawnParticle(particle, l, count, spread, spread, spread, speed);
    }

    /** Zwei Richtungen, die senkrecht auf dir und aufeinander stehen. */
    static Vector[] basis(Vector dir) {
        Vector d = dir.clone().normalize();
        Vector up = Math.abs(d.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector right = d.clone().crossProduct(up).normalize();
        Vector up2 = right.clone().crossProduct(d).normalize();
        return new Vector[] {right, up2};
    }

    /** Kreis in einer beliebigen Ebene (aufgespannt von right und up). */
    static void circle(Location c, Vector right, Vector up, double r, int points, Color a, Color b, float size,
            double phase) {
        for (int i = 0; i < points; i++) {
            double ang = phase + 2 * Math.PI * i / points;
            Vector off = right.clone().multiply(Math.cos(ang) * r).add(up.clone().multiply(Math.sin(ang) * r));
            dust(c.clone().add(off), a, b, size);
        }
    }

    /** Waagerechter Kreis. */
    static void ring(Location c, double r, int points, Color a, Color b, float size, double phase) {
        circle(c, new Vector(1, 0, 0), new Vector(0, 0, 1), r, points, a, b, size, phase);
    }

    /** Kugel aus Punkten. */
    static void sphere(Location c, double r, int points, Color a, Color b) {
        for (int i = 0; i < points; i++) {
            double y = 1 - 2.0 * (i + 0.5) / points;
            double rad = Math.sqrt(Math.max(0, 1 - y * y));
            double theta = i * 2.399963;
            dust(c.clone().add(Math.cos(theta) * rad * r, y * r, Math.sin(theta) * rad * r), a, b, 1.2f);
        }
    }

    /** Senkrechte Linie von unten nach oben. */
    static void column(Location bottom, double height, Particle particle) {
        World w = bottom.getWorld();
        for (double h = 0; h <= height; h += 0.6) {
            w.spawnParticle(particle, bottom.clone().add(0, h, 0), 2, 0.1, 0, 0.1, 0.02);
        }
    }

    // ------------------------------------------------------------ Animationen

    /** Strahl, der sich in wenigen Ticks von from nach to aufbaut. extra kann null sein. */
    static void beam(Location from, Location to, Color a, Color b, float size, Particle extra) {
        World w = from.getWorld();
        Vector line = to.toVector().subtract(from.toVector());
        double length = line.length();
        if (length < 0.1) {
            return;
        }
        final Vector step = line.clone().normalize().multiply(0.4);
        final int points = (int) (length / 0.4);
        final int perTick = Math.max(1, points / 4);
        new BukkitRunnable() {
            private int i = 0;
            private final Location cur = from.clone();

            @Override
            public void run() {
                for (int n = 0; n < perTick && i < points; n++, i++) {
                    w.spawnParticle(Particle.DUST_COLOR_TRANSITION, cur, 1, 0.03, 0.03, 0.03, 0,
                            new Particle.DustTransition(a, b, size));
                    if (extra != null && i % 3 == 0) {
                        w.spawnParticle(extra, cur, 1, 0.05, 0.05, 0.05, 0.01);
                    }
                    cur.add(step);
                }
                if (i >= points) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** Ring, der sich von der Mitte nach außen ausdehnt. */
    static void expandingRing(Location center, double maxRadius, int ticks, Color a, Color b) {
        final Location c = center.clone();
        new BukkitRunnable() {
            private int step = 0;

            @Override
            public void run() {
                step++;
                double radius = maxRadius * step / ticks;
                int points = Math.max(12, (int) (radius * 10));
                ring(c, radius, points, a, b, 1.3f, step * 0.3);
                if (step >= ticks) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** Doppelspirale, die am Anker nach oben steigt (folgt dem Anker, z. B. einem Spieler). */
    static void helix(Supplier<Location> anchor, double radius, double height, int ticks, Color a, Color b) {
        new BukkitRunnable() {
            private int t = 0;

            @Override
            public void run() {
                Location base = anchor.get();
                if (base == null || base.getWorld() == null) {
                    cancel();
                    return;
                }
                double prog = (double) t / ticks;
                for (int k = 0; k < 4; k++) {
                    double ang = prog * Math.PI * 6 + k * Math.PI / 2;
                    Location l = base.clone().add(Math.cos(ang) * radius, prog * height, Math.sin(ang) * radius);
                    dust(l, a, b, 1.3f);
                    if (k % 2 == 0) {
                        l.getWorld().spawnParticle(Particle.END_ROD, l, 1, 0, 0, 0, 0);
                    }
                }
                if (++t >= ticks) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** Magisches Portal: zwei gegenläufig drehende Ringe senkrecht zu facing. */
    static void portal(Location center, Vector facing, int ticks, Color a, Color b) {
        final Location c = center.clone();
        final Vector[] basis = basis(facing);
        new BukkitRunnable() {
            private int t = 0;

            @Override
            public void run() {
                double grow = Math.min(1.0, (t + 1) / 4.0);
                circle(c, basis[0], basis[1], 1.3 * grow, 28, a, b, 1.4f, t * 0.35);
                circle(c, basis[0], basis[1], 0.8 * grow, 18, b, a, 1.1f, -t * 0.5);
                c.getWorld().spawnParticle(Particle.FLAME, c, 2, 0.6, 0.6, 0.6, 0.01);
                if (t % 3 == 0) {
                    c.getWorld().spawnParticle(Particle.END_ROD, c, 1, 0.9, 0.9, 0.9, 0.02);
                }
                if (++t >= ticks) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** Kreisende Zeiger auf dem Boden (Zeitstein). */
    static void clock(Location center, double radius, int ticks, Color a, Color b) {
        final Location c = center.clone();
        new BukkitRunnable() {
            private int t = 0;

            @Override
            public void run() {
                if (t % 2 == 0) {
                    ring(c, radius, Math.max(24, (int) (radius * 8)), a, b, 1.2f, 0);
                }
                double bigAngle = t * 0.35;
                double smallAngle = t * 0.06;
                for (double d = 0.5; d <= radius; d += 0.5) {
                    dust(c.clone().add(Math.cos(bigAngle) * d, 0, Math.sin(bigAngle) * d), a, b, 1.2f);
                }
                for (double d = 0.5; d <= radius * 0.6; d += 0.5) {
                    dust(c.clone().add(Math.cos(smallAngle) * d, 0, Math.sin(smallAngle) * d), b, a, 1.4f);
                }
                if (++t >= ticks) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** Leuchtspur hinter einem Spieler (für Boosts). */
    static void trail(Player p, int ticks, Color a, Color b, Particle extra) {
        new BukkitRunnable() {
            private int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead()) {
                    cancel();
                    return;
                }
                Location l = p.getLocation().add(0, 1, 0);
                for (int i = 0; i < 3; i++) {
                    dust(l.clone().add((Math.random() - 0.5) * 0.5, (Math.random() - 0.5) * 0.7,
                            (Math.random() - 0.5) * 0.5), a, b, 1.5f);
                }
                if (extra != null) {
                    l.getWorld().spawnParticle(extra, l, 3, 0.2, 0.3, 0.2, 0.02);
                }
                if (++t >= ticks) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
