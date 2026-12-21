package net.nightfox.nightbosses;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class Editor implements Listener {

    private static final String[] SLOT_NAMES = {"Mano", "Otra mano", "Casco", "Pechera", "Pantalones", "Botas"};

    private static final class Holder implements InventoryHolder {
        private Inventory inventory;
        private Boss boss;
        private boolean zone;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final JavaPlugin plugin;
    private final Text text;
    private final Gui gui;
    private final BossStore store;
    private final ItemMenu items;
    private final BiConsumer<Player, Boss> summon;
    private final Map<UUID, Boss> renaming = new ConcurrentHashMap<>();
    private final Map<UUID, Question> asking = new ConcurrentHashMap<>();
    private final Zones zones;
    private final Timetable timetable;

    private record Question(Boss boss, BiConsumer<Player, String> answer, Consumer<Player> back) {
    }

    interface Timetable {
        boolean set(CommandSender sender, Boss boss, List<String> words);
    }

    Editor(JavaPlugin plugin, Text text, BossStore store, ItemMenu items, BiConsumer<Player, Boss> summon,
           Zones zones, Timetable timetable) {
        this.zones = zones;
        this.timetable = timetable;
        this.plugin = plugin;
        this.text = text;
        this.gui = new Gui(plugin);
        this.store = store;
        this.items = items;
        this.summon = summon;
    }

    private static ItemStack icon(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Text.of(name));
        meta.lore(List.of(lore).stream().map(Text::of).toList());
        meta.addItemFlags(ItemFlag.values());
        stack.setItemMeta(meta);
        return stack;
    }

    private static Material egg(Boss boss) {
        Material material = Material.matchMaterial(boss.type.name() + "_SPAWN_EGG");
        return material == null ? Material.ZOMBIE_SPAWN_EGG : material;
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private Holder create(Boss boss, String title) {
        Holder holder = new Holder();
        holder.boss = boss;
        holder.inventory = Bukkit.createInventory(holder, 54, Text.of(title));
        ItemStack filler = gui.item("menus.filler");
        for (int i = 0; i < 54; i++) {
            holder.inventory.setItem(i, filler);
        }
        return holder;
    }

    void list(Player player) {
        Holder holder = create(null, plugin.getConfig().getString("menus.list-title", "Jefes"));
        List<Boss> bosses = store.all();
        for (int i = 0; i < 45; i++) {
            holder.inventory.setItem(i, null);
        }
        for (int i = 0; i < Math.min(45, bosses.size()); i++) {
            Boss boss = bosses.get(i);
            holder.inventory.setItem(i, icon(egg(boss), boss.name,
                    "&7ID: &f" + boss.id,
                    "&7Vida: &#FF6B6B" + boss.health,
                    "&7En el horario: " + (boss.scheduled ? "&#7CFC9Así" : "&#FF5A5Fno"),
                    "",
                    "&eClic: &feditar"));
        }
        holder.inventory.setItem(49, icon(Material.NETHER_STAR, "&#7CFC9A&lCrear un jefe nuevo"));
        player.openInventory(holder.inventory);
    }

    private void edit(Player player, Boss boss) {
        Holder holder = create(boss, Text.fill(plugin.getConfig().getString("menus.edit-title", "{id}"), "id", boss.id));
        Inventory inv = holder.inventory;
        inv.setItem(4, icon(egg(boss), boss.name, "&7ID: &f" + boss.id));
        inv.setItem(10, icon(Material.NAME_TAG, "&#FFD166&lNombre", boss.name, "", "&eClic: &fescribirlo en el chat"));
        inv.setItem(11, icon(egg(boss), "&#FFD166&lCriatura", "&f" + boss.type.name(), "",
                "&eClic izq/der: &fsiguiente / anterior"));
        inv.setItem(12, icon(Material.RED_DYE, "&#FF6B6B&lVida: &f" + boss.health,
                "&eClic izq/der: &f+100 / -100", "&eCon shift: &f+1000 / -1000"));
        inv.setItem(13, icon(Material.IRON_SWORD, "&#FF8C42&lDaño: &f" + number(boss.damage),
                "&eClic izq/der: &f+1 / -1"));
        inv.setItem(14, icon(Material.FEATHER, "&#4CC9F0&lVelocidad: &f" + number(boss.speed),
                "&eClic izq/der: &f+0.1 / -0.1"));
        inv.setItem(15, icon(Material.SLIME_BALL, "&#7CFC9A&lTamaño: &f" + number(boss.size),
                "&eClic izq/der: &f+0.1 / -0.1"));
        inv.setItem(16, icon(Material.CLOCK, "&#B983FF&lAtaca cada: &f" + boss.interval + " s",
                "&eClic izq/der: &f+1 / -1"));
        Rig.Model model = Rig.model(boss.model);
        inv.setItem(17, icon(Material.ARMOR_STAND, "&#C77DFF&lModelo 3D: &f" + (model == null ? "ninguno" : model.title()),
                "&7Con modelo se ve el jefe dibujado", "&7Sin modelo se ve la criatura normal", "",
                "&eClic: &fcambiar"));
        Ability[] abilities = Ability.values();
        for (int i = 0; i < abilities.length; i++) {
            Ability ability = abilities[i];
            int phase = boss.abilities.getOrDefault(ability, 0);
            ItemStack stack = icon(ability.icon, (phase > 0 ? "&#7CFC9A&l" : "&#808080&l") + abilityName(ability),
                    "&7" + ability.info, "",
                    phase > 0 ? "&7Se activa en la &#B983FFfase " + phase : "&#FF5A5FDesactivado",
                    "&eClic: &fapagado → fase 1 → 2 → 3");
            if (phase > 0) {
                ItemMeta meta = stack.getItemMeta();
                meta.setEnchantmentGlintOverride(true);
                stack.setItemMeta(meta);
            }
            inv.setItem(18 + i, stack);
        }
        for (int i = 0; i < Boss.SLOTS.length; i++) {
            ItemStack worn = boss.equipment.get(Boss.SLOTS[i]);
            inv.setItem(36 + i, worn != null ? worn.clone()
                    : icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7" + SLOT_NAMES[i],
                    "&eToma un item de tu inventario", "&ey haz clic aquí", "&8Clic derecho sobre un item: quitarlo"));
        }
        inv.setItem(46, icon(Material.CHEST, "&#FFD166&lPremios", "&7Items: &f" + boss.loot.size(), "",
                "&eClic: &fabrir"));
        inv.setItem(47, icon(Material.HOPPER, "&#FFD166&lPremios por jugador: &f" + boss.picks,
                "&7El top 3 recibe extra", "&eClic izq/der: &f+1 / -1"));
        inv.setItem(48, icon(Material.COMPASS, "&#4CC9F0&lPunto de aparición",
                boss.spot.isEmpty() ? "&7Al azar en la zona" : "&f" + boss.spot.replace(";", " "), "",
                "&eClic izq: &fdonde estás", "&eClic der: &fal azar"));
        inv.setItem(50, icon(boss.scheduled ? Material.LIME_DYE : Material.GRAY_DYE,
                "&#FFD166&lSale por horario: " + (boss.scheduled ? "&#7CFC9Así" : "&#FF5A5Fno"), "&eClic: &fcambiar"));
        inv.setItem(51, icon(Material.BLAZE_ROD, "&#FFD166&lZona",
                boss.zone.isEmpty() ? "&7Sin zona (opcional)" : "&f" + boss.zoneText(), "",
                "&eClic: &fabrir opciones de zona"));
        inv.setItem(52, icon(Material.CLOCK, "&#B983FF&lHorario propio",
                !boss.ownSchedule() ? "&7Usa el horario general" : boss.every > 0 ? "&fCada " + boss.every + " min"
                        : "&f" + String.join(", ", boss.times),
                boss.days.isEmpty() ? "&7Todos los días" : "&7" + String.join(", ", boss.days), "",
                "&eClic: &fescribirlo en el chat"));
        inv.setItem(45, icon(Material.ARROW, "&#FFD166« Volver"));
        inv.setItem(49, icon(Material.DRAGON_HEAD, "&#FF6B6B&lInvocar ahora"));
        inv.setItem(53, icon(Material.BARRIER, "&#FF5A5F&lBorrar jefe", "&eShift + clic para borrar"));
        player.openInventory(inv);
    }

    private static ItemStack toggle(boolean on, String name, String help) {
        return icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                "&#FFD166&l" + name + ": " + (on ? "&#7CFC9Así" : "&#FF5A5Fno"), "&7" + help, "", "&eClic: &fcambiar");
    }

    private void zoneMenu(Player player, Boss boss) {
        Holder holder = create(boss, "&8Zona de " + boss.id);
        holder.zone = true;
        Inventory inv = holder.inventory;
        inv.setItem(4, icon(Material.BLAZE_ROD, "&#FFD166&lZona de " + boss.name,
                boss.zone.isEmpty() ? "&7Sin zona todavía" : "&f" + boss.zoneText()));
        inv.setItem(11, icon(Material.STICK, "&#FFD166&lDarme la varita", "&7Clic izquierdo y derecho: esquinas"));
        inv.setItem(13, icon(Material.MAP, "&#7CFC9A&lGuardar lo marcado", "&7Usa las dos esquinas de la varita"));
        inv.setItem(15, icon(Material.BARRIER, "&#FF5A5F&lQuitar zona", "&7Las opciones se conservan"));
        inv.setItem(20, toggle(boss.keepInventory, "Keep inventory", "Al morir dentro no se pierde nada"));
        inv.setItem(21, toggle(boss.pvp, "PvP", "Pegarse entre jugadores"));
        inv.setItem(22, toggle(boss.build, "Construir", "Romper y poner bloques"));
        inv.setItem(23, toggle(boss.flight, "Volar", "Volar y usar élitros"));
        inv.setItem(24, icon(Material.CLOCK, "&#B983FF&lOpciones activas: &f" + (boss.always ? "siempre" : "en pelea"),
                "&eClic: &fcambiar"));
        List<String> lines = new ArrayList<>();
        lines.add("&7efecto, nivel, cada (s), dura (s)");
        if (boss.effects.isEmpty()) {
            lines.add("&8Ninguno");
        } else {
            boss.effects.forEach(line -> lines.add("&f" + line));
        }
        lines.add("");
        lines.add("&eClic: &fañadir o quitar en el chat");
        inv.setItem(31, icon(Material.POTION, "&#5CF2FF&lEfectos", lines.toArray(String[]::new)));
        List<String> banned = new ArrayList<>();
        if (boss.blocked.isEmpty()) {
            banned.add("&8Ninguno");
        } else {
            boss.blocked.forEach(name -> banned.add("&f" + name.toLowerCase(Locale.ROOT)));
        }
        banned.add("");
        banned.add("&eToma un item y haz clic: &fbloquearlo");
        banned.add("&eShift + clic: &fquitar todos");
        inv.setItem(33, icon(Material.STRUCTURE_VOID, "&#FF5A5F&lObjetos bloqueados", banned.toArray(String[]::new)));
        inv.setItem(45, icon(Material.ARROW, "&#FFD166« Volver"));
        player.openInventory(inv);
    }

    private void zoneClick(Player player, Boss boss, int slot, ItemStack cursor, boolean shift) {
        switch (slot) {
            case 11 -> {
                later(() -> {
                    player.closeInventory();
                    zones.give(player);
                });
                return;
            }
            case 13 -> {
                if (!zones.assign(player, boss)) {
                    return;
                }
            }
            case 15 -> {
                boss.setZone(null, null);
                text.send(player, "zone-removed", "boss", boss.name);
            }
            case 20 -> boss.keepInventory = !boss.keepInventory;
            case 21 -> boss.pvp = !boss.pvp;
            case 22 -> boss.build = !boss.build;
            case 23 -> boss.flight = !boss.flight;
            case 24 -> boss.always = !boss.always;
            case 31 -> {
                ask(player, "type-effect", new Question(boss, (writer, typed) -> {
                    List<String> words = new ArrayList<>(List.of("efecto"));
                    words.addAll(List.of(typed.split("\\s+")));
                    if (zones.option(writer, boss, words)) {
                        store.save();
                    }
                }, writer -> zoneMenu(writer, boss)));
                return;
            }
            case 33 -> {
                if (shift) {
                    boss.blocked.clear();
                } else if (cursor != null && !cursor.getType().isAir()) {
                    boss.blocked.remove(cursor.getType().name());
                    boss.blocked.add(cursor.getType().name());
                } else {
                    return;
                }
            }
            case 45 -> {
                later(() -> edit(player, boss));
                return;
            }
            default -> {
                return;
            }
        }
        store.save();
        later(() -> zoneMenu(player, boss));
    }

    private void ask(Player player, String message, Question question) {
        renaming.remove(player.getUniqueId());
        asking.put(player.getUniqueId(), question);
        later(() -> {
            player.closeInventory();
            text.send(player, message);
        });
    }

    private void later(Runnable action) {
        Bukkit.getScheduler().runTask(plugin, action);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder holder)
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot >= 54) {
            if (event.isShiftClick() || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);
        if (slot < 0 || !player.hasPermission("nightbosses.admin")) {
            return;
        }
        ClickType click = event.getClick();
        if (click != ClickType.LEFT && click != ClickType.RIGHT && click != ClickType.SHIFT_LEFT
                && click != ClickType.SHIFT_RIGHT) {
            return;
        }
        Boss boss = holder.boss;
        if (boss == null) {
            List<Boss> bosses = store.all();
            if (slot == 49) {
                Boss created = store.create();
                later(() -> edit(player, created));
            } else if (slot < bosses.size() && slot < 45) {
                Boss chosen = bosses.get(slot);
                later(() -> edit(player, chosen));
            }
            return;
        }
        if (store.get(boss.id) != boss) {
            later(() -> list(player));
            return;
        }
        if (holder.zone) {
            zoneClick(player, boss, slot, event.getCursor(), event.isShiftClick());
            return;
        }
        int step = event.isRightClick() ? -1 : 1;
        if (slot >= 18 && slot < 18 + Ability.values().length) {
            Ability ability = Ability.values()[slot - 18];
            int phase = (boss.abilities.getOrDefault(ability, 0) + 1) % 4;
            if (phase == 0) {
                boss.abilities.remove(ability);
            } else {
                boss.abilities.put(ability, phase);
            }
        } else if (slot >= 36 && slot < 36 + Boss.SLOTS.length) {
            EquipmentSlot target = Boss.SLOTS[slot - 36];
            ItemStack cursor = event.getCursor();
            if (cursor != null && !cursor.getType().isAir()) {
                boss.equipment.put(target, cursor.clone());
            } else if (event.isRightClick()) {
                boss.equipment.remove(target);
            } else {
                return;
            }
        } else {
            switch (slot) {
                case 10 -> {
                    asking.remove(player.getUniqueId());
                    renaming.put(player.getUniqueId(), boss);
                    later(() -> {
                        player.closeInventory();
                        text.send(player, "type-name");
                    });
                    return;
                }
                case 11 -> boss.type = Boss.TYPES.get(
                        Math.floorMod(Boss.TYPES.indexOf(boss.type) + step, Boss.TYPES.size()));
                case 12 -> boss.health = Math.max(20, boss.health + step * (event.isShiftClick() ? 1000 : 100));
                case 13 -> boss.damage = Math.max(0, boss.damage + step);
                case 14 -> boss.speed = Math.max(0.3, Math.round((boss.speed + step * 0.1) * 10) / 10.0);
                case 15 -> boss.size = Math.min(5, Math.max(0.5, Math.round((boss.size + step * 0.1) * 10) / 10.0));
                case 16 -> boss.interval = Math.max(3, boss.interval + step);
                case 17 -> {
                    List<String> ids = new ArrayList<>();
                    ids.add("");
                    Rig.MODELS.stream().filter(m -> !Rig.minion(m.id())).forEach(m -> ids.add(m.id()));
                    boss.model = ids.get(Math.floorMod(ids.indexOf(boss.model) + step, ids.size()));
                }
                case 46 -> {
                    later(() -> items.open(player, plugin.getConfig().getString("menus.loot-title"), boss.loot,
                            chosen -> {
                                boss.loot.clear();
                                boss.loot.addAll(chosen);
                                store.save();
                            }));
                    return;
                }
                case 47 -> boss.picks = Math.max(0, boss.picks + step);
                case 48 -> {
                    boss.setSpot(event.isRightClick() ? null : player.getLocation());
                    text.send(player, "spot-set");
                }
                case 50 -> boss.scheduled = !boss.scheduled;
                case 51 -> {
                    later(() -> zoneMenu(player, boss));
                    return;
                }
                case 52 -> {
                    ask(player, "type-schedule", new Question(boss,
                            (writer, typed) -> timetable.set(writer, boss, List.of(typed.split("\\s+"))),
                            writer -> edit(writer, boss)));
                    return;
                }
                case 45 -> {
                    later(() -> list(player));
                    return;
                }
                case 49 -> {
                    later(() -> {
                        player.closeInventory();
                        summon.accept(player, boss);
                    });
                    return;
                }
                case 53 -> {
                    if (event.isShiftClick()) {
                        store.delete(boss);
                        later(() -> list(player));
                    }
                    return;
                }
                default -> {
                    return;
                }
            }
        }
        store.save();
        later(() -> edit(player, boss));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Holder
                && event.getRawSlots().stream().anyMatch(s -> s < 54)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Question question = asking.remove(event.getPlayer().getUniqueId());
        if (question != null) {
            event.setCancelled(true);
            String typed = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
            Player writer = event.getPlayer();
            later(() -> {
                if (store.get(question.boss().id) != question.boss()) {
                    return;
                }
                if (!typed.isEmpty() && !typed.equalsIgnoreCase("cancelar")) {
                    question.answer().accept(writer, typed);
                }
                question.back().accept(writer);
            });
            return;
        }
        Boss boss = renaming.remove(event.getPlayer().getUniqueId());
        if (boss == null) {
            return;
        }
        event.setCancelled(true);
        String name = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Player player = event.getPlayer();
        later(() -> {
            if (store.get(boss.id) != boss) {
                return;
            }
            if (!name.isEmpty() && !name.equalsIgnoreCase("cancelar")) {
                boss.name = name.length() > 64 ? name.substring(0, 64) : name;
                store.save();
                text.send(player, "renamed");
            }
            edit(player, boss);
        });
    }

    void closeAll() {
        renaming.clear();
        asking.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Holder) {
                player.closeInventory();
            }
        }
    }

    private String abilityName(Ability ability) {
        String name = org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(Editor.class).getConfig()
                .getString("abilities." + ability.name() + ".name");
        return name == null ? ability.title : name;
    }
}
