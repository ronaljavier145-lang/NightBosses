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
        items = new ItemMenu(this);
        editor = new Editor(this, text, store, items, this::summonHere);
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
        if (fight.active() || !schedule.due()
                || Bukkit.getOnlinePlayers().size() < getConfig().getInt("min-players")) {
            return;
        }
        List<Boss> pool = store.all().stream().filter(b -> b.scheduled).toList();
        if (!pool.isEmpty()) {
            start(pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
        }
    }

    private boolean peaceful(World world) {
        if (world.getDifficulty() != Difficulty.PEACEFUL) {
            return false;
        }
        getLogger().warning("El mundo " + world.getName() + " está en pacífico: los jefes no pueden aparecer.");
        return true;
    }

    private boolean start(Boss boss) {
        schedule.reset();
        Location spot = boss.spot();
        Location target = spot != null ? spot : randomSpot();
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
        schedule.reset();
        Location front = player.getLocation().add(player.getLocation().getDirection().setY(0).multiply(5));
        boolean free = front.getBlock().isPassable() && front.clone().add(0, 1, 0).getBlock().isPassable();
        fight.start(boss, (free ? front : player.getLocation()).toCenterLocation(), 3);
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
                String next = schedule.next();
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
            options = admin ? List.of("top", "editar", "spawn", "aqui", "llave", "arma", "armadura", "stop", "reload") : List.of("top");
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
