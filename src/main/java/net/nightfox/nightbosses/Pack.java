package net.nightfox.nightbosses;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

final class Pack implements Listener {

    private final JavaPlugin plugin;
    private final UUID id = UUID.nameUUIDFromBytes("nightbosses-pack".getBytes(StandardCharsets.UTF_8));

    Pack(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private String url() {
        return plugin.getConfig().getString("resource-pack.url", "").trim();
    }

    boolean modelsEnabled() {
        if (!plugin.getConfig().getBoolean("modelos-3d")) {
            return false;
        }
        String mode = plugin.getConfig().getString("models", "auto").toLowerCase(Locale.ROOT);
        return mode.equals("always") || (mode.equals("auto") && !url().isEmpty());
    }

    void send(Player player) {
        if (url().isEmpty() || !plugin.getConfig().getBoolean("modelos-3d")) {
            return;
        }
        byte[] hash = null;
        String hex = plugin.getConfig().getString("resource-pack.sha1", "").trim();
        if (hex.length() == 40) {
            try {
                hash = HexFormat.of().parseHex(hex);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("resource-pack.sha1 no es válido.");
            }
        }
        String prompt = plugin.getConfig().getString("resource-pack.prompt", "");
        player.addResourcePack(id, url(), hash, prompt.isBlank() ? null : Text.clean(prompt),
                plugin.getConfig().getBoolean("resource-pack.force", false));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        send(event.getPlayer());
    }
}
