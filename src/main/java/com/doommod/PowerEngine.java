package com.doommod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** Kräfte der Helden: dauerhafte Effekte, Auren (jeden Tick) und aktive Fähigkeiten (Taste F). */
public final class PowerEngine implements Runnable {
    private static final Color CYAN = Color.fromRGB(0x00E5FF);
    private static final Color WHITE = Color.WHITE;

    private final JavaPlugin plugin;
    private final HeroStore store;
    private HeroManager manager;
    private final Map<UUID, long[]> cooldowns = new HashMap<>();
    private final Map<UUID, Long> flightUntil = new HashMap<>();
    private long ticks;

    public PowerEngine(JavaPlugin plugin, HeroStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public void setManager(HeroManager manager) {
        this.manager = manager;
    }

    public boolean isStormFlying(UUID id) {
        return flightUntil.containsKey(id);
    }

    public void forget(UUID id) {
        cooldowns.remove(id);
        flightUntil.remove(id);
    }

    // ---------------------------------------------------------------- Tick

    @Override
    public void run() {
        ticks++;
        boolean aura = plugin.getConfig().getBoolean("effects.aura", true);
        for (Player p : Bukkit.getOnlinePlayers()) {
            HeroProfile profile = store.get(p.getUniqueId());
            if (profile == null || p.isDead()) {
                continue;
            }
            if (ticks % 20 == 0 && profile.on("passive")) {
                passives(p, profile);
            }
            switch (profile.hero) {
                case THOR -> stormFlightTick(p, profile);
                case SPIDERMAN -> spiderTick(p, profile);
                default -> { }
            }
            if (aura && ticks % 2 == 0 && p.getGameMode() != GameMode.SPECTATOR
                    && !p.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                aura(p, profile.hero);
            }
        }
    }

    private void effect(Player p, PotionEffectType type, int amplifier) {
        p.addPotionEffect(new PotionEffect(type, 70, Math.max(0, amplifier), true, false, true));
    }

    private void passives(Player p, HeroProfile profile) {
        switch (profile.hero) {
            case THOR -> {
                effect(p, PotionEffectType.STRENGTH, profile.get("strength") - 1);
                effect(p, PotionEffectType.RESISTANCE, 0);
                effect(p, PotionEffectType.SPEED, 0);
                effect(p, PotionEffectType.HEALTH_BOOST, 1);
                effect(p, PotionEffectType.FIRE_RESISTANCE, 0);
            }
            case LOKI -> {
                effect(p, PotionEffectType.SPEED, 1);
                effect(p, PotionEffectType.JUMP_BOOST, 0);
                effect(p, PotionEffectType.RESISTANCE, 0);
                if (profile.on("stealth")) {
                    effect(p, PotionEffectType.INVISIBILITY, 0);
                }
            }
            case SPIDERMAN -> {
                effect(p, PotionEffectType.SPEED, 1);
                effect(p, PotionEffectType.JUMP_BOOST, profile.get("jump"));
                effect(p, PotionEffectType.RESISTANCE, 0);
                if (profile.on("sense")) {
                    for (LivingEntity e : targetsAround(p, 14)) {
                        e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 40, 0, true, false, false));
                    }
                }
            }
            case CAPTAIN -> {
                effect(p, PotionEffectType.STRENGTH, profile.get("strength") - 1);
                effect(p, PotionEffectType.RESISTANCE, holdsShield(p) ? 1 : 0);
                effect(p, PotionEffectType.SPEED, 0);
                effect(p, PotionEffectType.JUMP_BOOST, 0);
                if (profile.on("serum")) {
                    effect(p, PotionEffectType.REGENERATION, 0);
                }
            }
            case FALCON -> effect(p, PotionEffectType.SPEED, 0);
            case STRANGE -> {
                effect(p, PotionEffectType.SLOW_FALLING, 0);
                effect(p, PotionEffectType.RESISTANCE, 0);
            }
            case SCARLET -> {
                effect(p, PotionEffectType.STRENGTH, 0);
                effect(p, PotionEffectType.SPEED, 0);
            }
            case CYCLOPS -> {
                effect(p, PotionEffectType.RESISTANCE, 0);
                effect(p, PotionEffectType.SPEED, 0);
            }
        }
    }

    // ---------------------------------------------------------------- Auren

    private void aura(Player p, Hero hero) {
        World w = p.getWorld();
        Location base = p.getLocation();
        double t = ticks * 0.22;
        Color c = Fx.rgb(hero.color);
        switch (hero) {
            case THOR -> {
                w.spawnParticle(Particle.ELECTRIC_SPARK, base.clone().add(0, 1, 0), 2, 0.4, 0.7, 0.4, 0.05);
                if (ticks % 12 == 0) {
                    Fx.ring(base.clone().add(0, 0.1, 0), 0.9, 12, c, WHITE, 1f, t);
                }
            }
            case LOKI -> {
                for (int k = 0; k < 2; k++) {
                    double ang = t + k * Math.PI;
                    double h = (ticks % 30) / 15.0;
                    Fx.dust(base.clone().add(Math.cos(ang) * 0.7, h, Math.sin(ang) * 0.7), c,
                            Color.fromRGB(0x003B1F), 1.1f);
                }
            }
            case SPIDERMAN -> {
                Fx.dust(base.clone().add(ThreadLocalRandom.current().nextDouble(-0.4, 0.4), 1.0,
                        ThreadLocalRandom.current().nextDouble(-0.4, 0.4)), c, WHITE, 0.9f);
            }
            case CAPTAIN -> {
                for (int k = 0; k < 3; k++) {
                    double ang = t * 1.5 + k * Math.PI * 2 / 3;
                    Fx.dust(base.clone().add(Math.cos(ang) * 0.8, 1.0, Math.sin(ang) * 0.8), c, WHITE, 0.9f);
                }
            }
            case FALCON -> {
                if (p.isFlying() || !p.isOnGround()) {
                    Location back = base.clone().add(0, 1.2, 0).subtract(base.getDirection().multiply(0.5));
                    w.spawnParticle(Particle.CLOUD, back, 2, 0.25, 0.25, 0.25, 0.01);
                    Fx.dust(back, c, WHITE, 1.2f);
                }
            }
            case STRANGE -> {
                for (int k = 0; k < 6; k++) {
                    double ang = t * 1.2 + k * Math.PI / 3;
                    Fx.dust(base.clone().add(Math.cos(ang) * 0.9, 0.1, Math.sin(ang) * 0.9), c,
                            Color.fromRGB(0xFFE066), 1.1f);
                }
            }
            case SCARLET -> {
                for (int k = 0; k < 2; k++) {
                    double ang = t * 1.4 + k * Math.PI;
                    Fx.dust(base.clone().add(Math.cos(ang) * 0.65, 1.1 + Math.sin(t * 2 + k) * 0.25,
                            Math.sin(ang) * 0.65), c, Color.fromRGB(0x5A0018), 1.1f);
                }
                if (ticks % 10 == 0) {
                    w.spawnParticle(Particle.WITCH, base.clone().add(0, 1.2, 0), 3, 0.4, 0.5, 0.4, 0.02);
                }
            }
            case CYCLOPS -> {
                Location eye = p.getEyeLocation();
                Fx.dust(eye.clone().add(eye.getDirection().multiply(0.35)), c, WHITE, 0.55f);
            }
        }
    }

    // ---------------------------------------------------------------- Thor-Sturmflug / Spider-Man-Klettern

    private void stormFlightTick(Player p, HeroProfile profile) {
        Long until = flightUntil.get(p.getUniqueId());
        if (until == null) {
            return;
        }
        if (ticks >= until) {
            endStormFlight(p);
            return;
        }
        double speed = 0.4 + 0.2 * profile.get("flightspeed");
        p.setVelocity(p.getLocation().getDirection().multiply(speed));
        p.setFallDistance(0f);
        Location l = p.getLocation().add(0, 1, 0);
        Fx.dust(l, CYAN, WHITE, 1.4f);
        p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, l, 6, 0.3, 0.5, 0.3, 0.2);
        if (ticks % 5 == 0) {
            Fx.circle(l, Fx.basis(p.getLocation().getDirection())[0], Fx.basis(p.getLocation().getDirection())[1],
                    1.0, 14, CYAN, WHITE, 1.1f, 0);
        }
    }

    private void endStormFlight(Player p) {
        flightUntil.remove(p.getUniqueId());
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0, true, false, true));
        Fx.burst(p.getLocation().add(0, 1, 0), Particle.ELECTRIC_SPARK, 50, 0.5, 0.3);
        Fx.expandingRing(p.getLocation().add(0, 0.5, 0), 3, 8, CYAN, WHITE);
        if (manager != null) {
            manager.syncFlight(p);
        }
    }

    private void spiderTick(Player p, HeroProfile profile) {
        if (!profile.on("climb") || p.isOnGround() || p.isFlying() || !wallAhead(p)) {
            return;
        }
        Vector v = p.getVelocity();
        v.setY(p.isSneaking() ? 0.0 : 0.24);
        p.setVelocity(v);
        p.setFallDistance(0f);
    }

    private boolean wallAhead(Player p) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 1.0e-4) {
            return false;
        }
        dir.normalize().multiply(0.6);
        Location base = p.getLocation().add(dir);
        Block feet = base.getBlock();
        Block head = base.clone().add(0, 1, 0).getBlock();
        return !feet.isPassable() || !head.isPassable();
    }

    // ---------------------------------------------------------------- Auslösen (Taste F)

    /** Taste F (slot 1) oder Schleichen + F (slot 2). */
    public void trigger(Player p, HeroProfile profile, int slot) {
        Hero hero = profile.hero;
        long[] cd = cooldowns.computeIfAbsent(p.getUniqueId(), k -> new long[2]);
        long until = cd[slot - 1];
        if (until > ticks) {
            p.sendActionBar(Txt.c("Aufladen … " + String.format(Locale.ROOT, "%.1f", (until - ticks) / 20.0) + " s",
                    "#7FDBFF", true));
            return;
        }
        boolean ok = fire(p, profile, slot);
        if (ok) {
            cd[slot - 1] = ticks + (slot == 1 ? hero.cooldown1 : hero.cooldown2);
            p.sendActionBar(Txt.c("✦ " + hero.abilityName(slot).toUpperCase(), hero.color, true));
        }
    }

    private boolean fire(Player p, HeroProfile pr, int slot) {
        return switch (pr.hero) {
            case THOR -> slot == 1 ? thunder(p, pr) : stormFlight(p, pr);
            case LOKI -> slot == 1 ? blink(p, pr) : chaos(p, pr);
            case SPIDERMAN -> slot == 1 ? swing(p, pr) : webTrap(p);
            case CAPTAIN -> slot == 1 ? shieldThrow(p, pr) : shieldWall(p);
            case FALCON -> slot == 1 ? falconDash(p, pr) : redwing(p, pr);
            case STRANGE -> slot == 1 ? portal(p, pr) : timeStone(p, pr);
            case SCARLET -> slot == 1 ? chaosBolt(p, pr) : realityWarp(p, pr);
            case CYCLOPS -> cyclops(p, pr, slot == 2);
        };
    }

    // ---------------------------------------------------------------- Ziele

    private boolean fail(Player p, String text) {
        p.sendActionBar(Txt.c(text, "#FF5555", true));
        return false;
    }

    /** Gültiges Ziel laut config.yml (Monster, Spieler, Tiere). */
    private boolean isTarget(Entity e, Player caster) {
        if (!(e instanceof LivingEntity le) || e.equals(caster) || e instanceof ArmorStand || le.isDead()) {
            return false;
        }
        if (e instanceof Player other) {
            return plugin.getConfig().getBoolean("targets.players", true)
                    && other.getGameMode() != GameMode.SPECTATOR;
        }
        if (e instanceof Enemy) {
            return plugin.getConfig().getBoolean("targets.monsters", true);
        }
        return plugin.getConfig().getBoolean("targets.animals", false);
    }

    private List<LivingEntity> targetsAround(Player p, double radius) {
        List<LivingEntity> result = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(radius, radius, radius)) {
            if (isTarget(e, p) && e.getLocation().distanceSquared(p.getLocation()) <= radius * radius) {
                result.add((LivingEntity) e);
            }
        }
        result.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        return result;
    }

    private RayTraceResult trace(Player p, double range, double size) {
        Location eye = p.getEyeLocation();
        return p.getWorld().rayTrace(eye, eye.getDirection(), range, FluidCollisionMode.NEVER, true, size,
                e -> isTarget(e, p));
    }

    private Location handStart(Player p) {
        Location eye = p.getEyeLocation();
        return eye.clone().add(eye.getDirection().multiply(0.7)).subtract(0, 0.2, 0);
    }

    private boolean holdsShield(Player p) {
        return p.getInventory().getItemInMainHand().getType() == Material.SHIELD
                || p.getInventory().getItemInOffHand().getType() == Material.SHIELD;
    }

    // ================================================================ THOR

    private boolean thunder(Player p, HeroProfile pr) {
        int bolts = pr.get("bolts");
        List<Location> spots = new ArrayList<>();
        for (LivingEntity e : targetsAround(p, 20)) {
            if (e.getLocation().distanceSquared(p.getLocation()) < 9.0) {
                continue; // zu nah am Spieler
            }
            spots.add(e.getLocation());
            if (spots.size() >= bolts) {
                break;
            }
        }
        if (spots.isEmpty()) {
            Block target = p.getTargetBlockExact(24);
            Location at = target != null
                    ? target.getLocation().add(0.5, 1.0, 0.5)
                    : p.getEyeLocation().add(p.getLocation().getDirection().multiply(10));
            if (at.distanceSquared(p.getLocation()) >= 9.0) {
                spots.add(at);
            }
        }
        if (spots.isEmpty()) {
            return fail(p, "Kein Ziel in Reichweite");
        }
        Fx.helix(p::getLocation, 0.9, 2.2, 8, CYAN, WHITE);
        p.getWorld().playSound(p.getLocation(), Sound.ITEM_TRIDENT_THROW, 1f, 0.7f);
        for (int i = 0; i < spots.size(); i++) {
            final Location spot = spots.get(i);
            Bukkit.getScheduler().runTaskLater(plugin, () -> strike(spot), 4L + i * 3L);
        }
        return true;
    }

    private void strike(Location at) {
        World w = at.getWorld();
        w.strikeLightning(at);
        Fx.column(at, 24, Particle.ELECTRIC_SPARK);
        Fx.expandingRing(at.clone().add(0, 0.2, 0), 5, 8, CYAN, WHITE);
        Fx.burst(at.clone().add(0, 1, 0), Particle.ELECTRIC_SPARK, 60, 0.6, 0.4);
        Fx.sphere(at.clone().add(0, 1, 0), 1.2, 30, CYAN, WHITE);
    }

    private boolean stormFlight(Player p, HeroProfile pr) {
        if (!pr.on("flight")) {
            return fail(p, "Sturmflug ist deaktiviert");
        }
        flightUntil.put(p.getUniqueId(), ticks + pr.get("flighttime") * 20L);
        p.setAllowFlight(true);
        p.setVelocity(new Vector(0, 0.7, 0));
        Fx.expandingRing(p.getLocation().add(0, 0.2, 0), 4, 8, CYAN, WHITE);
        Fx.column(p.getLocation(), 6, Particle.ELECTRIC_SPARK);
        p.getWorld().strikeLightningEffect(p.getLocation());
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.8f, 1.5f);
        return true;
    }

    // ================================================================ LOKI

    private boolean blink(Player p, HeroProfile pr) {
        Location from = p.getLocation();
        Vector dir = from.getDirection().setY(0);
        if (dir.lengthSquared() < 1.0e-4) {
            return fail(p, "Blink blockiert");
        }
        dir.normalize();
        for (int d = pr.get("blink"); d >= 2; d--) {
            Location t = from.clone().add(dir.clone().multiply(d));
            if (!t.isChunkLoaded()) {
                continue;
            }
            Block feet = t.getBlock();
            Block head = t.clone().add(0, 1, 0).getBlock();
            Block ground = t.clone().add(0, -1, 0).getBlock();
            if (feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()
                    && ground.getType() != Material.LAVA && ground.getType() != Material.MAGMA_BLOCK) {
                Color green = Fx.rgb("#39FF88");
                Color dark = Fx.rgb("#003B1F");
                World world = from.getWorld();
                world.spawnParticle(Particle.REVERSE_PORTAL, from.clone().add(0, 1, 0), 80, 0.3, 0.7, 0.3, 0.4);
                Fx.sphere(from.clone().add(0, 1, 0), 1.0, 40, green, dark);
                Fx.beam(from.clone().add(0, 1, 0), t.clone().add(0, 1, 0), green, dark, 1.3f, Particle.WITCH);
                if (manager != null) {
                    manager.removeTag(p);
                }
                p.teleport(t);
                p.setFallDistance(0f);
                if (manager != null) {
                    Bukkit.getScheduler().runTask(plugin, () -> manager.ensureTag(p));
                }
                world.spawnParticle(Particle.PORTAL, t.clone().add(0, 1, 0), 80, 0.3, 0.7, 0.3, 0.6);
                Fx.expandingRing(t.clone().add(0, 0.2, 0), 3, 8, green, dark);
                Fx.helix(() -> t, 0.8, 2.0, 10, green, Color.WHITE);
                world.playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.4f);
                world.playSound(t, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
                return true;
            }
        }
        return fail(p, "Blink blockiert");
    }

    private boolean chaos(Player p, HeroProfile pr) {
        int radius = pr.get("chaosradius");
        int duration = pr.get("chaosduration") * 20;
        Color green = Fx.rgb("#39FF88");
        Color dark = Fx.rgb("#003B1F");
        for (LivingEntity e : targetsAround(p, radius)) {
            e.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, duration, 0, true, true, true));
            e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, duration, 1, true, true, true));
            e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, duration, 0, true, false, false));
            Fx.beam(p.getLocation().add(0, 1.2, 0), e.getLocation().add(0, 1, 0), green, dark, 1.1f, Particle.WITCH);
        }
        Location c = p.getLocation().add(0, 1, 0);
        for (int i = 0; i < 3; i++) {
            final int delay = i * 4;
            final double h = i * 0.9;
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> Fx.expandingRing(c.clone().add(0, h - 0.8, 0), radius, 12, green, dark), delay);
        }
        p.getWorld().spawnParticle(Particle.WITCH, c, 150, radius / 2.5, 1.0, radius / 2.5, 0.1);
        Fx.sphere(c, 1.5, 60, green, Color.WHITE);
        p.getWorld().playSound(c, Sound.ENTITY_EVOKER_CAST_SPELL, 1f, 0.8f);
        p.getWorld().playSound(c, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1f, 1.1f);
        return true;
    }

    // ================================================================ SPIDER-MAN

    private boolean swing(Player p, HeroProfile pr) {
        double power = 0.9 + 0.3 * pr.get("swing");
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        RayTraceResult hit = p.getWorld().rayTraceBlocks(eye, dir, 20, FluidCollisionMode.NEVER, true);
        Location anchor = hit != null
                ? hit.getHitPosition().toLocation(p.getWorld())
                : eye.clone().add(dir.clone().multiply(14)).add(0, 3, 0);
        Fx.beam(handStart(p), anchor, Color.WHITE, Color.fromRGB(0xB0B8C0), 0.8f, Particle.CRIT);
        p.setVelocity(dir.multiply(power).add(new Vector(0, 0.35, 0)));
        p.setFallDistance(0f);
        Fx.trail(p, 12, Fx.rgb("#FF3B4E"), Color.WHITE, Particle.CLOUD);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 1f, 1.3f);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_FISHING_BOBBER_THROW, 1f, 1.6f);
        return true;
    }

    private boolean webTrap(Player p) {
        int count = 0;
        for (LivingEntity e : targetsAround(p, 14)) {
            e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 3, true, true, true));
            e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 120, 0, true, true, true));
            Location at = e.getLocation().add(0, 1, 0);
            Fx.beam(handStart(p), at, Color.WHITE, Color.fromRGB(0xB0B8C0), 0.9f, null);
            e.getWorld().spawnParticle(Particle.BLOCK, at, 50, 0.4, 0.7, 0.4, 0,
                    Material.COBWEB.createBlockData());
            Fx.sphere(at, 0.9, 30, Color.WHITE, Color.fromRGB(0xB0B8C0));
            if (++count >= 3) {
                break;
            }
        }
        if (count == 0) {
            return fail(p, "Niemand in Reichweite");
        }
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_FISHING_BOBBER_THROW, 1f, 1.4f);
        return true;
    }

    // ================================================================ CAPTAIN AMERICA

    private boolean shieldThrow(Player p, HeroProfile pr) {
        final double damage = pr.get("shielddamage");
        final Vector dir = p.getEyeLocation().getDirection().normalize();
        final Vector[] basis = Fx.basis(dir);
        final Location pos = p.getEyeLocation().add(dir.clone().multiply(0.8));
        final World w = p.getWorld();
        final Set<UUID> hit = new HashSet<>();
        final Color blue = Fx.rgb("#4DA3FF");
        w.playSound(p.getLocation(), Sound.ITEM_TRIDENT_THROW, 1f, 0.9f);
        new BukkitRunnable() {
            private int t = 0;

            @Override
            public void run() {
                pos.add(dir.clone().multiply(1.3));
                if (!pos.getBlock().isPassable() || !p.isOnline()) {
                    w.spawnParticle(Particle.CRIT, pos, 25, 0.2, 0.2, 0.2, 0.3);
                    w.playSound(pos, Sound.ITEM_SHIELD_BLOCK, 1f, 1.2f);
                    cancel();
                    return;
                }
                Fx.circle(pos, basis[0], basis[1], 0.65, 14, blue, WHITE, 1.3f, t * 0.8);
                Fx.circle(pos, basis[0], basis[1], 0.3, 8, WHITE, blue, 1.0f, -t * 0.8);
                w.spawnParticle(Particle.CRIT, pos, 2, 0.1, 0.1, 0.1, 0.05);
                for (Entity e : w.getNearbyEntities(pos, 1.2, 1.2, 1.2)) {
                    if (isTarget(e, p) && hit.add(e.getUniqueId())) {
                        LivingEntity target = (LivingEntity) e;
                        target.damage(damage, p);
                        target.setVelocity(dir.clone().multiply(0.8).setY(0.3));
                        w.spawnParticle(Particle.CRIT, target.getEyeLocation(), 30, 0.3, 0.3, 0.3, 0.4);
                        w.playSound(target.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1f, 0.8f);
                    }
                }
                if (++t >= 9) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    private boolean shieldWall(Player p) {
        Color blue = Fx.rgb("#4DA3FF");
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 2, true, true, true));
        Location c = p.getLocation().add(0, 1, 0);
        for (LivingEntity e : targetsAround(p, 5)) {
            Vector away = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
            if (away.lengthSquared() < 1.0e-4) {
                away = new Vector(0, 0, 1);
            }
            e.setVelocity(away.normalize().multiply(0.9).setY(0.3));
        }
        for (int i = 0; i < 3; i++) {
            final double h = i * 0.8 - 0.8;
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> Fx.expandingRing(c.clone().add(0, h, 0), 5, 8, blue, Color.WHITE), i * 3L);
        }
        Fx.sphere(c, 1.6, 60, blue, Color.WHITE);
        p.getWorld().spawnParticle(Particle.CRIT, c, 60, 0.8, 0.8, 0.8, 0.3);
        p.getWorld().playSound(c, Sound.ITEM_SHIELD_BLOCK, 1f, 0.6f);
        return true;
    }

    // ================================================================ FALCON

    private boolean falconDash(Player p, HeroProfile pr) {
        double strength = 0.9 + 0.3 * pr.get("dash");
        p.setVelocity(p.getLocation().getDirection().normalize().multiply(strength));
        p.setFallDistance(0f);
        Color orange = Fx.rgb("#FF9F1C");
        Fx.trail(p, 12, orange, Color.WHITE, Particle.CLOUD);
        Fx.expandingRing(p.getLocation().add(0, 0.5, 0), 2.5, 6, orange, Color.WHITE);
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, 1, 0), 30, 0.4, 0.5, 0.4, 0.08);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.2f);
        return true;
    }

    private boolean redwing(Player p, HeroProfile pr) {
        RayTraceResult result = trace(p, 40, 0.6);
        if (result == null || !(result.getHitEntity() instanceof LivingEntity target)) {
            return fail(p, "Kein Ziel im Fadenkreuz");
        }
        target.damage(pr.get("redwing"), p);
        target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 120, 0, true, false, false));
        Color red = Color.fromRGB(0xFF2020);
        Fx.beam(handStart(p), target.getEyeLocation(), red, Color.fromRGB(0xFF9F1C), 1.3f, Particle.END_ROD);
        Fx.sphere(target.getEyeLocation(), 0.9, 30, red, Color.WHITE);
        target.getWorld().spawnParticle(Particle.CRIT, target.getEyeLocation(), 25, 0.3, 0.3, 0.3, 0.3);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1.3f);
        return true;
    }

    // ================================================================ DOCTOR STRANGE

    private boolean portal(Player p, HeroProfile pr) {
        double range = pr.get("range");
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        RayTraceResult hit = w.rayTraceBlocks(eye, dir, range, FluidCollisionMode.NEVER, true);

        Location feet;
        if (hit != null && hit.getHitBlockFace() == org.bukkit.block.BlockFace.UP) {
            feet = hit.getHitPosition().toLocation(w);
        } else {
            Location eyeTarget = hit != null
                    ? hit.getHitPosition().toLocation(w)
                    : eye.clone().add(dir.clone().multiply(range));
            feet = eyeTarget.subtract(0, p.getEyeHeight(), 0);
        }
        feet.setYaw(eye.getYaw());
        feet.setPitch(eye.getPitch());

        Location safe = null;
        for (int i = 0; i < 8; i++) {
            if (feet.getBlock().isPassable()
                    && feet.clone().add(0, 1, 0).getBlock().isPassable()
                    && feet.clone().add(0, 1.8, 0).getBlock().isPassable()) {
                safe = feet;
                break;
            }
            feet = feet.clone().subtract(dir.clone().multiply(0.5));
        }
        if (safe == null) {
            return fail(p, "Dort ist kein Platz für ein Portal");
        }

        Color orange = Fx.rgb("#FFB000");
        Color gold = Fx.rgb("#FFE066");
        Location from = p.getLocation();
        Fx.portal(from.clone().add(dir.clone().setY(0).multiply(1.0)).add(0, 1, 0), dir, 14, orange, gold);
        Fx.beam(from.clone().add(0, 1, 0), safe.clone().add(0, 1, 0), orange, gold, 1.2f, Particle.FLAME);
        if (manager != null) {
            manager.removeTag(p);
        }
        p.teleport(safe);
        p.setFallDistance(0f);
        if (manager != null) {
            Bukkit.getScheduler().runTask(plugin, () -> manager.ensureTag(p));
        }
        final Location dest = safe;
        Fx.portal(dest.clone().add(0, 1, 0), dir, 14, orange, gold);
        w.spawnParticle(Particle.FLAME, dest.clone().add(0, 1, 0), 60, 0.5, 0.8, 0.5, 0.08);
        w.playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.8f);
        w.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
        w.playSound(dest, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.6f);
        return true;
    }

    private boolean timeStone(Player p, HeroProfile pr) {
        double radius = pr.get("freezeradius");
        int duration = pr.get("freezetime") * 20;
        int count = 0;
        for (LivingEntity e : targetsAround(p, radius)) {
            e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 9, false, true, true));
            e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, duration, 0, false, false, false));
            Fx.sphere(e.getLocation().add(0, 1, 0), 0.8, 24, Fx.rgb("#39FF88"), Color.WHITE);
            count++;
        }
        if (count == 0) {
            return fail(p, "Niemand in Reichweite");
        }
        Location c = p.getLocation().add(0, 0.15, 0);
        Color green = Fx.rgb("#39FF88");
        Color dark = Fx.rgb("#0B5A2E");
        Fx.clock(c, radius, Math.min(duration, 60), green, dark);
        Fx.expandingRing(c, radius, 10, green, Color.WHITE);
        Fx.helix(p::getLocation, 1.0, 2.4, 20, green, Color.WHITE);
        p.getWorld().playSound(c, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.7f);
        p.getWorld().playSound(c, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.5f);
        return true;
    }

    // ================================================================ SCARLET WITCH

    private boolean chaosBolt(Player p, HeroProfile pr) {
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        RayTraceResult result = trace(p, 30, 0.5);
        Location end = result != null
                ? result.getHitPosition().toLocation(w)
                : eye.clone().add(dir.clone().multiply(30));
        Color red = Fx.rgb("#FF2D55");
        Color dark = Color.fromRGB(0x5A0018);
        Fx.beam(handStart(p), end, red, dark, 1.6f, Particle.WITCH);
        if (result != null && result.getHitEntity() instanceof LivingEntity target) {
            target.damage(pr.get("boltdamage"), p);
            target.setVelocity(dir.clone().multiply(0.9).setY(0.4));
        }
        w.spawnParticle(Particle.EXPLOSION, end, 1, 0, 0, 0, 0);
        w.spawnParticle(Particle.WITCH, end, 40, 0.5, 0.5, 0.5, 0.2);
        Fx.sphere(end, 1.1, 40, red, Color.WHITE);
        Fx.expandingRing(end.clone().add(0, 0.1, 0), 3, 8, red, dark);
        w.playSound(p.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1f, 0.8f);
        w.playSound(end, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 0.7f);
        return true;
    }

    private boolean realityWarp(Player p, HeroProfile pr) {
        double radius = pr.get("warpradius");
        double damage = pr.get("warpdamage");
        Location center = p.getLocation();
        int count = 0;
        for (LivingEntity target : targetsAround(p, radius)) {
            Vector away = target.getLocation().toVector().subtract(center.toVector());
            away.setY(0);
            if (away.lengthSquared() < 1.0e-4) {
                away = new Vector(0, 0, 1);
            } else {
                away.normalize();
            }
            target.setVelocity(away.multiply(1.2).setY(0.7));
            if (damage > 0) {
                target.damage(damage, p);
            }
            count++;
        }
        if (count == 0) {
            return fail(p, "Niemand in Reichweite");
        }
        Color red = Fx.rgb("#FF2D55");
        Color dark = Color.fromRGB(0x5A0018);
        for (int i = 0; i < 3; i++) {
            final double h = 0.2 + i * 0.9;
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> Fx.expandingRing(center.clone().add(0, h, 0), radius, 12, red, dark), i * 3L);
        }
        Fx.sphere(center.clone().add(0, 1, 0), 2.0, 80, red, dark);
        World w = p.getWorld();
        w.spawnParticle(Particle.WITCH, center.clone().add(0, 1, 0), 120, radius / 3, 1.0, radius / 3, 0.2);
        w.spawnParticle(Particle.EXPLOSION, center.clone().add(0, 1, 0), 3, 0.5, 0.5, 0.5, 0);
        w.playSound(center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f, 1.4f);
        w.playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.6f, 1.5f);
        return true;
    }

    // ================================================================ CYCLOPS

    private boolean cyclops(Player p, HeroProfile pr, boolean power) {
        double range = power ? 50 : 40;
        double damage = pr.get(power ? "powerdamage" : "beamdamage");
        double width = power ? 1.2 : 0.5;

        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();

        RayTraceResult blockHit = w.rayTraceBlocks(eye, dir, range, FluidCollisionMode.NEVER, true);
        double length = blockHit != null ? blockHit.getHitPosition().distance(eye.toVector()) : range;

        Set<UUID> alreadyHit = new HashSet<>();
        boolean stopped = false;
        outer:
        for (double t = 0.5; t <= length; t += 0.5) {
            Location point = eye.clone().add(dir.clone().multiply(t));
            for (Entity e : w.getNearbyEntities(point, width, width, width)) {
                if (!isTarget(e, p) || !alreadyHit.add(e.getUniqueId())) {
                    continue;
                }
                LivingEntity target = (LivingEntity) e;
                target.damage(damage, p);
                target.setVelocity(target.getVelocity().add(dir.clone().multiply(power ? 1.4 : 0.5)));
                w.spawnParticle(Particle.FLAME, target.getEyeLocation(), 20, 0.3, 0.3, 0.3, 0.05);
                if (!power) {
                    length = t;
                    stopped = true;
                    break outer;
                }
            }
        }

        final double len = length;
        Location end = eye.clone().add(dir.clone().multiply(len));
        Color red = Fx.rgb("#FF1E1E");
        Color dark = Color.fromRGB(0x600000);
        Fx.beam(handStart(p), end, red, dark, power ? 2.2f : 1.4f, power ? Particle.FLAME : Particle.END_ROD);
        if (power) {
            Vector[] basis = Fx.basis(dir);
            for (double d = 2; d < len; d += 2.5) {
                Fx.circle(eye.clone().add(dir.clone().multiply(d)), basis[0], basis[1], 0.7, 12, red, Color.WHITE,
                        1.2f, d);
            }
            Fx.expandingRing(end.clone().add(0, 0.1, 0), 4, 8, red, dark);
            Fx.sphere(end, 1.6, 60, red, Color.WHITE);
            w.spawnParticle(Particle.EXPLOSION, end, 3, 0.4, 0.4, 0.4, 0);
        } else {
            w.spawnParticle(Particle.FLAME, end, 14, 0.2, 0.2, 0.2, 0.03);
            Fx.sphere(end, 0.6, 20, red, Color.WHITE);
        }

        if (pr.on("breakblocks") && !stopped && blockHit != null && blockHit.getHitBlock() != null) {
            Block block = blockHit.getHitBlock();
            float hardness = block.getType().getHardness();
            if (hardness >= 0 && hardness <= 3.0f) {
                block.breakNaturally();
            }
        }

        if (power) {
            w.playSound(p.getLocation(), Sound.ENTITY_WITHER_SHOOT, 1f, 0.8f);
            w.playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.7f, 1.2f);
        } else {
            w.playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 1.6f);
        }
        return true;
    }
}
