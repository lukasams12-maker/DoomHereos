package com.doommod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * /hero (Alias /doom) - nur für OPs (Berechtigung doom.admin).
 * /hero, /hero menu, /hero off|items|status [Spieler], /hero reload,
 * /hero &lt;held&gt; [Spieler] [einstellung=wert ...].
 */
public final class HeroCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUB = List.of("menu", "off", "items", "status", "reload");

    private final JavaPlugin plugin;
    private final HeroManager manager;
    private final Menu menu;

    public HeroCommand(JavaPlugin plugin, HeroManager manager, Menu menu) {
        this.plugin = plugin;
        this.manager = manager;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("doom.admin")) {
            sender.sendMessage(Txt.prefixed("Dieser Befehl ist nur für Operatoren."));
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (sender instanceof Player p) {
                menu.openMain(p);
            } else {
                sender.sendMessage(Txt.prefixed("Das Menü gibt es nur für Spieler. Nutze /hero <held> <Spieler>."));
            }
            return true;
        }

        String first = args[0].toLowerCase(Locale.ROOT);
        switch (first) {
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage(Txt.prefixed("Einstellungen neu geladen."));
            }
            case "off", "none", "remove" -> {
                Player target = target(sender, args, 1);
                if (target != null) {
                    boolean done = manager.deactivate(target);
                    sender.sendMessage(Txt.prefixed(done
                            ? "Kräfte von " + target.getName() + " beendet."
                            : target.getName() + " hat keine Kräfte."));
                }
            }
            case "items" -> {
                Player target = target(sender, args, 1);
                if (target != null) {
                    sender.sendMessage(Txt.prefixed(manager.regive(target)
                            ? "Ausrüstung für " + target.getName() + " verteilt."
                            : target.getName() + " hat keinen Helden."));
                }
            }
            case "status" -> {
                Player target = target(sender, args, 1);
                if (target != null) {
                    status(sender, target);
                }
            }
            default -> give(sender, first, args);
        }
        return true;
    }

    private void give(CommandSender sender, String heroInput, String[] args) {
        Optional<Hero> hero = Hero.byId(heroInput);
        if (hero.isEmpty()) {
            sender.sendMessage(Txt.prefixed("Unbekannt. Helden: thor, loki, spiderman, captain, falcon, strange, scarlet, cyclops."));
            return;
        }
        Player target = target(sender, args, 1);
        if (target == null) {
            return;
        }
        int settingsFrom = (args.length > 1 && !args[1].contains("=")) ? 2 : 1;
        HeroProfile old = manager.store().get(target.getUniqueId());
        HeroProfile profile = (old != null && old.hero == hero.get()) ? old.copy() : new HeroProfile(hero.get());
        if (args.length > settingsFrom) {
            profile.parse(String.join(" ", Arrays.copyOfRange(args, settingsFrom, args.length)));
        }
        manager.activate(target, profile);
        if (!target.equals(sender)) {
            sender.sendMessage(Txt.prefixed(target.getName() + " ist jetzt " + hero.get().displayName + "."));
        }
    }

    /** Ziel-Spieler: args[index] (falls vorhanden und keine Einstellung), sonst der Absender selbst. */
    private Player target(CommandSender sender, String[] args, int index) {
        if (args.length > index && !args[index].contains("=")) {
            Player target = Bukkit.getPlayerExact(args[index]);
            if (target == null) {
                sender.sendMessage(Txt.prefixed("Spieler nicht gefunden: " + args[index]));
            }
            return target;
        }
        if (sender instanceof Player self) {
            return self;
        }
        sender.sendMessage(Txt.prefixed("Von der Konsole bitte einen Spieler angeben."));
        return null;
    }

    private void status(CommandSender sender, Player target) {
        HeroProfile profile = manager.store().get(target.getUniqueId());
        if (profile == null) {
            sender.sendMessage(Txt.prefixed(target.getName() + " hat keinen Helden."));
            return;
        }
        StringBuilder sb = new StringBuilder(target.getName()).append(" = ").append(profile.hero.displayName).append(": ");
        for (Hero.Setting s : profile.hero.settings) {
            sb.append(s.key()).append('=').append(profile.get(s.key())).append(' ');
        }
        sender.sendMessage(Txt.prefixed(sb.toString().trim()));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("doom.admin")) {
            return out;
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (Hero h : Hero.values()) {
                if (h.id.startsWith(prefix)) {
                    out.add(h.id);
                }
            }
            for (String s : SUB) {
                if (s.startsWith(prefix)) {
                    out.add(s);
                }
            }
        } else if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    out.add(p.getName());
                }
            }
            Optional<Hero> hero = Hero.byId(args[0]);
            if (hero.isPresent()) {
                for (Hero.Setting s : hero.get().settings) {
                    if ((s.key() + "=").startsWith(prefix)) {
                        out.add(s.key() + "=");
                    }
                }
            }
        } else if (args.length >= 3) {
            Optional<Hero> hero = Hero.byId(args[0]);
            if (hero.isPresent()) {
                String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
                for (Hero.Setting s : hero.get().settings) {
                    if ((s.key() + "=").startsWith(prefix)) {
                        out.add(s.key() + "=");
                    }
                }
            }
        }
        return out;
    }
}
