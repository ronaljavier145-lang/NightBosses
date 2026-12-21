package net.nightfox.nightbosses;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

final class Boss {

    static final List<EntityType> TYPES = List.of(EntityType.ZOMBIE, EntityType.HUSK, EntityType.SKELETON,
            EntityType.STRAY, EntityType.WITHER_SKELETON, EntityType.PIGLIN_BRUTE, EntityType.VINDICATOR,
            EntityType.SPIDER, EntityType.RAVAGER, EntityType.IRON_GOLEM);

    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HAND, EquipmentSlot.OFF_HAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    final String id;
    String name;
    EntityType type = EntityType.ZOMBIE;
    int health = 500;
    double damage = 8;
    double speed = 1.0;
    double size = 1.8;
    int interval = 8;
    int picks = 2;
    boolean scheduled = true;
    String spot = "";
    String zone = "";
    int every;
    boolean keepInventory;
    boolean pvp = true;
    boolean build = true;
    boolean flight = true;
    boolean always;
    final List<String> effects = new ArrayList<>();
    final List<String> blocked = new ArrayList<>();
    final List<String> times = new ArrayList<>();
    final List<String> days = new ArrayList<>();
    String model = "";
    final Map<Ability, Integer> abilities = new EnumMap<>(Ability.class);
    final Map<EquipmentSlot, ItemStack> equipment = new EnumMap<>(EquipmentSlot.class);
    final List<ItemStack> loot = new ArrayList<>();
    final List<String> commands = new ArrayList<>();

    Boss(String id) {
        this.id = id;
        this.name = "&#B983FF&l" + id;
    }

    static Boss load(String id, ConfigurationSection s) {
        Boss boss = new Boss(id);
        boss.name = s.getString("name", boss.name);
        try {
            EntityType type = EntityType.valueOf(s.getString("type", "ZOMBIE").toUpperCase(Locale.ROOT));
            boss.type = TYPES.contains(type) ? type : EntityType.ZOMBIE;
        } catch (IllegalArgumentException ignored) {
        }
        boss.health = Math.max(20, s.getInt("health", boss.health));
        boss.damage = Math.max(0, s.getDouble("damage", boss.damage));
        boss.speed = Math.max(0.3, s.getDouble("speed", boss.speed));
        boss.size = Math.min(5, Math.max(0.5, s.getDouble("size", boss.size)));
        boss.interval = Math.max(3, s.getInt("interval", boss.interval));
        boss.picks = Math.max(0, s.getInt("picks", boss.picks));
        boss.scheduled = s.getBoolean("scheduled", true);
        boss.spot = s.getString("spot", "");
        boss.zone = s.getString("zone", "");
        boss.every = Math.max(0, s.getInt("every-minutes", 0));
        boss.times.addAll(s.getStringList("times"));
        boss.days.addAll(s.getStringList("days"));
        boss.keepInventory = s.getBoolean("zone-options.keep-inventory", false);
        boss.pvp = s.getBoolean("zone-options.pvp", true);
        boss.build = s.getBoolean("zone-options.build", true);
        boss.flight = s.getBoolean("zone-options.fly", true);
        boss.always = s.getBoolean("zone-options.always", false);
        boss.effects.addAll(s.getStringList("zone-options.effects"));
        boss.blocked.addAll(s.getStringList("zone-options.blocked-items"));
        boss.model = s.getString("model", "");
        for (Ability ability : Ability.values()) {
            int phase = s.getInt("abilities." + ability.name(), 0);
            if (phase > 0) {
                boss.abilities.put(ability, Math.min(3, phase));
            }
        }
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = s.getItemStack("equipment." + slot.name());
            if (stack != null) {
                boss.equipment.put(slot, stack);
            }
        }
        for (Object o : s.getList("loot", List.of())) {
            if (o instanceof ItemStack stack && !stack.getType().isAir()) {
                boss.loot.add(stack);
            }
        }
        boss.commands.addAll(s.getStringList("commands"));
        return boss;
    }

    void save(ConfigurationSection s) {
        s.set("name", name);
        s.set("type", type.name());
        s.set("health", health);
        s.set("damage", damage);
        s.set("speed", speed);
        s.set("size", size);
        s.set("interval", interval);
        s.set("picks", picks);
        s.set("scheduled", scheduled);
        s.set("spot", spot);
        s.set("zone", zone);
        s.set("every-minutes", every);
        s.set("times", new ArrayList<>(times));
        s.set("days", new ArrayList<>(days));
        s.set("zone-options.keep-inventory", keepInventory);
        s.set("zone-options.pvp", pvp);
        s.set("zone-options.build", build);
        s.set("zone-options.fly", flight);
        s.set("zone-options.always", always);
        s.set("zone-options.effects", new ArrayList<>(effects));
        s.set("zone-options.blocked-items", new ArrayList<>(blocked));
        s.set("model", model);
        abilities.forEach((ability, phase) -> s.set("abilities." + ability.name(), phase));
        equipment.forEach((slot, stack) -> s.set("equipment." + slot.name(), stack));
        s.set("loot", new ArrayList<>(loot));
        s.set("commands", new ArrayList<>(commands));
    }

    void setSpot(Location at) {
        spot = at == null ? "" : at.getWorld().getName() + ";" + at.getBlockX() + ";" + at.getBlockY() + ";"
                + at.getBlockZ();
    }

    Location spot() {
        String[] parts = spot.split(";");
        if (parts.length != 3 && parts.length != 4) {
            return null;
        }
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) {
            return null;
        }
        try {
            int y = parts.length == 4 ? Integer.parseInt(parts[2]) : 0;
            return new Location(world, Integer.parseInt(parts[1]) + 0.5, y,
                    Integer.parseInt(parts[parts.length - 1]) + 0.5);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    boolean ownSchedule() {
        return every > 0 || !times.isEmpty();
    }

    Schedule.Rule rule() {
        return new Schedule.Rule(every, times, days);
    }

    void setZone(Location a, Location b) {
        zone = a == null ? "" : a.getWorld().getName() + ";" + Math.min(a.getBlockX(), b.getBlockX()) + ";"
                + Math.min(a.getBlockZ(), b.getBlockZ()) + ";" + Math.max(a.getBlockX(), b.getBlockX()) + ";"
                + Math.max(a.getBlockZ(), b.getBlockZ());
    }

    private int[] bounds() {
        String[] parts = zone.split(";");
        if (parts.length != 5) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]), Integer.parseInt(parts[4])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    World zoneWorld() {
        return bounds() == null ? null : Bukkit.getWorld(zone.split(";")[0]);
    }

    boolean inZone(Location at) {
        int[] b = bounds();
        World world = zoneWorld();
        if (b == null || world == null) {
            return true;
        }
        return at.getWorld() == world && at.getBlockX() >= b[0] && at.getBlockZ() >= b[1]
                && at.getBlockX() <= b[2] && at.getBlockZ() <= b[3];
    }

    Location randomInZone() {
        int[] b = bounds();
        World world = zoneWorld();
        if (b == null || world == null) {
            return null;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new Location(world, random.nextInt(b[0], b[2] + 1) + 0.5, 0, random.nextInt(b[1], b[3] + 1) + 0.5);
    }

    String zoneText() {
        int[] b = bounds();
        return b == null ? "" : "X " + b[0] + " a " + b[2] + ", Z " + b[1] + " a " + b[3];
    }
}
