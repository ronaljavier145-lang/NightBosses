package net.nightfox.nightbosses;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class BossStore {

    private final JavaPlugin plugin;
    private final Map<String, Boss> bosses = new LinkedHashMap<>();

    BossStore(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private File file() {
        return new File(plugin.getDataFolder(), "bosses.yml");
    }

    void load() {
        bosses.clear();
        if (!file().exists()) {
            defaults();
            save();
            return;
        }
        ConfigurationSection root = YamlConfiguration.loadConfiguration(file()).getConfigurationSection("bosses");
        if (root == null) {
            return;
        }
        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section != null) {
                bosses.put(id, Boss.load(id, section));
            }
        }
        addArchmage();
    }

    void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.createSection("bosses");
        bosses.values().forEach(boss -> boss.save(yaml.createSection("bosses." + boss.id)));
        try {
            yaml.save(file());
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar bosses.yml: " + e.getMessage());
        }
    }

    Boss get(String id) {
        return bosses.get(id);
    }

    List<Boss> all() {
        return new ArrayList<>(bosses.values());
    }

    Boss create() {
        int number = 1;
        while (bosses.containsKey("jefe" + number)) {
            number++;
        }
        Boss boss = new Boss("jefe" + number);
        boss.name = "&#B983FF&lJefe " + number;
        boss.abilities.put(Ability.APLASTAR, 1);
        boss.loot.add(new ItemStack(Material.DIAMOND, 3));
        boss.scheduled = false;
        bosses.put(boss.id, boss);
        save();
        return boss;
    }

    void delete(Boss boss) {
        bosses.remove(boss.id);
        save();
    }

    private void defaults() {
        Boss king = preset("rey_zombi", "&#7CFC9A&lRey Zombi", EntityType.ZOMBIE, 300, 5, 0.95, 2.0);
        king.model = "rey";
        king.interval = 12;
        king.picks = 1;
        king.abilities.put(Ability.APLASTAR, 1);
        king.abilities.put(Ability.ESBIRROS, 1);
        king.abilities.put(Ability.TUMBAS, 2);
        king.abilities.put(Ability.ATRACCION, 3);
        king.equipment.put(EquipmentSlot.HEAD, new ItemStack(Material.GOLDEN_HELMET));
        king.equipment.put(EquipmentSlot.HAND, new ItemStack(Material.GOLDEN_AXE));

        Boss guard = preset("guardian", "&#B983FF&lGuardián Oscuro", EntityType.WITHER_SKELETON, 1500, 13, 1.15, 1.7);
        guard.model = "guardian";
        guard.interval = 6;
        guard.picks = 3;
        guard.abilities.put(Ability.VENENO, 1);
        guard.abilities.put(Ability.SALTO, 1);
        guard.abilities.put(Ability.CRISTALES, 1);
        guard.abilities.put(Ability.LLUVIA, 2);
        guard.abilities.put(Ability.RAYOS, 2);
        guard.abilities.put(Ability.ESBIRROS, 3);
        guard.equipment.put(EquipmentSlot.HAND, new ItemStack(Material.NETHERITE_SWORD));

        Boss beast = preset("bestia", "&#FF6B6B&lLa Bestia", EntityType.RAVAGER, 800, 9, 0.95, 1.4);
        beast.model = "bestia";
        beast.interval = 9;
        beast.picks = 2;
        beast.abilities.put(Ability.APLASTAR, 1);
        beast.abilities.put(Ability.EMBESTIDA, 1);
        beast.abilities.put(Ability.ATRACCION, 2);
        beast.abilities.put(Ability.LLUVIA, 3);

        archmage();
    }

    private Boss archmage() {
        Boss mage = preset("archimago", "&#5CF2FF&lEl Archimago", EntityType.VINDICATOR, 1100, 11, 1.05, 1.8);
        mage.model = "mago";
        mage.interval = 7;
        mage.picks = 3;
        mage.abilities.put(Ability.INVOCAR, 1);
        mage.abilities.put(Ability.DESLIZ, 1);
        mage.abilities.put(Ability.EMPUJON, 1);
        mage.abilities.put(Ability.RAYOS, 1);
        mage.abilities.put(Ability.VUELO, 2);
        mage.abilities.put(Ability.LAVA, 2);
        mage.abilities.put(Ability.CRISTALES, 2);
        mage.abilities.put(Ability.LLUVIA, 3);
        return mage;
    }

    private void addArchmage() {
        File mark = new File(plugin.getDataFolder(), ".archimago");
        if (mark.exists()) {
            return;
        }
        if (!bosses.containsKey("archimago")) {
            archmage();
            save();
        }
        try {
            mark.createNewFile();
        } catch (IOException e) {
            plugin.getLogger().warning("No se pudo marcar el jefe nuevo: " + e.getMessage());
        }
    }
    private Boss preset(String id, String name, EntityType type, int health, double damage, double speed, double size) {
        Boss boss = new Boss(id);
        boss.name = name;
        boss.type = type;
        boss.health = health;
        boss.damage = damage;
        boss.speed = speed;
        boss.size = size;
        boss.loot.add(new ItemStack(Material.DIAMOND, 3));
        boss.loot.add(new ItemStack(Material.EMERALD, 6));
        boss.loot.add(new ItemStack(Material.GOLDEN_APPLE, 2));
        boss.loot.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 12));
        bosses.put(id, boss);
        return boss;
    }
}
