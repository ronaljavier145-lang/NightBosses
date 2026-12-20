package net.nightfox.nightbosses;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

final class Effects {

    private final JavaPlugin plugin;
    private final Pack pack;
    private final Set<ItemDisplay> live = new HashSet<>();

    Effects(JavaPlugin plugin, Pack pack) {
        this.plugin = plugin;
        this.pack = pack;
    }

    void later(long ticks, Runnable action) {
        plugin.getServer().getScheduler().runTaskLater(plugin, action, ticks);
    }

    ItemDisplay show(String name, Location at, float size, int life) {
        if (!pack.modelsEnabled() || !plugin.getConfig().getBoolean("animations.weapons")) {
            return null;
        }
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        meta.setItemModel(new NamespacedKey("nightbosses", "fx/" + name));
        stack.setItemMeta(meta);
        Location flat = at.clone();
        flat.setPitch(0);
        ItemDisplay display = at.getWorld().spawn(flat, ItemDisplay.class, d -> {
            d.setItemStack(stack);
            d.setPersistent(false);
            d.setViewRange(2f);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size),
                    new Quaternionf()));
        });
        live.add(display);
        later(life, () -> {
            display.remove();
            live.remove(display);
        });
        return display;
    }

    void move(ItemDisplay display, Location to, int ticks) {
        if (display == null) {
            return;
        }
        later(2L, () -> {
            if (display.isValid()) {
                display.setTeleportDuration(ticks);
                Location target = to.clone();
                target.setYaw(display.getLocation().getYaw() + 90);
                target.setPitch(0);
                display.teleport(target);
            }
        });
    }

    void rise(Location ground, float size) {
        move(show("onda", ground.clone().add(0, -0.6, 0), size, 22), ground.clone().add(0, 0.45, 0), 5);
    }

    void clear() {
        live.forEach(ItemDisplay::remove);
        live.clear();
    }
}
