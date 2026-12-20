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
        s.set("model", model);
        abilities.forEach((ability, phase) -> s.set("abilities." + ability.name(), phase));
        equipment.forEach((slot, stack) -> s.set("equipment." + slot.name(), stack));
        s.set("loot", new ArrayList<>(loot));
        s.set("commands", new ArrayList<>(commands));
    }

    void setSpot(Location at) {
        spot = at == null ? "" : at.getWorld().getName() + ";" + at.getBlockX() + ";" + at.getBlockZ();
    }

    Location spot() {
        String[] parts = spot.split(";");
        if (parts.length != 3) {
            return null;
        }
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) {
            return null;
        }
        try {
            return new Location(world, Integer.parseInt(parts[1]) + 0.5, 0, Integer.parseInt(parts[2]) + 0.5);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
