package net.nightfox.nightbosses;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

final class Stats {

    record Entry(String name, long damage, int wins) {
    }

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration yaml;

    Stats(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    void add(UUID id, String name, double damage) {
        yaml.set(id + ".name", name);
        yaml.set(id + ".damage", yaml.getLong(id + ".damage") + Math.round(damage));
        yaml.set(id + ".wins", yaml.getInt(id + ".wins") + 1);
    }

    void save() {
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar stats.yml: " + e.getMessage());
        }
    }

    List<Entry> top(int amount) {
        return yaml.getKeys(false).stream()
                .map(key -> new Entry(yaml.getString(key + ".name", "?"), yaml.getLong(key + ".damage"),
                        yaml.getInt(key + ".wins")))
                .sorted(Comparator.comparingLong(Entry::damage).reversed())
                .limit(amount)
                .toList();
    }
}
