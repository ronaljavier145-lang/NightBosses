package net.nightfox.nightbosses;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Chests implements Listener {

    private static final class Chest {
        final Map<UUID, List<ItemStack>> pending;
        ItemDisplay look;
        Interaction box;
        BukkitTask task;
        int left;

        Chest(Map<UUID, List<ItemStack>> pending, int left) {
            this.pending = pending;
            this.left = left;
        }
    }

    private final JavaPlugin plugin;
    private final Text text;
    private final Pack pack;
    private final List<Chest> chests = new ArrayList<>();

    Chests(JavaPlugin plugin, Text text, Pack pack) {
        this.plugin = plugin;
        this.text = text;
        this.pack = pack;
    }

    boolean enabled() {
        return plugin.getConfig().getBoolean("chest.enabled");
    }

    void drop(Location at, Map<UUID, List<ItemStack>> rewards) {
        if (rewards.isEmpty()) {
            return;
        }
        Chest chest = new Chest(new HashMap<>(rewards), plugin.getConfig().getInt("chest.seconds"));
        ItemStack stack = new ItemStack(pack.modelsEnabled() ? Material.PAPER : Material.CHEST);
        if (pack.modelsEnabled()) {
            ItemMeta meta = stack.getItemMeta();
            meta.setItemModel(new NamespacedKey("nightbosses", "fx/cofre"));
            stack.setItemMeta(meta);
        }
        float size = pack.modelsEnabled() ? 1.4f : 1.2f;
        Location spot = at.clone();
        spot.setPitch(0);
        chest.look = at.getWorld().spawn(spot.clone().add(0, 0.7, 0), ItemDisplay.class, d -> {
            d.setItemStack(stack);
            d.setPersistent(false);
            d.setGlowing(true);
            d.setBillboard(Display.Billboard.FIXED);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size),
                    new Quaternionf()));
        });
        chest.box = at.getWorld().spawn(spot, Interaction.class, i -> {
            i.setInteractionWidth(1.6f);
            i.setInteractionHeight(1.4f);
            i.setPersistent(false);
            i.customName(Text.of(text.raw("chest-name")));
            i.setCustomNameVisible(true);
        });
        chest.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            chest.look.getWorld().spawnParticle(Particle.END_ROD, chest.look.getLocation().add(0, 0.8, 0), 6,
                    0.4, 0.6, 0.4, 0.01);
            if (--chest.left <= 0) {
                close(chest);
            }
        }, 20L, 20L);
        chests.add(chest);
        text.broadcast("chest-ready", "x", spot.getBlockX(), "y", spot.getBlockY(), "z", spot.getBlockZ(),
                "seconds", chest.left);
    }

    @EventHandler
    public void onOpen(PlayerInteractEntityEvent event) {
        for (Chest chest : List.copyOf(chests)) {
            if (!event.getRightClicked().equals(chest.box)) {
                continue;
            }
            event.setCancelled(true);
            Player player = event.getPlayer();
            List<ItemStack> mine = chest.pending.remove(player.getUniqueId());
            if (mine == null) {
                text.send(player, "chest-empty");
                return;
            }
            give(player, mine);
            player.getWorld().playSound(chest.box.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 1f, 1.2f);
            player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, chest.look.getLocation(), 40, 0.4, 0.4, 0.4,
                    0.3);
            if (chest.pending.isEmpty()) {
                close(chest);
            }
            return;
        }
    }

    void give(Player player, List<ItemStack> rewards) {
        boolean dropped = false;
        for (ItemStack stack : rewards) {
            for (ItemStack rest : player.getInventory().addItem(stack).values()) {
                Item item = player.getWorld().dropItem(player.getLocation(), rest);
                item.setOwner(player.getUniqueId());
                item.setUnlimitedLifetime(true);
                dropped = true;
            }
        }
        text.send(player, "reward", "amount", rewards.size());
        if (dropped) {
            text.send(player, "dropped");
        }
    }

    private void close(Chest chest) {
        chest.task.cancel();
        chest.pending.forEach((id, rewards) -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                give(player, rewards);
            } else {
                keep(id, rewards);
            }
        });
        chest.look.remove();
        chest.box.remove();
        chests.remove(chest);
    }

    private void keep(UUID id, List<ItemStack> rewards) {
        File file = new File(plugin.getDataFolder(), "pendientes.yml");
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        List<Object> all = new ArrayList<>(saved.getList(id.toString(), List.of()));
        all.addAll(rewards);
        saved.set(id.toString(), all);
        save(saved, file);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        File file = new File(plugin.getDataFolder(), "pendientes.yml");
        if (!file.exists()) {
            return;
        }
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        String key = event.getPlayer().getUniqueId().toString();
        List<?> mine = saved.getList(key);
        if (mine == null) {
            return;
        }
        saved.set(key, null);
        save(saved, file);
        give(event.getPlayer(), mine.stream().filter(ItemStack.class::isInstance).map(ItemStack.class::cast).toList());
    }

    private void save(YamlConfiguration saved, File file) {
        try {
            saved.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("No se pudieron guardar premios pendientes: " + e.getMessage());
        }
    }

    void closeAll() {
        List.copyOf(chests).forEach(this::close);
    }
}
