package net.nightfox.nightbosses;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class NightBossesPlugin extends JavaPlugin {

    private Text text;
    private Schedule schedule;
    private BossStore store;
    private Stats stats;
    private Fight fight;
    private ItemMenu items;
    private Editor editor;
    private Items weapons;
    private Chests chests;
    private Zones zones;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        text = new Text(this);
        schedule = new Schedule(this);
        store = new BossStore(this);
        store.load();
        stats = new Stats(this);
        Pack pack = new Pack(this);
        if (!new File(getDataFolder(), "NightBosses-pack.zip").exists()) {
            saveResource("NightBosses-pack.zip", false);
        }
        weapons = new Items(this, text, pack, store, this::summonHere);
        chests = new Chests(this, text, pack);
        fight = new Fight(this, text, new Fx(this), stats, pack, weapons, chests);
        getServer().getPluginManager().registerEvents(chests, this);
        getServer().getPluginManager().registerEvents(weapons, this);
        getServer().getPluginManager().registerEvents(pack, this);
        Bukkit.getOnlinePlayers().forEach(pack::send);
        zones = new Zones(this, text);
        zones.watch(store, fight::fighting);
        items = new ItemMenu(this);

        getServer().getPluginManager().registerEvents(zones, this);
        editor = new Editor(this, text, store, items, this::summonHere, zones, this::setSchedule);
        getServer().getPluginManager().registerEvents(fight, this);
        getServer().getPluginManager().registerEvents(items, this);
        getServer().getPluginManager().registerEvents(editor, this);
        Bukkit.getScheduler().runTaskTimer(this, this::second, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, weapons::aura, 20L, 3L);
}

    @Override
    public void onDisable() {
        editor.closeAll();
        items.closeAll();
        fight.stop();
        chests.closeAll();
        weapons.clear();
    }

    private void second() {
        Bukkit.getOnlinePlayers().forEach(weapons::bonus);
        zones.tick();
        if (fight.active()) {
            return;
        }
        List<Boss> own = store.all().stream().filter(b -> b.scheduled && b.ownSchedule()).toList();
        List<Boss> pool = own.stream().filter(b -> schedule.due(b.id, b.rule())).toList();
        if (schedule.due(Schedule.GENERAL, schedule.general()) && pool.isEmpty()) {
            pool = store.all().stream().filter(b -> b.scheduled && !b.ownSchedule()).toList();
        }
        if (!pool.isEmpty() && Bukkit.getOnlinePlayers().size() >= getConfig().getInt("min-players")) {
            start(pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
        }
    }

    private String nextSpawn() {
        long best = Long.MAX_VALUE;
        for (Boss boss : store.all()) {
            if (boss.scheduled) {
                best = Math.min(best, boss.ownSchedule() ? schedule.waiting(boss.id, boss.rule())
                        : schedule.waiting(Schedule.GENERAL, schedule.general()));
            }
        }
        return best == Long.MAX_VALUE ? null : Schedule.pretty(best);
    }

    private void restart(Boss boss) {
        schedule.reset(boss.ownSchedule() ? boss.id : Schedule.GENERAL);
    }

    private boolean peaceful(World world) {
        if (world.getDifficulty() != Difficulty.PEACEFUL) {
            return false;
        }
        getLogger().warning("El mundo " + world.getName() + " está en pacífico: los jefes no pueden aparecer.");
        return true;
    }

    private boolean start(Boss boss) {
        restart(boss);
        Location spot = boss.spot();
        Location target = spot != null && boss.inZone(spot) ? spot : boss.randomInZone();
        if (target == null) {
            target = randomSpot();
        }
        if (peaceful(target.getWorld())) {
            return false;
        }
        fight.start(boss, target, getConfig().getInt("warning-seconds"));
        return true;
    }

    private boolean summonHere(Player player, Boss boss) {
        if (fight.active()) {
            text.send(player, "running");
            return false;
        }
        if (peaceful(player.getWorld())) {
            text.send(player, "peaceful");
            return false;
        }
        if (!boss.inZone(player.getLocation())) {
            text.send(player, "outside-zone", "zone", boss.zoneText());
            return false;
        }
        restart(boss);
        Location front = player.getLocation().add(player.getLocation().getDirection().setY(0).multiply(5));
        boolean free = front.getBlock().isPassable() && front.clone().add(0, 1, 0).getBlock().isPassable();
        fight.start(boss, (free && boss.inZone(front) ? front : player.getLocation()).toCenterLocation(), 3);
        return true;
    }

    private void give(CommandSender sender, String[] args, boolean key) {
        Boss boss = null;
        Items.Weapon weapon = null;
        if (args.length > 1) {
            String what = args[1].toLowerCase(Locale.ROOT);
            boss = key ? store.get(what) : null;
            for (Items.Weapon w : Items.Weapon.values()) {
                if (!key && w.name().equalsIgnoreCase(what)) {
                    weapon = w;
                }
            }
        }
        if (boss == null && weapon == null) {
            text.send(sender, key ? "unknown" : "unknown-weapon", "list",
                    key ? ids() : "maza, espada, cuerno, baculo");
            return;
        }
        Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2])
                : sender instanceof Player self ? self : null;
        if (target == null) {
            text.send(sender, "offline");
            return;
        }
        int amount = 1;
        if (args.length > 3) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
            } catch (NumberFormatException ignored) {
            }
        }
        for (int i = 0; i < amount; i++) {
            target.getInventory().addItem(key ? weapons.key(boss) : weapons.weapon(weapon)).values()
                    .forEach(rest -> target.getWorld().dropItem(target.getLocation(), rest)
                            .setOwner(target.getUniqueId()));
        }
        text.send(sender, "given", "player", target.getName(), "amount", amount);
    }

    private Boss named(CommandSender sender, String[] args) {
        Boss boss = args.length > 1 ? store.get(args[1].toLowerCase(Locale.ROOT)) : null;
        if (boss == null) {
            text.send(sender, "unknown", "list", ids());
        }
        return boss;
    }

    private void spawnPoint(CommandSender sender, String sub, String[] args) {
        Boss boss = named(sender, args);
        if (boss == null) {
            return;
        }
        if (sub.equals("delspawn")) {
            boss.setSpot(null);
            text.send(sender, "spot-removed", "boss", boss.name);
        } else if (sender instanceof Player player) {
            boss.setSpot(player.getLocation());
            text.send(sender, "spot-set");
            if (!boss.inZone(player.getLocation())) {
                text.send(sender, "spot-outside");
            }
        } else {
            text.send(sender, "player-only");
            return;
        }
        store.save();
    }

    private void zone(CommandSender sender, String sub, String[] args) {
        if (sub.equals("wand")) {
            if (sender instanceof Player player) {
                zones.give(player);
            } else {
                text.send(sender, "player-only");
            }
            return;
        }
        Boss boss = named(sender, args);
        if (boss == null) {
            return;
        }
        if (args.length > 2 && args[2].equalsIgnoreCase("quitar")) {
            boss.setZone(null, null);
            text.send(sender, "zone-removed", "boss", boss.name);
            store.save();
        } else if (args.length > 2) {
            if (zones.option(sender, boss, List.of(args).subList(2, args.length))) {
                store.save();
            }
        } else if (!(sender instanceof Player player)) {
            text.send(sender, "player-only");
        } else if (zones.assign(player, boss)) {
            store.save();
        }
    }

    private void timetable(CommandSender sender, String[] args) {
        boolean general = args.length > 1 && args[1].equalsIgnoreCase("general");
        Boss boss = general ? null : named(sender, args);
        if (!general && boss == null) {
            return;
        }
        List<String> rest = List.of(args).subList(2, args.length);
        if (general) {
            Schedule.Rule rule = schedule.general();
            List<String> times = new ArrayList<>(rule.times());
            List<String> days = new ArrayList<>(rule.days());
            int every = change(sender, rest, rule.every(), times, days);
            if (every < 0) {
                return;
            }
            if (!rest.isEmpty()) {
                getConfig().set("schedule.every-minutes", every);
                getConfig().set("schedule.times", times);
                getConfig().set("schedule.days", days);
                saveConfig();
                schedule.reset(Schedule.GENERAL);
            }
            report(sender, "general", new Schedule.Rule(every, times, days));
        } else {
            if (!rest.isEmpty() && !setSchedule(sender, boss, rest)) {
                return;
            }
            if (boss.ownSchedule()) {
                report(sender, boss.name, boss.rule());
            } else {
                text.send(sender, "schedule-general", "boss", boss.name);
            }
        }
    }

    private boolean setSchedule(CommandSender sender, Boss boss, List<String> words) {
        List<String> times = new ArrayList<>(boss.times);
        List<String> days = new ArrayList<>(boss.days);
        int every = change(sender, words, boss.every, times, days);
        if (every < 0) {
            return false;
        }
        boss.every = every;
        boss.times.clear();
        boss.times.addAll(times);
        boss.days.clear();
        boss.days.addAll(days);
        if (boss.ownSchedule()) {
            boss.scheduled = true;
        }
        schedule.reset(boss.id);
        store.save();
        return true;
    }

    private int change(CommandSender sender, List<String> words, int every, List<String> times, List<String> days) {
        if (words.isEmpty()) {
            return every;
        }
        String first = words.get(0).toLowerCase(Locale.ROOT);
        if (first.equals("quitar")) {
            times.clear();
            days.clear();
            return 0;
        }
        if (first.equals("cada")) {
            try {
                int minutes = Integer.parseInt(words.get(1));
                if (minutes > 0 && minutes <= 10080) {
                    times.clear();
                    return minutes;
                }
            } catch (RuntimeException ignored) {
            }
        } else if (first.equals("dias") || first.equals("días")) {
            List<String> chosen = words.subList(1, words.size());
            if (chosen.size() == 1 && chosen.get(0).equalsIgnoreCase("todos")) {
                days.clear();
                return every;
            }
            if (!chosen.isEmpty() && chosen.stream().allMatch(Schedule::day)) {
                days.clear();
                days.addAll(chosen.stream().map(d -> d.toLowerCase(Locale.ROOT)).toList());
                return every;
            }
        } else if (words.stream().allMatch(w -> Schedule.time(w) != null)) {
            times.clear();
            times.addAll(words);
            return 0;
        }
        text.send(sender, "schedule-help");
        return -1;
    }

    private void report(CommandSender sender, String name, Schedule.Rule rule) {
        String when = rule.every() > 0 ? "cada " + rule.every() + " min"
                : rule.times().isEmpty() ? "nunca" : String.join(", ", rule.times());
        if (rule.every() > 0 && !rule.times().isEmpty()) {
            when += " y a las " + String.join(", ", rule.times());
        }
        text.send(sender, "schedule-show", "boss", name, "when", when,
                "days", rule.days().isEmpty() ? "todos" : String.join(", ", rule.days()));
    }

    private Location randomSpot() {
        String name = getConfig().getString("area.world", "");
        World world = name == null || name.isEmpty() ? null : Bukkit.getWorld(name);
        int x;
        int z;
        if (world == null) {
            world = Bukkit.getWorlds().get(0);
            x = world.getSpawnLocation().getBlockX();
            z = world.getSpawnLocation().getBlockZ();
        } else {
            x = getConfig().getInt("area.x");
            z = getConfig().getInt("area.z");
        }
        int radius = Math.max(1, getConfig().getInt("area.radius"));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new Location(world, x + random.nextInt(-radius, radius + 1) + 0.5, 0,
                z + random.nextInt(-radius, radius + 1) + 0.5);
    }

    private String ids() {
        return String.join(", ", store.all().stream().map(b -> b.id).toList());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("info")) {
            Location at = fight.location();
            if (at != null) {
                text.send(sender, "current", "boss", fight.bossName(), "x", at.getBlockX(), "y", at.getBlockY(),
                        "z", at.getBlockZ());
            } else {
                String next = nextSpawn();
                text.send(sender, next == null ? "none" : "next", "time", next);
            }
            return true;
        }
        if (sub.equals("top")) {
            text.send(sender, "top-header");
            List<Stats.Entry> top = stats.top(10);
            for (int i = 0; i < top.size(); i++) {
                Stats.Entry entry = top.get(i);
                text.send(sender, "top-line", "place", i + 1, "player", entry.name(), "damage", entry.damage(),
                        "wins", entry.wins());
            }
            return true;
        }
        if (!sender.hasPermission("nightbosses.admin")) {
            text.send(sender, "no-permission");
            return true;
        }
        switch (sub) {
            case "editar" -> {
                if (sender instanceof Player player) {
                    editor.list(player);
                } else {
                    text.send(sender, "player-only");
                }
            }
            case "spawn", "aqui" -> {
                Boss boss = args.length > 1 ? store.get(args[1].toLowerCase(Locale.ROOT)) : null;
                if (boss == null) {
                    text.send(sender, "unknown", "list", ids());
                } else if (fight.active()) {
                    text.send(sender, "running");
                } else if (sub.equals("spawn")) {
                    if (!start(boss)) {
                        text.send(sender, "peaceful");
                    }
                } else if (sender instanceof Player player) {
                    summonHere(player, boss);
                } else {
                    text.send(sender, "player-only");
                }
            }
            case "armadura" -> {
                String set = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
                Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2])
                        : sender instanceof Player self ? self : null;
                if (!weapons.hasSet(set)) {
                    text.send(sender, "unknown-armor", "list", "rey, guardian, bestia, mago");
                } else if (target == null) {
                    text.send(sender, "offline");
                } else {
                    chests.give(target, weapons.armor(set));
                }
            }
            case "setspawn", "delspawn" -> spawnPoint(sender, sub, args);
            case "horario" -> timetable(sender, args);
            case "wand", "zona" -> zone(sender, sub, args);
            case "llave" -> give(sender, args, true);
            case "arma" -> give(sender, args, false);
            case "stop" -> {
                fight.stop();
                text.send(sender, "stopped");
            }
            case "reload" -> {
                editor.closeAll();
                items.closeAll();
                fight.stop();
                weapons.clear();
                reloadConfig();
                store.load();
                text.send(sender, "reloaded");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean admin = sender.hasPermission("nightbosses.admin");
        List<String> options = List.of();
        if (args.length == 1) {
            options = admin ? List.of("top", "editar", "spawn", "aqui", "setspawn", "delspawn", "horario", "wand",
                    "zona", "llave", "arma", "armadura", "stop", "reload") : List.of("top");
        } else if (args.length == 2 && admin && args[0].equalsIgnoreCase("horario")) {
            options = new ArrayList<>(store.all().stream().map(b -> b.id).toList());
            options.add("general");
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("horario")) {
            options = List.of("cada", "dias", "quitar", "18:00");
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("zona")) {
            options = List.of("inventario", "pvp", "construir", "volar", "efecto", "bloquear", "desbloquear", "activa", "info", "quitar");
        } else if (args.length == 4 && admin && args[0].equalsIgnoreCase("zona")) {
            options = switch (args[2].toLowerCase(Locale.ROOT)) {
                case "efecto" -> {
                    List<String> names = new ArrayList<>(Zones.effectNames());
                    names.add("quitar");
                    yield names;
                }
                case "activa" -> List.of("pelea", "siempre");
                case "desbloquear" -> List.of("todos");
                case "inventario", "pvp", "construir", "volar" -> List.of("si", "no");
                default -> List.of();
            };
        } else if (args.length == 2 && admin && (args[0].equalsIgnoreCase("setspawn")
                || args[0].equalsIgnoreCase("delspawn") || args[0].equalsIgnoreCase("zona"))) {
            options = store.all().stream().map(b -> b.id).toList();
        } else if (args.length == 2 && admin
                && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("aqui")
                || args[0].equalsIgnoreCase("llave"))) {
            options = store.all().stream().map(b -> b.id).toList();
        } else if (args.length == 2 && admin && args[0].equalsIgnoreCase("armadura")) {
            options = List.of("rey", "guardian", "bestia", "mago");
        } else if (args.length == 2 && admin && args[0].equalsIgnoreCase("arma")) {
            options = List.of("maza", "espada", "cuerno", "baculo");
        } else if (args.length == 3 && admin
                && (args[0].equalsIgnoreCase("llave") || args[0].equalsIgnoreCase("arma"))) {
            options = Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }
}
