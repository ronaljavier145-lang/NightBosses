package net.nightfox.nightbosses;

import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.Particle;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

final class Items implements Listener {

    enum Weapon {
        MAZA("rey", Material.MACE, "&#7CFC9A&lMaza del Rey Zombi", "Salta y revienta el suelo"),
        ESPADA("guardian", Material.NETHERITE_SWORD, "&#B983FF&lEspada del Guardián", "Lanza un rayo de cristal"),
        CUERNO("bestia", Material.NETHERITE_SWORD, "&#FF6B6B&lCuerno de La Bestia", "Embiste hacia delante"),
        BACULO("mago", Material.NETHERITE_SWORD, "&#5CF2FF&lBáculo del Archimago", "Lanza una tormenta arcana");

        final String model;
        final Material material;
        final String title;
        final String info;

        Weapon(String model, Material material, String title, String info) {
            this.model = model;
            this.material = material;
            this.title = title;
            this.info = info;
        }
    }

    private final JavaPlugin plugin;
    private final Text text;
    private final Pack pack;
    private final BossStore store;
    private final BiPredicate<Player, Boss> summon;
    private final NamespacedKey weaponKey;
    private final NamespacedKey bossKey;
    private final NamespacedKey armorKey;
    private final Map<UUID, Long> ready = new HashMap<>();
    private final Map<UUID, Long> clicked = new HashMap<>();
    private final Effects effects;
    private final Set<UUID> leaping = new HashSet<>();
    private final Fx fx;

    Items(JavaPlugin plugin, Text text, Pack pack, BossStore store, BiPredicate<Player, Boss> summon) {
        this.plugin = plugin;
        this.text = text;
        this.pack = pack;
        this.store = store;
        this.summon = summon;
        this.weaponKey = new NamespacedKey(plugin, "weapon");
        this.bossKey = new NamespacedKey(plugin, "key");
        this.armorKey = new NamespacedKey(plugin, "armor");
        this.effects = new Effects(plugin, pack);
        this.fx = new Fx(plugin);
    }

    private ItemStack build(Material material, String name, List<String> lore, String look, NamespacedKey key,
                            String value) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Text.of(name));
        meta.lore(lore.stream().map(Text::of).toList());
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, value);
        if (pack.modelsEnabled()) {
            meta.setItemModel(new NamespacedKey("nightbosses", "arma/" + look));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private String value(String path, String fallback) {
        String text = plugin.getConfig().getString(path);
        return text == null ? fallback : text;
    }

    private Material material(String path, Material fallback) {
        Material material = Material.matchMaterial(value(path, ""));
        return material != null && material.isItem() && !material.isAir() ? material : fallback;
    }

    private static String id(Weapon weapon) {
        return "weapons." + weapon.name().toLowerCase(Locale.ROOT) + ".";
    }

    private double number(Weapon weapon, String key) {
        String own = id(weapon) + key;
        return plugin.getConfig().isSet(own) ? plugin.getConfig().getDouble(own)
                : plugin.getConfig().getDouble("weapons." + key);
    }

    private double own(Weapon weapon, String key) {
        return plugin.getConfig().getDouble(id(weapon) + key);
    }

    private boolean enabled(Weapon weapon) {
        return plugin.getConfig().getBoolean("weapons.enabled") && plugin.getConfig().getBoolean(id(weapon) + "enabled");
    }

    ItemStack weapon(Weapon weapon) {
        List<String> lore = plugin.getConfig().getStringList(id(weapon) + "lore");
        ItemStack stack = build(material(id(weapon) + "material", weapon.material), value(id(weapon) + "name", weapon.title),
                lore.isEmpty() ? List.of("&7" + weapon.info, "&8Clic derecho") : lore,
                weapon.name().toLowerCase(Locale.ROOT), weaponKey, weapon.name());
        ItemMeta meta = stack.getItemMeta();
        for (String line : plugin.getConfig().getStringList(id(weapon) + "enchants")) {
            enchant(meta, line.trim().toLowerCase(Locale.ROOT).split("\\s+"));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private void enchant(ItemMeta meta, String[] parts) {
        try {
            Enchantment enchantment = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(parts[0]));
            if (enchantment != null) {
                meta.addEnchant(enchantment, parts.length > 1 ? Integer.parseInt(parts[1]) : 1, true);
                return;
            }
        } catch (IllegalArgumentException ignored) {
        }
        plugin.getLogger().warning("Encantamiento no válido: " + String.join(" ", parts));
    }

    ItemStack weaponFor(String model) {
        for (Weapon weapon : Weapon.values()) {
            if (weapon.model.equals(model)) {
                return enabled(weapon) ? weapon(weapon) : null;
            }
        }
        return null;
    }

    private static final String[] PIECES = {"casco", "peto", "pantalon", "botas"};
    private static final String[] PIECE_NAMES = {"Casco", "Peto", "Pantalón", "Botas"};
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET};

    boolean hasSet(String set) {
        return plugin.getConfig().isConfigurationSection("armor.sets." + set);
    }

    List<ItemStack> armor(String set) {
        List<ItemStack> pieces = new ArrayList<>();
        if (!hasSet(set)) {
            return pieces;
        }
        String path = "armor.sets." + set + ".";
        for (int i = 0; i < PIECES.length; i++) {
            Material material = material("armor.materials." + PIECES[i], Material.NETHERITE_HELMET);
            ItemStack stack = new ItemStack(material);
            ItemMeta meta = stack.getItemMeta();
            meta.displayName(Text.of(value(path + "pieces." + PIECES[i],
                    PIECE_NAMES[i] + " " + value(path + "name", set))));
            meta.lore(plugin.getConfig().getStringList(path + "lore").stream().map(Text::of).toList());
            meta.getPersistentDataContainer().set(armorKey, PersistentDataType.STRING, set);
            if (pack.modelsEnabled()) {
                meta.setItemModel(new NamespacedKey("nightbosses", "armadura/" + set + "_" + PIECES[i]));
                var worn = meta.getEquippable();
                worn.setSlot(WORN[i]);
                worn.setModel(i == 0 ? null : new NamespacedKey("nightbosses", set));
                meta.setEquippable(worn);
            }
            String enchants = plugin.getConfig().isSet(path + "enchants") ? path + "enchants" : "armor.enchants";
            for (String line : plugin.getConfig().getStringList(enchants)) {
                enchant(meta, line.trim().toLowerCase(Locale.ROOT).split("\\s+"));
            }
            attributes(meta, set, i);
            if (plugin.getConfig().getBoolean("armor.hide-stats")) {
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            }
            stack.setItemMeta(meta);
            pieces.add(stack);
        }
        return pieces;
    }

    private double stat(String set, String key) {
        return plugin.getConfig().getDouble("armor.sets." + set + ".stats." + key);
    }

    private void attributes(ItemMeta meta, String set, int piece) {
        attribute(meta, piece, Attribute.ARMOR, stat(set, "armadura"), AttributeModifier.Operation.ADD_NUMBER);
        attribute(meta, piece, Attribute.ARMOR_TOUGHNESS, stat(set, "dureza"),
                AttributeModifier.Operation.ADD_NUMBER);
        attribute(meta, piece, Attribute.KNOCKBACK_RESISTANCE, stat(set, "empuje"),
                AttributeModifier.Operation.ADD_NUMBER);
        attribute(meta, piece, Attribute.MAX_HEALTH, stat(set, "corazones") * 2,
                AttributeModifier.Operation.ADD_NUMBER);
        attribute(meta, piece, Attribute.ATTACK_DAMAGE, stat(set, "dano"), AttributeModifier.Operation.ADD_NUMBER);
        attribute(meta, piece, Attribute.MOVEMENT_SPEED, stat(set, "velocidad") / 100,
                AttributeModifier.Operation.ADD_SCALAR);
    }

    private void attribute(ItemMeta meta, int piece, Attribute attribute, double amount,
                           AttributeModifier.Operation operation) {
        if (amount != 0) {
            meta.addAttributeModifier(attribute, new AttributeModifier(
                    new NamespacedKey(plugin, "armor_" + PIECES[piece]), amount, operation,
                    WORN[piece].getGroup()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmor(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getCause() == EntityDamageEvent.DamageCause.KILL
                || event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            return;
        }
        double total = 0;
        for (ItemStack stack : player.getInventory().getArmorContents()) {
            if (stack == null || !stack.hasItemMeta()) {
                continue;
            }
            String set = stack.getItemMeta().getPersistentDataContainer().get(armorKey, PersistentDataType.STRING);
            if (set != null) {
                total += stat(set, "reduccion") / PIECES.length;
            }
        }
        if (total >= 100) {
            event.setCancelled(true);
        } else if (total > 0) {
            event.setDamage(event.getDamage() * (1 - total / 100));
        }
    }

    void bonus(Player player) {
        String set = fullSet(player);
        if (set == null) {
            return;
        }
        for (String line : plugin.getConfig().getStringList("armor.sets." + set + ".effects")) {
            String[] parts = line.trim().toLowerCase(Locale.ROOT).split("\\s+");
            try {
                PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(parts[0]));
                if (type != null) {
                    int level = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
                    PotionEffect active = player.getPotionEffect(type);
                    if (active == null || active.getDuration() < 220 && active.getDuration() >= 0) {
                        player.addPotionEffect(new PotionEffect(type, 320, Math.max(0, level - 1), true, false, true));
                    }
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    ItemStack key(Boss boss) {
        List<String> lore = plugin.getConfig().getStringList("keys.lore");
        return build(material("keys.material", Material.TRIAL_KEY),
                Text.fill(value("keys.name", "&#FFD166&lLlave: {boss}"), "boss", boss.name),
                lore.stream().map(line -> Text.fill(line, "boss", boss.name)).toList(), "llave", bossKey, boss.id);
    }

    void clear() {
        leaping.clear();
        effects.clear();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (event.getHand() == EquipmentSlot.HAND
                && (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)
                && activate(event.getPlayer(), event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUseOnEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() == EquipmentSlot.HAND
                && activate(event.getPlayer(), event.getPlayer().getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    private boolean activate(Player player, ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return false;
        }
        var data = stack.getItemMeta().getPersistentDataContainer();
        String bossId = data.get(bossKey, PersistentDataType.STRING);
        String name = data.get(weaponKey, PersistentDataType.STRING);
        if (bossId == null && name == null) {
            return false;
        }
        if (player.getGameMode() == GameMode.SPECTATOR || !player.hasPermission("nightbosses.use")) {
            return true;
        }
        long now = System.currentTimeMillis();
        Long last = clicked.put(player.getUniqueId(), now);
        if (last != null && now - last < 250) {
            return true;
        }
        if (bossId != null) {
            Boss boss = store.get(bossId);
            if (boss != null && plugin.getConfig().getBoolean("keys.enabled") && summon.test(player, boss)) {
                stack.setAmount(stack.getAmount() - 1);
            }
            return true;
        }
        for (Weapon weapon : Weapon.values()) {
            if (weapon.name().equals(name) && enabled(weapon)) {
                long until = ready.getOrDefault(player.getUniqueId(), 0L);
                if (now < until) {
                    player.sendActionBar(Text.of(text.raw("cooldown", "seconds", (until - now + 999) / 1000)));
                    return true;
                }
                ready.put(player.getUniqueId(), now + (long) (number(weapon, "cooldown-seconds") * 1000));
                use(player, weapon);
            }
        }
        return true;
    }

    private void use(Player player, Weapon weapon) {
        double damage = number(weapon, "damage");
        Location eye = player.getEyeLocation();
        Location feet = player.getLocation();
        Vector look = eye.getDirection();
        Vector flat = look.clone().setY(0);
        if (flat.lengthSquared() > 0.01) {
            flat.normalize();
        }
        player.swingMainHand();
        if (weapon != Weapon.MAZA) {
            fx.play(feet, id(weapon) + "sound");
        }
        switch (weapon) {
            case BACULO -> {
                if (player.isSneaking()) {
                    nova(player, damage / 2);
                } else {
                    storm(player, damage);
                }
            }
            case MAZA -> {
                leaping.add(player.getUniqueId());
                double leap = own(weapon, "leap");
                player.setVelocity(flat.clone().multiply(0.5).setY(leap));
                player.getWorld().spawnParticle(Particle.GUST, feet, 3, 0.5, 0.1, 0.5);
                fx.play(feet, id(weapon) + "jump-sound");
                fall(player, feet.getY(), 0);
            }
            case ESPADA -> {
                Set<LivingEntity> struck = new HashSet<>();
                Location end = eye.clone();
                for (double d = 1; d <= own(weapon, "range"); d += 0.5) {
                    Location point = eye.clone().add(look.clone().multiply(d));
                    if (!point.getBlock().isPassable()) {
                        break;
                    }
                    end = point;
                    player.getWorld().spawnParticle(Particle.END_ROD, point, 2, 0.05, 0.05, 0.05, 0);
                    player.getWorld().spawnParticle(Particle.DUST, point, 4, 0.2, 0.2, 0.2,
                            new Particle.DustOptions(Color.FUCHSIA, 1.3f));
                    for (LivingEntity target : point.getNearbyLivingEntities(0.8)) {
                        if (target != player && !(target instanceof ArmorStand)) {
                            struck.add(target);
                        }
                    }
                }
                Location start = eye.clone().add(look.clone().multiply(1.5)).add(0, -0.3, 0);
                ItemDisplay crystal = effects.show("cristal", start, 1.4f, 14);
                effects.move(crystal, end, 8);
                Location impact = end;
                effects.later(8L, () -> {
                    impact.getWorld().spawnParticle(Particle.FLASH, impact, 1, Color.FUCHSIA);
                    effects.show("rayo", impact.clone().add(0, 1.6, 0), 2f, 10);
                });
                struck.forEach(target -> hit(player, target, damage, look));
            }
            case CUERNO -> {
                double power = own(weapon, "dash");
                effects.show("portal", feet.clone().add(0, 1.2, 0), 2f, 14);
                player.setVelocity(flat.clone().multiply(power).setY(0.35));
                Set<UUID> done = new HashSet<>();
                for (int i = 0; i <= 5; i++) {
                    effects.later(i * 2L, () -> {
                        Location at = player.getLocation();
                        at.getWorld().spawnParticle(Particle.CLOUD, at, 10, 0.5, 0.2, 0.5, 0.02);
                        at.getWorld().spawnParticle(Particle.FLAME, at, 14, 0.4, 0.3, 0.4, 0.02);
                        effects.rise(at.clone().subtract(flat), 1f);
                        for (LivingEntity target : at.getNearbyLivingEntities(own(weapon, "radius"))) {
                            if (target != player && done.add(target.getUniqueId()) && hit(player, target, damage, look)) {
                                target.setFireTicks((int) own(weapon, "fire-seconds") * 20);
                            }
                        }
                    });
                }
            }
        }
    }

    private void storm(Player player, double damage) {
        Weapon weapon = Weapon.BACULO;
        Location eye = player.getEyeLocation();
        Vector look = eye.getDirection();
        Vector side = look.clone().crossProduct(new Vector(0, 1, 0));
        side = side.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : side.normalize();
        Vector up = side.clone().crossProduct(look).normalize();
        Location end = eye.clone();
        for (double d = 1; d <= own(weapon, "range"); d += 0.4) {
            Location point = eye.clone().add(look.clone().multiply(d));
            if (!point.getBlock().isPassable()) {
                break;
            }
            end = point;
            for (int arm = 0; arm < 2; arm++) {
                double turn = d * 2.2 + Math.PI * arm;
                Location spiral = point.clone().add(side.clone().multiply(Math.cos(turn) * 0.6))
                        .add(up.clone().multiply(Math.sin(turn) * 0.6));
                point.getWorld().spawnParticle(Particle.DUST, spiral, 1, 0, 0, 0,
                        new Particle.DustOptions(arm == 0 ? Color.AQUA : Color.PURPLE, 1.3f));
            }
            point.getWorld().spawnParticle(Particle.END_ROD, point, 1, 0, 0, 0, 0);
            if (!point.getNearbyLivingEntities(0.7).stream().allMatch(e -> e == player || e instanceof ArmorStand)) {
                break;
            }
        }
        ItemDisplay orb = effects.show("cristal", eye.clone().add(look.clone().multiply(1.5)), 1.4f, 12);
        effects.move(orb, end, 7);
        Location impact = end;
        double radius = own(weapon, "radius");
        effects.later(7L, () -> {
            World world = impact.getWorld();
            world.spawnParticle(Particle.FLASH, impact, 1, Color.AQUA);
            world.spawnParticle(Particle.END_ROD, impact, 50, 0.2, 0.2, 0.2, 0.3);
            effects.show("runa", impact.clone(), 2f, 26);
            effects.show("rayo", impact.clone().add(0, 1.8, 0), 2.4f, 12);
            fx.play(impact, id(weapon) + "impact-sound");
            for (int i = 0; i < 6; i++) {
                double angle = Math.PI * 2 * i / 6;
                ItemDisplay shard = effects.show("cristal", impact.clone().add(0, 0.5, 0), 0.8f, 14);
                effects.move(shard, impact.clone().add(Math.cos(angle) * radius, 1.8, Math.sin(angle) * radius), 10);
            }
            for (int wave = 1; wave <= 3; wave++) {
                double size = radius * wave / 3;
                effects.later(wave * 3L, () -> circle(impact, size, Color.AQUA));
            }
            for (LivingEntity target : impact.getNearbyLivingEntities(radius)) {
                hit(player, target, damage, target.getLocation().toVector().subtract(impact.toVector()));
            }
        });
    }

    private void nova(Player player, double damage) {
        Weapon weapon = Weapon.BACULO;
        Location feet = player.getLocation();
        double radius = own(weapon, "nova-radius");
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 160, 1, true, false, true));
        fx.play(feet, id(weapon) + "impact-sound");
        effects.show("runa", feet.clone().add(0, 0.95, 0), 2.2f, 30);
        effects.show("portal", feet.clone().add(0, 1.2, 0), 2.4f, 16);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2 * i / 8;
            ItemDisplay shard = effects.show("cristal", feet.clone().add(0, 1, 0), 1f, 14);
            effects.move(shard, feet.clone().add(Math.cos(angle) * radius, 1.4, Math.sin(angle) * radius), 10);
        }
        for (int wave = 1; wave <= 4; wave++) {
            double size = radius * wave / 4;
            effects.later(wave * 2L, () -> circle(feet, size, wave(size)));
        }
        for (LivingEntity target : feet.getNearbyLivingEntities(radius)) {
            hit(player, target, damage, target.getLocation().toVector().subtract(feet.toVector()));
        }
    }

    private static Color wave(double size) {
        return ((int) size) % 2 == 0 ? Color.PURPLE : Color.AQUA;
    }

    private void circle(Location center, double radius, Color color) {
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2 * i / 48;
            Location point = center.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
            point.getWorld().spawnParticle(Particle.DUST, point, 2, 0.05, 0.1, 0.05,
                    new Particle.DustOptions(color, 1.6f));
            point.getWorld().spawnParticle(Particle.ENCHANT, point, 3, 0.1, 0.3, 0.1, 0.5);
        }
    }

    private double spin;

    private String fullSet(Player player) {
        String set = null;
        for (ItemStack stack : new ItemStack[]{player.getInventory().getHelmet(),
                player.getInventory().getChestplate(), player.getInventory().getLeggings(),
                player.getInventory().getBoots()}) {
            if (stack == null || !stack.hasItemMeta()) {
                return null;
            }
            String worn = stack.getItemMeta().getPersistentDataContainer().get(armorKey, PersistentDataType.STRING);
            if (worn == null || set != null && !set.equals(worn)) {
                return null;
            }
            set = worn;
        }
        return set;
    }

    static void shine(Location feet, String set, double turn) {
        Color color = switch (set) {
            case "rey" -> Color.fromRGB(0x7CFC9A);
            case "guardian" -> Color.fromRGB(0xB983FF);
            case "bestia" -> Color.fromRGB(0xFF5A2A);
            default -> Color.fromRGB(0x5CF2FF);
        };
        for (int i = 0; i < 3; i++) {
            double angle = turn + Math.PI * 2 * i / 3;
            Location at = feet.clone().add(Math.cos(angle) * 0.7, 0.15 + (turn % 4) * 0.45, Math.sin(angle) * 0.7);
            feet.getWorld().spawnParticle(Particle.DUST, at, 1, 0, 0, 0, new Particle.DustOptions(color, 1f));
        }
        Particle extra = switch (set) {
            case "rey" -> Particle.HAPPY_VILLAGER;
            case "guardian" -> Particle.WITCH;
            case "bestia" -> Particle.SMALL_FLAME;
            default -> Particle.END_ROD;
        };
        feet.getWorld().spawnParticle(extra, feet.clone().add(0, 1.1, 0), 1, 0.45, 0.7, 0.45, 0);
    }

    void aura() {
        spin += 0.6;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            String set = fullSet(player);
            if (set != null && player.getGameMode() != GameMode.SPECTATOR && !player.isInvisible()) {
                shine(player.getLocation(), set, spin);
            }
            ItemStack held = player.getInventory().getItemInMainHand();
            if (player.getGameMode() == GameMode.SPECTATOR || player.isInvisible() || !held.hasItemMeta()
                    || !Weapon.BACULO.name().equals(held.getItemMeta().getPersistentDataContainer()
                    .get(weaponKey, PersistentDataType.STRING))) {
                continue;
            }
            for (int i = 0; i < 2; i++) {
                double angle = spin + Math.PI * i;
                Location at = player.getLocation().add(Math.cos(angle) * 0.8, 0.3 + (spin % 3) * 0.35,
                        Math.sin(angle) * 0.8);
                player.getWorld().spawnParticle(Particle.DUST, at, 1, 0, 0, 0,
                        new Particle.DustOptions(i == 0 ? Color.AQUA : Color.PURPLE, 0.9f));
            }
        }
    }

    private void fall(Player player, double from, int ticks) {
        effects.later(1L, () -> {
            if (!leaping.contains(player.getUniqueId())) {
                return;
            }
            if (!player.isOnline() || player.isDead() || ticks > 100) {
                leaping.remove(player.getUniqueId());
                return;
            }
            double top = Math.max(from, player.getLocation().getY());
            if (ticks > 5 && (player.isOnGround() || player.isInWater())) {
                slam(player, Math.max(0, top - player.getLocation().getY()));
            } else {
                fall(player, top, ticks + 1);
            }
        });
    }

    private void slam(Player player, double height) {
        Weapon weapon = Weapon.MAZA;
        Location feet = player.getLocation();
        double radius = own(weapon, "radius");
        double damage = number(weapon, "damage") + Math.min(10, height) * own(weapon, "damage-per-block");
        fx.play(feet, id(weapon) + "sound");
        feet.getWorld().spawnParticle(Particle.EXPLOSION, feet, 8, 2, 0.2, 2);
        feet.getWorld().spawnParticle(Particle.BLOCK, feet, 120, radius / 2, 0.2, radius / 2,
                feet.clone().subtract(0, 1, 0).getBlock().getBlockData());
        effects.show("runa", feet.clone().add(0, 0.95, 0), 1.7f, 24);
        ring(feet, radius * 0.5, 8);
        effects.later(4L, () -> ring(feet, radius, 12));
        for (LivingEntity target : feet.getNearbyLivingEntities(radius)) {
            hit(player, target, damage, target.getLocation().toVector().subtract(feet.toVector()));
        }
        effects.later(10L, () -> leaping.remove(player.getUniqueId()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && leaping.contains(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }
    private void ring(Location center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            effects.rise(center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 1.2f);
        }
    }
    private boolean hit(Player player, LivingEntity target, double damage, Vector push) {
        if (target == player || target instanceof ArmorStand) {
            return false;
        }
        double before = target.getHealth() + target.getAbsorptionAmount();
        target.damage(damage, player);
        if (target.getHealth() + target.getAbsorptionAmount() < before) {
            Vector away = push.clone().setY(0);
            if (away.lengthSquared() > 0.01) {
                target.setVelocity(away.normalize().multiply(0.9).setY(0.45));
            }
            return true;
        }
        return false;
    }
}
