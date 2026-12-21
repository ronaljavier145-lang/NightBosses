package net.nightfox.nightbosses;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

final class Zones implements Listener {

    private final JavaPlugin plugin;
    private final Text text;
    private final NamespacedKey key;
    private final Map<UUID, Location> first = new HashMap<>();
    private final Map<UUID, Location> second = new HashMap<>();
    private BossStore store;
    private Predicate<Boss> fighting;
    private int ticks;

    Zones(JavaPlugin plugin, Text text) {
        this.plugin = plugin;
        this.text = text;
        this.key = new NamespacedKey(plugin, "zone-wand");
    }

    void give(Player player) {
        ItemStack wand = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = wand.getItemMeta();
        meta.displayName(Text.of("&#FFD166&l✦ Varita de zona"));
        meta.lore(List.of(Text.of("&7Clic izquierdo: &fesquina 1"), Text.of("&7Clic derecho: &fesquina 2"),
                Text.of("&7Luego: &f/boss zona <jefe>")));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        wand.setItemMeta(meta);
        player.getInventory().addItem(wand);
        text.send(player, "wand");
    }

    boolean assign(Player player, Boss boss) {
        Location a = first.get(player.getUniqueId());
        Location b = second.get(player.getUniqueId());
        if (a == null || b == null || a.getWorld() != b.getWorld()) {
            text.send(player, "zone-missing");
            return false;
        }
        boss.setZone(a, b);
        text.send(player, "zone-set", "boss", boss.name, "zone", boss.zoneText());
        Location spot = boss.spot();
        if (spot != null && !boss.inZone(spot)) {
            text.send(player, "spot-outside");
        }
        outline(player, a, b);
        return true;
    }

    private void outline(Player player, Location a, Location b) {
        int minX = Math.min(a.getBlockX(), b.getBlockX());
        int maxX = Math.max(a.getBlockX(), b.getBlockX()) + 1;
        int minZ = Math.min(a.getBlockZ(), b.getBlockZ());
        int maxZ = Math.max(a.getBlockZ(), b.getBlockZ()) + 1;
        double y = Math.max(a.getBlockY(), b.getBlockY()) + 1.3;
        int step = Math.max(1, (maxX - minX + maxZ - minZ) / 150);
        Particle.DustOptions dust = new Particle.DustOptions(Color.FUCHSIA, 1.6f);
        for (int time = 0; time < 10; time++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline() || player.getWorld() != a.getWorld()) {
                    return;
                }
                for (int x = minX; x <= maxX; x += step) {
                    player.spawnParticle(Particle.DUST, x, y, minZ, 1, dust);
                    player.spawnParticle(Particle.DUST, x, y, maxZ, 1, dust);
                }
                for (int z = minZ; z <= maxZ; z += step) {
                    player.spawnParticle(Particle.DUST, minX, y, z, 1, dust);
                    player.spawnParticle(Particle.DUST, maxX, y, z, 1, dust);
                }
            }, time * 10L);
        }
    }

    record Effect(PotionEffectType type, int level, int every, int lasts) {
        String line() {
            return type.getKey().getKey() + " " + level + " " + every + " " + lasts;
        }
    }

    private static final Map<String, String> SPANISH = Map.ofEntries(
            Map.entry("velocidad", "speed"), Map.entry("lentitud", "slowness"), Map.entry("fuerza", "strength"),
            Map.entry("salto", "jump_boost"), Map.entry("ceguera", "blindness"), Map.entry("oscuridad", "darkness"),
            Map.entry("veneno", "poison"), Map.entry("debilidad", "weakness"), Map.entry("resistencia", "resistance"),
            Map.entry("regeneracion", "regeneration"), Map.entry("vision", "night_vision"),
            Map.entry("brillo", "glowing"), Map.entry("nausea", "nausea"), Map.entry("fuego", "fire_resistance"));

    static Effect parse(String line) {
        String[] parts = line.trim().toLowerCase(Locale.ROOT).split("\\s+");
        String name = SPANISH.getOrDefault(parts[0], parts[0]);
        NamespacedKey id = NamespacedKey.fromString(name);
        PotionEffectType type = id == null ? null : Registry.MOB_EFFECT.get(id);
        if (type == null || parts.length > 4) {
            return null;
        }
        try {
            int level = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            int every = parts.length > 2 ? Integer.parseInt(parts[2]) : 5;
            int lasts = parts.length > 3 ? Integer.parseInt(parts[3]) : every + 2;
            if (level < 1 || level > 10 || every < 1 || every > 3600 || lasts < 1 || lasts > 3600) {
                return null;
            }
            return new Effect(type, level, every, lasts);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static List<String> effectNames() {
        return SPANISH.keySet().stream().sorted().toList();
    }

    void watch(BossStore store, Predicate<Boss> fighting) {
        this.store = store;
        this.fighting = fighting;
    }

    private Boss zoneAt(Location at, Predicate<Boss> wants) {
        for (Boss boss : store.all()) {
            if (boss.zoneWorld() != null && boss.inZone(at) && (boss.always || fighting.test(boss))
                    && wants.test(boss)) {
                return boss;
            }
        }
        return null;
    }

    void tick() {
        ticks++;
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location at = player.getLocation();
            boolean playing = player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE;
            if (!playing || player.isDead()) {
                continue;
            }
            if (zoneAt(at, b -> !b.flight) != null) {
                player.setFlying(false);
                player.setGliding(false);
            }
            Boss boss = zoneAt(at, b -> !b.effects.isEmpty());
            if (boss == null) {
                continue;
            }
            for (String line : boss.effects) {
                Effect effect = parse(line);
                if (effect != null && ticks % effect.every() == 0) {
                    player.addPotionEffect(new PotionEffect(effect.type(), effect.lasts() * 20,
                            effect.level() - 1, true, true, true));
                }
            }
        }
    }

    boolean option(CommandSender sender, Boss boss, List<String> words) {
        String what = words.get(0).toLowerCase(Locale.ROOT);
        String value = words.size() > 1 ? words.get(1).toLowerCase(Locale.ROOT) : "";
        if (what.equals("efecto")) {
            if (value.equals("quitar")) {
                if (words.size() < 3 || words.get(2).equalsIgnoreCase("todos")) {
                    boss.effects.clear();
                } else {
                    Effect gone = parse(words.get(2));
                    if (gone == null) {
                        text.send(sender, "zone-help");
                        return false;
                    }
                    boss.effects.removeIf(l -> parse(l) != null && parse(l).type() == gone.type());
                }
            } else {
                Effect effect = words.size() > 1 ? parse(String.join(" ", words.subList(1, words.size()))) : null;
                if (effect == null) {
                    text.send(sender, "zone-help");
                    return false;
                }
                boss.effects.removeIf(l -> parse(l) != null && parse(l).type() == effect.type());
                boss.effects.add(effect.line());
            }
        } else if (what.equals("bloquear") || what.equals("desbloquear")) {
            boolean add = what.equals("bloquear");
            if (!add && value.equals("todos")) {
                boss.blocked.clear();
            } else {
                Material item = !value.isEmpty() ? Material.matchMaterial(value)
                        : sender instanceof Player player ? player.getInventory().getItemInMainHand().getType() : null;
                if (item == null || item.isAir() || !item.isItem()) {
                    text.send(sender, "unknown-item");
                    return false;
                }
                boss.blocked.remove(item.name());
                if (add) {
                    boss.blocked.add(item.name());
                }
            }
        } else if (what.equals("activa") && (value.equals("siempre") || value.equals("pelea"))) {
            boss.always = value.equals("siempre");
        } else if (value.equals("si") || value.equals("sí") || value.equals("no")) {
            boolean on = !value.equals("no");
            switch (what) {
                case "inventario" -> boss.keepInventory = on;
                case "pvp" -> boss.pvp = on;
                case "construir" -> boss.build = on;
                case "volar" -> boss.flight = on;
                default -> {
                    text.send(sender, "zone-help");
                    return false;
                }
            }
        } else if (!what.equals("info")) {
            text.send(sender, "zone-help");
            return false;
        }
        report(sender, boss);
        return true;
    }

    private void report(CommandSender sender, Boss boss) {
        text.send(sender, "zone-info", "boss", boss.name, "inventory", yes(boss.keepInventory), "pvp", yes(boss.pvp),
                "build", yes(boss.build), "fly", yes(boss.flight), "when", boss.always ? "siempre" : "en pelea",
                "effects", boss.effects.isEmpty() ? "ninguno" : String.join(", ", boss.effects),
                "blocked", boss.blocked.isEmpty() ? "ninguno" : String.join(", ", boss.blocked).toLowerCase(Locale.ROOT));
    }

    private static String yes(boolean value) {
        return value ? "sí" : "no";
    }

    private boolean banned(Player player, ItemStack stack, Location at) {
        if (stack == null || stack.getType().isAir()
                || player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) {
            return false;
        }
        String name = stack.getType().name();
        if (zoneAt(at, b -> b.blocked.contains(name)) == null) {
            return false;
        }
        text.send(player, "item-blocked");
        return true;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBanned(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL
                && banned(event.getPlayer(), event.getItem(), event.getPlayer().getLocation())) {
            event.setUseItemInHand(Event.Result.DENY);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        if (banned(event.getPlayer(), event.getItem(), event.getPlayer().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWeapon(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player
                && banned(player, player.getInventory().getItemInMainHand(), player.getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTotem(EntityResurrectEvent event) {
        if (event.getEntity() instanceof Player player
                && banned(player, new ItemStack(Material.TOTEM_OF_UNDYING), player.getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        if (zoneAt(event.getEntity().getLocation(), b -> b.keepInventory) != null) {
            event.setKeepInventory(true);
            event.setKeepLevel(true);
            event.setDroppedExp(0);
            event.getDrops().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFight(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Object source = event.getDamager() instanceof Projectile shot ? shot.getShooter() : event.getDamager();
        if (source instanceof Player attacker && attacker != victim
                && (zoneAt(victim.getLocation(), b -> !b.pvp) != null
                || zoneAt(attacker.getLocation(), b -> !b.pvp) != null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!event.getPlayer().hasPermission("nightbosses.admin")
                && zoneAt(event.getBlock().getLocation(), b -> !b.build) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (banned(event.getPlayer(), event.getItemInHand(), event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
        if (!event.getPlayer().hasPermission("nightbosses.admin")
                && zoneAt(event.getBlock().getLocation(), b -> !b.build) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player
                && zoneAt(player.getLocation(), b -> !b.flight) != null) {
            event.setCancelled(true);
        }
    }

    private boolean wand(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (event.getClickedBlock() == null || !wand(event.getItem())
                || action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("nightbosses.admin")) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        boolean left = action == Action.LEFT_CLICK_BLOCK;
        Location at = event.getClickedBlock().getLocation();
        (left ? first : second).put(player.getUniqueId(), at);
        text.send(player, "corner", "number", left ? 1 : 2, "x", at.getBlockX(), "y", at.getBlockY(),
                "z", at.getBlockZ());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        first.remove(event.getPlayer().getUniqueId());
        second.remove(event.getPlayer().getUniqueId());
    }
}
