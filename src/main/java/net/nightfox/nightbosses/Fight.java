package net.nightfox.nightbosses;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.concurrent.ThreadLocalRandom;

final class Fight implements Listener {

    private static final double BODY_LIMIT = 1000;

    private final JavaPlugin plugin;
    private final Text text;
    private final Fx fx;
    private final Stats stats;

    private Boss boss;
    private Location home;
    private Mob mob;
    private Puppet puppet;
    private final Pack pack;
    private BossBar bar;
    private BukkitTask timer;
    private final List<BukkitTask> delayed = new ArrayList<>();
    private final Set<Entity> minions = new HashSet<>();
    private final Map<UUID, Double> damage = new HashMap<>();
    private double scale = 1;
    private int phase = 1;
    private int seconds;
    private int abilityIn;
    private boolean casting;
    private Location lastSeen;
    private int stuck;
    private boolean summoning;
    private final Items items;
    private boolean raging;
    private boolean arriving;
    private int finisherIn;
    private BossBar rankBar;
    private final Map<UUID, Long> hearing = new HashMap<>();
    private String song;
    private boolean flying;
    private boolean dashing;
    private Location lastWall;
    private final Set<Block> lava = new HashSet<>();    private final Chests chests;
    private final Map<UUID, List<ItemStack>> rewards = new HashMap<>();
    private final Set<Entity> numbers = new HashSet<>();    private final Map<UUID, Puppet> helpers = new HashMap<>();
    private final List<Puppet> puppets = new ArrayList<>();
    private final List<ItemDisplay> props = new ArrayList<>();

    Fight(JavaPlugin plugin, Text text, Fx fx, Stats stats, Pack pack, Items items, Chests chests) {
        this.chests = chests;
        this.items = items;
        this.pack = pack;
        this.plugin = plugin;
        this.text = text;
        this.fx = fx;
        this.stats = stats;
    }

    boolean active() {
        return boss != null;
    }

    Location location() {
        return mob != null ? mob.getLocation() : home;
    }

    boolean fighting(Boss other) {
        return boss != null && boss.id.equals(other.id);
    }

    String bossName() {
        return boss == null ? "" : boss.name;
    }


    void start(Boss chosen, Location target, int warning) {
        boss = chosen;
        home = target;
        World world = target.getWorld();
        int cx = target.getBlockX() >> 4;
        int cz = target.getBlockZ() >> 4;
        world.getChunkAtAsync(cx, cz).thenAccept(chunk -> {
            if (boss != chosen || home != target) {
                return;
            }
            world.addPluginChunkTicket(cx, cz, plugin);
            if (target.getY() == 0) {
                target.setY(world.getHighestBlockYAt(target.getBlockX(), target.getBlockZ(),
                        HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1);
            }
            text.broadcast("incoming", "boss", boss.name, "x", target.getBlockX(), "z", target.getBlockZ(),
                    "seconds", warning);
            Bukkit.getOnlinePlayers().forEach(p -> fx.play(p, "sounds.incoming"));
            later(warning * 20L, this::spawn);
        });
    }

    private void spawn() {
        World world = home.getWorld();
        settle(home);
        Entity entity = summon(home, boss.type);
        if (!(entity instanceof Mob spawned) || !entity.isValid()) {
            entity.remove();
            text.broadcast("failed", "boss", boss.name);
            plugin.getLogger().warning("No se pudo crear el jefe. Revisa que la zona permita mobs "
                    + "y que la dificultad no sea pacífica.");
            stop();
            return;
        }
        mob = spawned;
        mob.setPersistent(false);
        mob.setRemoveWhenFarAway(false);
        mob.setCanPickupItems(false);
        mob.customName(Text.of(boss.name));
        mob.setCustomNameVisible(true);
        mob.setGlowing(plugin.getConfig().getBoolean("boss-glow"));
        prepare(mob);
        double body = Math.min(BODY_LIMIT, boss.health);
        scale = body / boss.health;
        set(mob, Attribute.MAX_HEALTH, body);
        mob.setHealth(mob.getAttribute(Attribute.MAX_HEALTH).getValue());
        set(mob, Attribute.ATTACK_DAMAGE, boss.damage);
        set(mob, Attribute.SCALE, boss.size);
        set(mob, Attribute.KNOCKBACK_RESISTANCE, 0.85);
        set(mob, Attribute.FOLLOW_RANGE, 48);
        AttributeInstance speed = mob.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(speed.getBaseValue() * boss.speed);
        }
        EntityEquipment equipment = mob.getEquipment();
        equipment.clear();
        for (EquipmentSlot slot : Boss.SLOTS) {
            ItemStack stack = boss.equipment.get(slot);
            if (stack != null) {
                equipment.setItem(slot, stack.clone());
            }
            equipment.setDropChance(slot, 0f);
        }
        Rig.Model model = pack.modelsEnabled() ? Rig.model(boss.model) : null;
        if (model != null) {
            float size = Puppet.scale(boss, model);
            set(mob, Attribute.SCALE, 1);
            set(mob, Attribute.SCALE, Math.min(16, Puppet.height(model, size) / mob.getHeight()));
            mob.setInvisible(true);
            mob.setGlowing(false);
            mob.setCustomNameVisible(true);
            equipment.clear();
            puppet = new Puppet(plugin, model, mob, size, animated("bosses"), () -> voice("step"));
        }

        damage.clear();
        phase = 1;
        raging = false;
        seconds = 0;
        abilityIn = boss.interval;
        bar = BossBar.bossBar(Text.of(barText()), 1f,
                option(BossBar.Color.class, plugin.getConfig().getString("bossbar.color", ""), BossBar.Color.PURPLE),
                option(BossBar.Overlay.class, plugin.getConfig().getString("bossbar.style", ""),
                        BossBar.Overlay.NOTCHED_10));
        world.strikeLightningEffect(home);
        fx.play(home, "sounds.spawn");
        text.broadcast("spawned", "boss", boss.name, "x", home.getBlockX(), "y", home.getBlockY(),
                "z", home.getBlockZ());
        if (animated("entrance")) {
            arriving = true;
            mob.setAI(false);
            mob.setGravity(false);
            Location ground = mob.getLocation();
            mob.teleport(ground.clone().add(0, -3, 0));
            for (int i = 1; i <= 20; i++) {
                int step = i;
                later(i * 2L, () -> rise(ground, step));
            }
            later(46L, this::begin);
        } else {
            begin();
        }
    }

    private void rise(Location ground, int step) {
        if (mob == null) {
            return;
        }
        mob.teleport(ground.clone().add(0, -3 + 3.0 * step / 20, 0));
        World world = ground.getWorld();
        world.spawnParticle(Particle.BLOCK, ground, 40, 1.4, 0.2, 1.4,
                ground.clone().subtract(0, 1, 0).getBlock().getBlockData());
        world.spawnParticle(Particle.SOUL_FIRE_FLAME, ground, 8, 1.2, 0.1, 1.2, 0.05);
        if (step % 4 == 0) {
            fx.play(ground, "sounds.rumble");
            spike(ground.clone().add(Math.cos(step) * 3, 0, Math.sin(step) * 3), 1.2f);
        }
    }

    private void begin() {
        if (mob == null) {
            return;
        }
        if (arriving) {
            arriving = false;
            mob.setAI(true);
            mob.setGravity(true);
            if (puppet != null) {
                puppet.attack(Rig.Anim.ROAR);
            }
        }
        voice("roar");
        targets(plugin.getConfig().getDouble("view-radius"))
                .forEach(p -> text.title(p, "arrival-title", "arrival-subtitle", "boss", boss.name));
        rankBar = BossBar.bossBar(Text.of(""), 1f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        timer = Bukkit.getScheduler().runTaskTimer(plugin, this::second, 1L, 20L);
    }

    private Entity summon(Location at, EntityType type) {
        summoning = true;
        try {
            return at.getWorld().spawnEntity(at, type);
        } finally {
            summoning = false;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawn(CreatureSpawnEvent event) {
        if (summoning && plugin.getConfig().getBoolean("spawn-in-protected-regions", true)) {
            event.setCancelled(false);
        }
    }

    private static void prepare(Mob mob) {
        if (mob instanceof Zombie zombie) {
            zombie.setAdult();
            set(zombie, Attribute.SPAWN_REINFORCEMENTS, 0);
        }
        if (mob instanceof PiglinAbstract piglin) {
            piglin.setImmuneToZombification(true);
        }
        if (mob.getVehicle() != null) {
            mob.getVehicle().remove();
        }
        mob.getPassengers().forEach(Entity::remove);
    }

    private static void set(LivingEntity entity, Attribute attribute, double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static <E extends Enum<E>> E option(Class<E> type, String value, E fallback) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private boolean animated(String what) {
        return plugin.getConfig().getBoolean("animations." + what);
    }

    private double number(String path) {
        return plugin.getConfig().getDouble(path);
    }

    private int whole(String path) {
        return plugin.getConfig().getInt(path);
    }

    private String title(Ability ability) {
        String name = plugin.getConfig().getString("abilities." + ability.name() + ".name");
        return name == null ? ability.title : name;
    }

    private double power(Ability ability) {
        return boss.damage * number("abilities." + ability.name() + ".damage");
    }

    private void later(long ticks, Runnable action) {
        delayed.add(Bukkit.getScheduler().runTaskLater(plugin, action, ticks));
    }


    private String barText() {
        return text.raw("bossbar", "boss", boss.name, "health", (int) Math.ceil(mob.getHealth() / scale),
                "max", boss.health, "phase", phase);
    }

    private void updateBar() {
        if (bar == null || mob == null) {
            return;
        }
        double max = mob.getAttribute(Attribute.MAX_HEALTH).getValue();
        bar.name(Text.of(barText()));
        bar.progress((float) Math.max(0, Math.min(1, mob.getHealth() / max)));
    }

    private List<Player> targets(double radius) {
        if (mob == null) {
            return List.of();
        }
        Location at = mob.getLocation();
        return mob.getWorld().getPlayers().stream()
                .filter(p -> p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE)
                .filter(p -> !p.isDead() && p.hasPermission("nightbosses.use"))
                .filter(p -> p.getLocation().distanceSquared(at) <= radius * radius)
                .filter(p -> boss.inZone(p.getLocation()))
                .toList();
    }

    private void second() {
        seconds++;
        if (!mob.isValid()) {
            escape();
            return;
        }
        if (seconds >= plugin.getConfig().getInt("lifetime-seconds")) {
            escape();
            return;
        }
        double leash = plugin.getConfig().getDouble("leash-radius");
        boolean gone = boss.zoneWorld() != null ? !boss.inZone(mob.getLocation())
                : mob.getWorld() != home.getWorld() || mob.getLocation().distanceSquared(home) > leash * leash;
        if (gone) {
            mob.teleport(home);
        }
        double view = plugin.getConfig().getDouble("view-radius");
        List<Player> near = targets(view);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getWorld() == mob.getWorld() && p.getLocation().distanceSquared(mob.getLocation()) <= view * view) {
                p.showBossBar(bar);
            } else {
                p.hideBossBar(bar);
            }
        }
        updateBar();
        ranking(view);
        music();
        offWall();
        if (raging) {
            mob.getWorld().spawnParticle(Particle.ANGRY_VILLAGER, mob.getLocation().add(0, mob.getHeight(), 0),
                    8, 0.8, 0.4, 0.8);
            mob.getWorld().spawnParticle(Particle.DUST, puppet != null ? puppet.eyes() : mob.getEyeLocation(), 25,
                    0.5, 0.2, 0.5, new Particle.DustOptions(Color.ORANGE, 1.6f));
            if (--finisherIn <= 0 && !near.isEmpty()) {
                finisherIn = whole("rage.finisher-every-seconds");
                finisher(near);
            }
        }
        near.stream().min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(mob.getLocation())))
                .ifPresent(p -> {
                    mob.setTarget(p);
                    unstick(p);
                });
        if (--abilityIn <= 0 && !near.isEmpty()) {
            double factor = phase == 3 ? number("difficulty.phase-3-interval")
                    : phase == 2 ? number("difficulty.phase-2-interval") : 1;
            abilityIn = (int) Math.max(3, Math.round(boss.interval * factor * (raging ? number("difficulty.rage-interval") : 1)));
            cast(near);
        }
    }

    private void music() {
        if (!plugin.getConfig().getBoolean("music.enabled") || !pack.modelsEnabled()) {
            return;
        }
        String[] track = String.valueOf(plugin.getConfig().getString("music.tracks." + boss.model)).split("\\s+");
        if (track.length < 2) {
            return;
        }
        long length;
        try {
            length = (long) (Double.parseDouble(track[1]) * 1000);
        } catch (NumberFormatException e) {
            return;
        }
        song = track[0];
        double range = number("music.range");
        long now = System.currentTimeMillis();
        Location at = mob.getLocation();
        for (Player p : mob.getWorld().getPlayers()) {
            if (now >= hearing.getOrDefault(p.getUniqueId(), 0L) && p.getLocation().distanceSquared(at) <= range * range) {
                p.playSound(at, song, SoundCategory.RECORDS, (float) (range / 16), 1f);
                hearing.put(p.getUniqueId(), now + length - 500);
            }
        }
    }

    private void silence() {
        hearing.keySet().forEach(id -> {
            Player p = Bukkit.getPlayer(id);
            if (p != null && song != null) {
                p.stopSound(song, SoundCategory.RECORDS);
            }
        });
        hearing.clear();
    }

    private void ranking(double view) {
        if (rankBar == null) {
            return;
        }
        if (!plugin.getConfig().getBoolean("live-ranking") || damage.isEmpty()) {
            Bukkit.getOnlinePlayers().forEach(p -> p.hideBossBar(rankBar));
            return;
        }
        StringBuilder line = new StringBuilder();
        List<Map.Entry<UUID, Double>> top = damage.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed()).limit(3).toList();
        for (int i = 0; i < top.size(); i++) {
            line.append(i == 0 ? "" : " &8| ").append(text.raw("ranking-bar", "place", i + 1,
                    "player", Bukkit.getOfflinePlayer(top.get(i).getKey()).getName(),
                    "damage", Math.round(top.get(i).getValue())));
        }
        rankBar.name(Text.of(line.toString()));
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getWorld() == mob.getWorld() && p.getLocation().distanceSquared(mob.getLocation()) <= view * view) {
                p.showBossBar(rankBar);
            } else {
                p.hideBossBar(rankBar);
            }
        }
    }

    private void finisher(List<Player> near) {
        if (!plugin.getConfig().getBoolean("rage.finisher")) {
            return;
        }
        if (puppet != null) {
            puppet.attack(Rig.Anim.SMASH);
        }
        voice("roar");
        near.forEach(p -> p.sendActionBar(Text.of(text.raw("finisher"))));
        switch (boss.model) {
            case "rey" -> {
                for (int ring = 1; ring <= 3; ring++) {
                    double radius = ring * 3.0;
                    Location center = mob.getLocation();
                    warn(() -> center, radius, 20);
                    later(10L + ring * 10L, () -> {
                        if (mob == null) {
                            return;
                        }
                        for (int i = 0; i < radius * 4; i++) {
                            double angle = Math.PI * 2 * i / (radius * 4);
                            spike(center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 1.2f);
                        }
                        fx.play(center, "sounds.slam");
                        for (Player p : targets(radius + 1)) {
                            if (p.getLocation().distance(center) >= radius - 1.5) {
                                hurt(p, boss.damage * number("rage.finisher-damage"));
                                p.setVelocity(new Vector(0, 0.7, 0));
                            }
                        }
                    });
                }
                release(Ability.TUMBAS);
            }
            case "guardian" -> {
                for (int i = 0; i < 8; i++) {
                    Vector direction = new Vector(Math.cos(Math.PI * i / 4), 0, Math.sin(Math.PI * i / 4));
                    Location from = mob.getLocation().add(0, 1.2, 0);
                    beam(from, direction, Color.FUCHSIA, false);
                    later(24L, () -> {
                        beam(from, direction, Color.WHITE, true);
                        fx.play(from, "sounds.slam");
                    });
                }
            }
            case "bestia" -> {
                for (int i = 0; i < 3; i++) {
                    later(i * 40L, () -> release(Ability.EMBESTIDA));
                }
            }
            case "mago" -> {
                release(Ability.LAVA);
                later(30L, () -> release(Ability.RAYOS));
                later(50L, () -> release(Ability.LLUVIA));
            }
            default -> release(Ability.RAYOS);
        }
    }

    private void unstick(Player target) {
        if (flying || dashing || arriving) {
            return;
        }
        Location now = mob.getLocation();
        boolean far = target.getLocation().distanceSquared(now) > 16;
        boolean still = lastSeen != null && lastSeen.getWorld() == now.getWorld() && lastSeen.distanceSquared(now) < 1;
        stuck = far && still ? stuck + 1 : 0;
        lastSeen = now;
        if (stuck >= 4) {
            stuck = 0;
            goHome();
        }
    }

    private void offWall() {
        if (flying || dashing || arriving) {
            return;
        }
        Location now = mob.getLocation();
        boolean still = lastWall != null && lastWall.getWorld() == now.getWorld() && lastWall.distanceSquared(now) < 1;
        lastWall = now;
        if (!still) {
            return;
        }
        double reach = Math.min(4, Math.max(2, boss.size * 1.6));
        Vector away = new Vector();
        for (int i = 0; i < 8; i++) {
            Vector side = new Vector(Math.cos(Math.PI * i / 4), 0, Math.sin(Math.PI * i / 4));
            for (double d = 1; d <= reach; d += 0.5) {
                if (now.clone().add(side.clone().multiply(d)).add(0, 1.2, 0).getBlock().getType().isSolid()) {
                    away.subtract(side);
                    break;
                }
            }
        }
        if (away.lengthSquared() > 0.1) {
            mob.setVelocity(away.normalize().multiply(0.8).setY(0.25));
        }
    }

    private static void settle(Location at) {
        for (int down = 0; down <= 16; down++) {
            if (at.clone().add(0, -down - 1, 0).getBlock().getType().isSolid()) {
                at.subtract(0, down, 0);
                return;
            }
        }
    }

    private void goHome() {
        if (mob.getWorld() == home.getWorld() && mob.getLocation().distanceSquared(home) < 9) {
            return;
        }
        smoke(mob.getLocation());
        mob.teleport(home);
        smoke(home);
        fx.play(home, "sounds.dash");
    }

    private static void smoke(Location at) {
        at.getWorld().spawnParticle(Particle.LARGE_SMOKE, at.clone().add(0, 1.5, 0), 40, 0.6, 1, 0.6, 0.02);
    }

    private void cast(List<Player> near) {
        List<Ability> ready = boss.abilities.entrySet().stream()
                .filter(e -> e.getValue() <= phase).map(Map.Entry::getKey).toList();
        if (ready.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Ability ability = ready.get(random.nextInt(ready.size()));
        World world = mob.getWorld();
        fx.play(mob.getLocation(), "sounds.ability");
        voice("roar");
        if (puppet != null) {
            puppet.attack(switch (ability) {
                case APLASTAR -> Rig.Anim.SMASH;
                case SALTO -> Rig.Anim.ATTACK;
                case ESBIRROS, ATRACCION, TUMBAS, EMBESTIDA, INVOCAR, VUELO -> Rig.Anim.ROAR;
                case EMPUJON -> Rig.Anim.SMASH;
                case DESLIZ -> Rig.Anim.ATTACK;
                default -> Rig.Anim.CAST;
            });
        }
        if (ability != Ability.SALTO && ability != Ability.DESLIZ) {
            vanish(prop("runa", mob.getLocation().add(0, 0.9, 0), 1.7f), 28);
        }
        near.forEach(p -> p.sendActionBar(Text.of("&#FF6B6B⚠ " + title(ability))));
        switch (ability) {
            case APLASTAR -> {
                mob.setVelocity(new Vector(0, 0.9, 0));
                double reach = number("abilities.APLASTAR.radius");
                warn(() -> mob.getLocation(), reach, 20);
                later(20L, () -> {
                    if (mob == null) {
                        return;
                    }
                    world.spawnParticle(Particle.EXPLOSION, mob.getLocation(), 8, 2, 0.3, 2);
                    for (int i = 0; i < 10; i++) {
                        double angle = Math.PI * 2 * i / 10;
                        spike(mob.getLocation().add(Math.cos(angle) * 4.5, 0, Math.sin(angle) * 4.5), 1.3f);
                    }
                    fx.play(mob.getLocation(), "sounds.slam");
                    voice("slam");
                    for (Player p : targets(reach)) {
                        hurt(p, power(Ability.APLASTAR));
                        Vector away = p.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
                        if (away.lengthSquared() > 0.01) {
                            p.setVelocity(away.normalize().multiply(1.2).setY(0.6));
                        }
                    }
                });
            }
            case RAYOS, LLUVIA, ESBIRROS, ATRACCION, VENENO, TUMBAS, CRISTALES, EMBESTIDA, INVOCAR, EMPUJON,
                    LAVA -> later(14L, () -> release(ability));
            case VUELO -> fly();
            case DESLIZ -> dash(near.get(random.nextInt(near.size())));
            case SALTO -> {
                Player victim = near.get(random.nextInt(near.size()));
                Location behind = victim.getLocation()
                        .subtract(victim.getLocation().getDirection().setY(0).multiply(2));
                if (!behind.getBlock().isPassable() || !behind.clone().add(0, 1, 0).getBlock().isPassable()) {
                    behind = victim.getLocation();
                }
                world.spawnParticle(Particle.PORTAL, mob.getLocation(), 60, 0.5, 1, 0.5);
                vanish(prop("portal", mob.getLocation().add(0, 1.4, 0), 1.8f), 20);
                vanish(prop("portal", behind.clone().add(0, 1.4, 0), 1.8f), 20);
                mob.teleport(behind);
                mob.setTarget(victim);
            }
        }
    }

    private void release(Ability ability) {
        if (mob == null) {
            return;
        }
        List<Player> near = targets(plugin.getConfig().getDouble("view-radius"));
        if (near.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        World world = mob.getWorld();
        switch (ability) {
            case RAYOS -> near.forEach(p -> {
                Location mark = p.getLocation();
                warn(() -> mark, 1.8, 20);
                later(20L, () -> {
                    if (mob == null) {
                        return;
                    }
                    world.strikeLightningEffect(mark);
                    vanish(prop("rayo", mark.clone().add(0, 3, 0), 3f), 12);
                    hurtAround(mark, 1.8, power(Ability.RAYOS));
                });
            });
            case LLUVIA -> {
                for (Player p : near) {
                    Location mark = p.getLocation();
                    world.spawnParticle(Particle.FLAME, mark.clone().add(0, 0.2, 0), 60, 1.3, 0.05, 1.3, 0);
                    warn(() -> mark, 2.6, 30);
                    ItemDisplay rock = prop("roca", mark.clone().add(0, 12, 0), 1.6f);
                    later(2L, () -> fly(rock, mark.clone().add(0, 0.5, 0), 28));
                    vanish(rock, 30);
                    later(30L, () -> {
                        if (mob == null) {
                            return;
                        }
                        world.spawnParticle(Particle.EXPLOSION, mark, 4, 0.8, 0.5, 0.8);
                        fx.play(mark, "sounds.slam");
                        for (Player hit : targets(64)) {
                            if (hit.getWorld() == mark.getWorld() && hit.getLocation().distanceSquared(mark) <= 7) {
                                hurt(hit, power(Ability.LLUVIA));
                                hit.setFireTicks(whole("abilities.LLUVIA.fire-seconds") * 20);
                            }
                        }
                    });
                }
            }
            case ESBIRROS -> {
                minions.removeIf(e -> !e.isValid());
                for (int i = 0; i < whole("abilities.ESBIRROS.count") && minions.size() < whole("minions.max"); i++) {
                    Location at = mob.getLocation().add(random.nextDouble(-3, 3), 0.5, random.nextDouble(-3, 3));
                    if (!at.getBlock().isPassable()) {
                        at = mob.getLocation();
                    }
                    minion(at, near.get(random.nextInt(near.size())));
                }
            }
            case ATRACCION -> {
                for (Player p : near) {
                    Location chest = mob.getLocation().add(0, mob.getHeight() * 0.6, 0);
                    Location from = p.getLocation().add(0, 1, 0);
                    ItemDisplay soul = prop("alma", from, 0.9f);
                    later(2L, () -> fly(soul, chest, 12));
                    vanish(soul, 16);
                    trail(from, chest, Color.AQUA);
                }
                later(8L, () -> targets(plugin.getConfig().getDouble("view-radius")).forEach(p -> {
                    Vector pull = mob.getLocation().toVector().subtract(p.getLocation().toVector());
                    if (pull.lengthSquared() > 4) {
                        p.setVelocity(pull.normalize().multiply(number("abilities.ATRACCION.strength")).setY(0.35));
                    }
                }));
            }
            case VENENO -> near.forEach(p -> {
                Location mouth = mob.getLocation().add(0, mob.getHeight() * 0.8, 0);
                Location aim = p.getLocation().add(0, 1, 0);
                ItemDisplay orb = prop("veneno", mouth, 1f);
                later(2L, () -> fly(orb, aim, 16));
                vanish(orb, 20);
                trail(mouth, aim, Color.LIME);
                later(18L, () -> {
                    if (mob == null) {
                        return;
                    }
                    world.spawnParticle(Particle.HAPPY_VILLAGER, p.getLocation().add(0, 1, 0), 30, 0.6, 0.8, 0.6);
                    if (targets(64).contains(p)) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.POISON,
                                whole("abilities.VENENO.seconds") * 20, 0));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                                whole("abilities.VENENO.seconds") * 20, 1));
                    }
                });
            });
            case TUMBAS -> {
                for (int i = 0; i < whole("abilities.TUMBAS.count"); i++) {
                    Player p = near.get(i % near.size());
                    double spread = i < near.size() ? 0 : 4;
                    Location mark = p.getLocation().add(random.nextDouble(-spread - 0.1, spread + 0.1), 0,
                            random.nextDouble(-spread - 0.1, spread + 0.1));
                    warn(() -> mark, 1.5, 24);
                    ItemDisplay grave = prop("tumba", mark.clone().add(0, -0.7, 0), 1.3f);
                    later(2L, () -> fly(grave, mark.clone().add(0, 0.65, 0), 20));
                    vanish(grave, 60);
                    later(24L, () -> {
                        if (mob == null) {
                            return;
                        }
                        world.spawnParticle(Particle.BLOCK, mark, 40, 0.5, 0.4, 0.5, Material.DIRT.createBlockData());
                        hurtAround(mark, 1.5, power(Ability.TUMBAS));
                        minions.removeIf(e -> !e.isValid());
                        if (minions.size() < whole("minions.max") && mark.getBlock().isPassable()) {
                            minion(mark, p);
                        }
                    });
                }
            }
            case CRISTALES -> near.stream().limit(6).forEach(p -> {
                Location from = mob.getLocation().add(0, mob.getHeight() * 0.7, 0);
                Vector aim = p.getLocation().add(0, 1, 0).toVector().subtract(from.toVector());
                if (aim.lengthSquared() < 0.01) {
                    return;
                }
                Vector direction = aim.normalize();
                ItemDisplay crystal = prop("cristal", from, 0.9f);
                later(24L, () -> fly(crystal, from.clone().add(direction.clone().multiply(16)), 8));
                vanish(crystal, 33);
                for (int t = 0; t < 24; t += 6) {
                    later(t, () -> beam(from, direction, Color.FUCHSIA, false));
                }
                later(24L, () -> {
                    if (mob == null) {
                        return;
                    }
                    beam(from, direction, Color.WHITE, true);
                    fx.play(from, "sounds.slam");
                });
            });
            case EMBESTIDA -> {
                Player victim = near.get(random.nextInt(near.size()));
                Vector line = victim.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
                if (line.lengthSquared() < 0.01) {
                    return;
                }
                Vector direction = line.normalize();
                Location start = mob.getLocation();
                for (int d = 2; d <= 14; d += 2) {
                    Location mark = start.clone().add(direction.clone().multiply(d));
                    warn(() -> mark, 1.2, 20);
                }
                Set<UUID> done = new HashSet<>();
                for (int i = 0; i < 14; i++) {
                    later(20L + i, () -> charge(direction, done));
                }
            }
            case INVOCAR -> invoke(near);
            case EMPUJON -> push();
            case LAVA -> flood();
            default -> {
            }
        }
    }

    private void invoke(List<Player> near) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        minions.removeIf(e -> !e.isValid());
        List<String> types = plugin.getConfig().getStringList("abilities.INVOCAR.mobs");
        int spot = 0;
        for (String entry : types) {
            String[] parts = entry.trim().split("\\s+");
            String name = parts[0];
            EntityType type = option(EntityType.class, name, null);
            Class<?> kind = type == null ? null : type.getEntityClass();
            if (kind == null || !type.isSpawnable() || !Mob.class.isAssignableFrom(kind)) {
                plugin.getLogger().warning("abilities.INVOCAR.mobs: no es un mob: " + name);
                continue;
            }
            if (minions.size() >= whole("minions.max")) {
                break;
            }
            double angle = Math.PI * 2 * spot++ / Math.max(1, types.size());
            Location at = mob.getLocation().add(Math.cos(angle) * 3, 0.3, Math.sin(angle) * 3);
            if (!at.getBlock().isPassable()) {
                at = mob.getLocation();
            }
            vanish(prop("portal", at.clone().add(0, 1.2, 0), 1.2f), 24);
            at.getWorld().spawnParticle(Particle.WITCH, at.clone().add(0, 1, 0), 30, 0.4, 0.8, 0.4);
            if (summon(at, type) instanceof Mob helper) {
                helper.setPersistent(false);
                helper.setCanPickupItems(false);
                helper.customName(Text.of("&#5CF2FFInvocado"));
                helper.setTarget(near.get(random.nextInt(near.size())));
                prepare(helper);
                set(helper, Attribute.MAX_HEALTH,
                        Math.max(1, Math.min(BODY_LIMIT, number("abilities.INVOCAR.health"))));
                helper.setHealth(helper.getAttribute(Attribute.MAX_HEALTH).getValue());
                set(helper, Attribute.ATTACK_DAMAGE, number("abilities.INVOCAR.damage"));
                minions.add(helper);
                if (parts.length > 1) {
                    disguise(helper, Rig.model(parts[1]));
                }
            }
        }
    }

    private void push() {
        double radius = number("abilities.EMPUJON.radius");
        double strength = number("abilities.EMPUJON.strength");
        Location center = mob.getLocation();
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2 * i / 24;
            Location point = center.clone().add(Math.cos(angle) * radius * 0.6, 1, Math.sin(angle) * radius * 0.6);
            center.getWorld().spawnParticle(Particle.GUST, point, 1);
        }
        vanish(prop("portal", center.clone().add(0, 1.5, 0), 3f), 10);
        fx.play(center, "sounds.slam");
        for (Player p : targets(radius)) {
            hurt(p, power(Ability.EMPUJON));
            Vector away = p.getLocation().toVector().subtract(center.toVector()).setY(0);
            if (away.lengthSquared() < 0.01) {
                away = new Vector(1, 0, 0);
            }
            p.setVelocity(away.normalize().multiply(strength).setY(strength * 0.6));
        }
    }

    private void flood() {
        dry();
        int radius = whole("abilities.LAVA.radius");
        Location center = mob.getLocation();
        Set<Block> area = new HashSet<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) {
                    continue;
                }
                for (int y = 2; y >= -4; y--) {
                    Block block = center.clone().add(x, y, z).getBlock();
                    if (block.isEmpty() && block.getRelative(BlockFace.DOWN).isSolid()) {
                        area.add(block);
                        break;
                    }
                }
            }
        }
        warn(() -> center, radius, 24);
        later(24L, () -> {
            if (mob == null) {
                return;
            }
            lava.addAll(area);
            BlockData look = Material.LAVA.createBlockData(data -> ((Levelled) data).setLevel(6));
            for (Player p : center.getWorld().getPlayers()) {
                lava.forEach(block -> p.sendBlockChange(block.getLocation(), look));
            }
            fx.play(center, "sounds.lava");
            int ticks = whole("abilities.LAVA.seconds") * 20;
            for (int t = 0; t < ticks; t += 10) {
                later(t, this::burn);
            }
            later(ticks, this::dry);
        });
    }

    private void burn() {
        if (mob == null) {
            return;
        }
        for (Player p : targets(64)) {
            if (lava.contains(p.getLocation().getBlock())) {
                hurt(p, power(Ability.LAVA));
                p.setFireTicks(40);
            }
        }
    }

    private void dry() {
        for (Block block : lava) {
            for (Player p : block.getWorld().getPlayers()) {
                p.sendBlockChange(block.getLocation(), block.getBlockData());
            }
        }
        lava.clear();
    }

    private void fly() {
        if (flying || dashing) {
            return;
        }
        List<Player> near = targets(plugin.getConfig().getDouble("view-radius"));
        if (near.isEmpty()) {
            return;
        }
        Location from = mob.getLocation();
        Player closest = near.stream().min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(from)))
                .orElseThrow();
        Vector away = from.toVector().subtract(closest.getLocation().toVector()).setY(0);
        if (away.lengthSquared() < 0.01) {
            away = new Vector(1, 0, 0);
        }
        away.normalize().multiply(number("abilities.VUELO.distance"));
        Location goal = from.clone().add(away).add(0, number("abilities.VUELO.height"), 0);
        while (!goal.getBlock().isPassable() && goal.distanceSquared(from) > 4) {
            goal = goal.add(from.toVector().subtract(goal.toVector()).normalize());
        }
        flying = true;
        mob.setAI(false);
        mob.setGravity(false);
        glide(from, goal, 16, null);
        int hover = whole("abilities.VUELO.seconds") * 20;
        for (int t = 16; t < hover; t += 4) {
            later(t, () -> {
                if (mob != null) {
                    mob.getWorld().spawnParticle(Particle.END_ROD, mob.getLocation(), 6, 0.5, 0.2, 0.5, 0.02);
                }
            });
        }
        later(hover, this::land);
    }

    private void land() {
        if (mob == null) {
            return;
        }
        Location floor = mob.getLocation();
        for (int i = 0; i < 20 && floor.getBlock().getRelative(BlockFace.DOWN).isPassable(); i++) {
            floor.add(0, -1, 0);
        }
        mob.teleport(floor);
        mob.setGravity(true);
        mob.setAI(true);
        flying = false;
    }

    private void dash(Player victim) {
        if (flying || dashing) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vector look = victim.getLocation().getDirection().setY(0);
        if (look.lengthSquared() < 0.01) {
            look = new Vector(1, 0, 0);
        }
        look.normalize();
        Vector side = new Vector(-look.getZ(), 0, look.getX());
        Vector offset = switch (random.nextInt(3)) {
            case 0 -> look.clone().multiply(-2.5);
            case 1 -> side.clone().multiply(2.5);
            default -> side.clone().multiply(-2.5);
        };
        Location goal = victim.getLocation().add(offset);
        if (!goal.getBlock().isPassable() || !goal.clone().add(0, 1, 0).getBlock().isPassable()) {
            goal = victim.getLocation();
        }
        dashing = true;
        fx.play(mob.getLocation(), "sounds.dash");
        glide(mob.getLocation(), goal, 6, victim);
        later(8L, () -> {
            dashing = false;
            if (mob != null && targets(64).contains(victim)
                    && victim.getLocation().distanceSquared(mob.getLocation()) <= 12) {
                mob.setTarget(victim);
                hurt(victim, power(Ability.DESLIZ));
            }
        });
    }

    private void glide(Location from, Location to, int ticks, Player face) {
        Vector step = to.toVector().subtract(from.toVector()).multiply(1.0 / ticks);
        for (int i = 1; i <= ticks; i++) {
            Location next = from.clone().add(step.clone().multiply(i));
            later(i, () -> {
                if (mob == null) {
                    return;
                }
                if (face != null) {
                    Vector toward = face.getLocation().toVector().subtract(next.toVector());
                    if (toward.lengthSquared() > 0.01) {
                        next.setDirection(toward);
                    }
                }
                mob.teleport(next);
                next.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, next.clone().add(0, 1, 0), 10, 0.3, 0.6, 0.3,
                        0.01);
            });
        }
    }

    private void minion(Location at, Player target) {
        vanish(prop("runa", at.clone().add(0, 0.35, 0), 0.6f), 20);
        Entity entity = summon(at, minionType());
        if (entity instanceof Mob helper) {
            helper.setPersistent(false);
            helper.setCanPickupItems(false);
            String name = plugin.getConfig().getString("minions.name");
            helper.customName(name == null || name.isEmpty() ? null : Text.of(name));
            prepare(helper);
            helper.getEquipment().clear();
            set(helper, Attribute.MAX_HEALTH, Math.max(1, Math.min(BODY_LIMIT, number("minions.health"))));
            helper.setHealth(helper.getAttribute(Attribute.MAX_HEALTH).getValue());
            set(helper, Attribute.ATTACK_DAMAGE, number("minions.damage"));
            helper.setTarget(target);
            minions.add(helper);
            dress(helper);
        }
    }

    private EntityType minionType() {
        EntityType type = option(EntityType.class, String.valueOf(plugin.getConfig().getString("minions.type")),
                EntityType.ZOMBIE);
        Class<?> kind = type.getEntityClass();
        return type.isSpawnable() && kind != null && Mob.class.isAssignableFrom(kind) ? type : EntityType.ZOMBIE;
    }

    private void spike(Location ground, float size) {
        ItemDisplay rock = prop("onda", ground.clone().add(0, -0.6, 0), size);
        later(2L, () -> fly(rock, ground.clone().add(0, 0.45, 0), 5));
        vanish(rock, 22);
    }

    private void trail(Location from, Location to, Color color) {
        Vector step = to.toVector().subtract(from.toVector()).multiply(1.0 / 20);
        Particle.DustOptions dust = new Particle.DustOptions(color, 1.2f);
        for (int i = 1; i < 20; i++) {
            from.getWorld().spawnParticle(Particle.DUST, from.clone().add(step.clone().multiply(i)), 1, dust);
        }
    }

    private void disguise(Mob helper, Rig.Model model) {
        if (!pack.modelsEnabled() || model == null) {
            return;
        }
        prepare(helper);
        helper.getEquipment().clear();
        float size = model.id().equals("golem") ? 0.75f : 0.6f;
        set(helper, Attribute.SCALE, Puppet.height(model, size) / helper.getHeight());
        helper.setInvisible(true);
        Puppet puppet = new Puppet(plugin, model, helper, size, animated("minions"), () -> {
        });
        helpers.put(helper.getUniqueId(), puppet);
        puppets.add(puppet);
    }

    private void dress(Mob helper) {
        Rig.Model model = pack.modelsEnabled() ? Rig.model(Rig.minionOf(boss.model)) : null;
        if (model == null) {
            return;
        }
        float size = model.id().equals("cria") ? 0.7f : 0.55f;
        set(helper, Attribute.SCALE, Puppet.height(model, size) / helper.getHeight());
        helper.setInvisible(true);
        Puppet puppet = new Puppet(plugin, model, helper, size, animated("minions"), () -> {
        });
        helpers.put(helper.getUniqueId(), puppet);
        puppets.add(puppet);
    }

    private ItemDisplay prop(String name, Location at, float size) {
        if (!pack.modelsEnabled() || !animated("spells")) {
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
        props.add(display);
        return display;
    }

    private void fly(ItemDisplay display, Location to, int ticks) {
        if (display != null && display.isValid()) {
            display.setTeleportDuration(ticks);
            Location target = to.clone();
            target.setYaw(display.getLocation().getYaw() + 90);
            target.setPitch(0);
            display.teleport(target);
        }
    }

    private void vanish(ItemDisplay display, int ticks) {
        if (display != null) {
            later(ticks, () -> {
                display.remove();
                props.remove(display);
            });
        }
    }

    private void warn(Supplier<Location> center, double radius, int ticks) {
        if (!plugin.getConfig().getBoolean("warning-rings")) {
            return;
        }
        for (int t = 0; t < ticks; t += 4) {
            later(t, () -> {
                if (mob == null) {
                    return;
                }
                Location at = center.get();
                Particle.DustOptions red = new Particle.DustOptions(Color.RED, 1.4f);
                int points = (int) (radius * 10);
                for (int i = 0; i < points; i++) {
                    double angle = Math.PI * 2 * i / points;
                    at.getWorld().spawnParticle(Particle.DUST,
                            at.clone().add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius), 1, red);
                }
            });
        }
    }

    private void hurtAround(Location at, double radius, double amount) {
        for (Player p : targets(64)) {
            if (p.getWorld() == at.getWorld() && p.getLocation().distanceSquared(at) <= radius * radius) {
                hurt(p, amount);
            }
        }
    }

    private void beam(Location from, Vector direction, Color color, boolean real) {
        if (mob == null) {
            return;
        }
        Particle.DustOptions dust = new Particle.DustOptions(color, real ? 2f : 0.8f);
        Set<Player> struck = new HashSet<>();
        for (double d = 1; d <= 16; d += 0.6) {
            Location point = from.clone().add(direction.clone().multiply(d));
            if (!point.getBlock().isPassable()) {
                break;
            }
            point.getWorld().spawnParticle(Particle.DUST, point, 1, dust);
            if (real) {
                for (Player p : targets(64)) {
                    if (p.getWorld() == point.getWorld()
                            && p.getLocation().add(0, 1, 0).distanceSquared(point) <= 1.7) {
                        struck.add(p);
                    }
                }
            }
        }
        struck.forEach(p -> hurt(p, power(Ability.CRISTALES)));
    }

    private void charge(Vector direction, Set<UUID> done) {
        if (mob == null) {
            return;
        }
        Location next = mob.getLocation().add(direction);
        if (!next.getBlock().isPassable()) {
            next.add(0, 1, 0);
        }
        if (!next.getBlock().isPassable() || !next.clone().add(0, 1, 0).getBlock().isPassable()) {
            return;
        }
        next.setDirection(direction);
        mob.teleport(next);
        next.getWorld().spawnParticle(Particle.CLOUD, next, 8, 0.6, 0.2, 0.6, 0.02);
        spike(next.clone().subtract(direction.clone().multiply(1.5)), 0.9f);
        for (Player p : targets(2.6)) {
            if (done.add(p.getUniqueId())) {
                hurt(p, power(Ability.EMBESTIDA));
                p.setVelocity(direction.clone().multiply(1.1).setY(0.7));
                voice("slam");
            }
        }
    }

    private void voice(String kind) {
        if (mob != null) {
            fx.play(mob.getLocation(), "voices." + boss.model + "." + kind);
        }
    }

    private void rage() {
        raging = true;
        abilityIn = 2;
        finisherIn = 4;
        AttributeInstance speed = mob.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(speed.getBaseValue() * number("difficulty.rage-speed"));
        }
        if (puppet != null) {
            puppet.rage();
        }
        voice("roar");
        fx.play(mob.getLocation(), "sounds.phase");
        targets(plugin.getConfig().getDouble("view-radius"))
                .forEach(p -> text.title(p, "rage-title", "rage-subtitle", "boss", boss.name));
    }

    private void hurt(Player player, double amount) {
        casting = true;
        try {
            player.damage(amount, mob);
        } finally {
            casting = false;
        }
    }

    private void checkPhase() {
        if (mob == null || mob.isDead()) {
            return;
        }
        double percent = mob.getHealth() / mob.getAttribute(Attribute.MAX_HEALTH).getValue() * 100;
        int next = percent <= plugin.getConfig().getDouble("phase-3-percent") ? 3
                : percent <= plugin.getConfig().getDouble("phase-2-percent") ? 2 : 1;
        if (next > phase) {
            phase = next;
            abilityIn = 2;
            fx.play(mob.getLocation(), "sounds.phase");
            AttributeInstance speed = mob.getAttribute(Attribute.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(speed.getBaseValue() * number("difficulty.phase-speed"));
            }
            targets(plugin.getConfig().getDouble("view-radius"))
                    .forEach(p -> text.title(p, "phase-title", "phase-subtitle", "phase", phase, "boss", boss.name));
        }
        if (!raging && percent > 0 && percent <= plugin.getConfig().getDouble("rage-percent")) {
            rage();
        }
        updateBar();
    }


    private static Player attacker(Entity source) {
        if (source instanceof Player player) {
            return player;
        }
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (mob == null) {
            return;
        }
        if (arriving && event.getEntity().getUniqueId().equals(mob.getUniqueId())
                && event.getCause() != EntityDamageEvent.DamageCause.KILL) {
            event.setCancelled(true);
            return;
        }
        if (event.getEntity() == mob || event.getEntity().getUniqueId().equals(mob.getUniqueId())) {
            EntityDamageEvent.DamageCause cause = event.getCause();
            if (cause == EntityDamageEvent.DamageCause.KILL || cause == EntityDamageEvent.DamageCause.VOID) {
                return;
            }
            if (!(event instanceof EntityDamageByEntityEvent by) || attacker(by.getDamager()) == null) {
                event.setCancelled(true);
                return;
            }
            event.setDamage(event.getDamage() * scale);
            if (puppet != null) {
                puppet.hurt();
            }
            return;
        }
        if (casting || !(event instanceof EntityDamageByEntityEvent by)) {
            return;
        }
        Entity source = by.getDamager();
        Puppet hit = helpers.get(event.getEntity().getUniqueId());
        if (hit != null) {
            hit.hurt();
        }
        Puppet attacking = helpers.get(source.getUniqueId());
        if (attacking != null) {
            attacking.attack(Rig.Anim.ATTACK);
        }
        if (puppet != null && source.getUniqueId().equals(mob.getUniqueId())) {
            puppet.attack(Rig.Anim.ATTACK);
        }
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Mob shooter
                && shooter.getUniqueId().equals(mob.getUniqueId())) {
            event.setDamage(boss.damage);
            if (projectile instanceof AbstractArrow arrow) {
                arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
            }
        }
    }

    private boolean fromFight(Entity source) {
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            source = shooter;
        }
        return source.getUniqueId().equals(mob.getUniqueId()) || minions.contains(source);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onProtected(EntityDamageByEntityEvent event) {
        if (mob != null && event.getEntity() instanceof Player && fromFight(event.getDamager())
                && plugin.getConfig().getBoolean("damage-in-protected-regions", true)) {
            event.setCancelled(false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (mob == null || !event.getEntity().getUniqueId().equals(mob.getUniqueId())) {
            return;
        }
        Player player = attacker(event.getDamager());
        if (player == null) {
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            double done = Math.min(event.getFinalDamage(), mob.getHealth()) / scale;
            damage.merge(player.getUniqueId(), done, Double::sum);
        }
        number(Math.min(event.getFinalDamage(), mob.getHealth()) / scale);
        Bukkit.getScheduler().runTask(plugin, this::checkPhase);
    }

    private void number(double amount) {
        if (!plugin.getConfig().getBoolean("damage-numbers") || amount < 0.5) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location at = mob.getLocation().add(random.nextDouble(-0.8, 0.8), mob.getHeight() * 0.8,
                random.nextDouble(-0.8, 0.8));
        TextDisplay label = at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.text(Text.of(text.raw("damage-number", "damage", Math.round(amount))));
            d.setPersistent(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setSeeThrough(true);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setTeleportDuration(18);
        });
        numbers.add(label);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (label.isValid()) {
                label.teleport(at.clone().add(0, 1.3, 0));
            }
        }, 2L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            label.remove();
            numbers.remove(label);
        }, 22L);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (minions.contains(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            Puppet dying = helpers.remove(event.getEntity().getUniqueId());
            if (dying != null) {
                dying.die();
            }
            return;
        }
        if (mob == null || !event.getEntity().getUniqueId().equals(mob.getUniqueId())) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        defeated(event.getEntity().getLocation());
    }

    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        if (mob == null || !event.getEntity().getUniqueId().equals(mob.getUniqueId())) {
            return;
        }
        Mob gone = mob;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (mob == gone) {
                escape();
            }
        });
    }

    @EventHandler
    public void onCombust(EntityCombustEvent event) {
        if (mob != null && (event.getEntity().getUniqueId().equals(mob.getUniqueId())
                || minions.contains(event.getEntity()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlock(EntityChangeBlockEvent event) {
        if (mob != null && (event.getEntity().getUniqueId().equals(mob.getUniqueId())
                || minions.contains(event.getEntity()))) {
            event.setCancelled(true);
        }
    }


    private void defeated(Location at) {
        if (puppet != null) {
            puppet.die();
            puppet = null;
        }
        fx.play(at, "sounds.defeated");
        at.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, at.clone().add(0, 1, 0), 150, 1, 1, 1, 0.5);
        text.broadcast("defeated", "boss", boss.name);
        List<Map.Entry<UUID, Double>> ranking = damage.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed()).toList();
        List<Integer> extra = plugin.getConfig().getIntegerList("top-extra-picks");
        double needed = boss.health * plugin.getConfig().getDouble("min-damage-percent") / 100;
        for (int i = 0; i < ranking.size(); i++) {
            UUID id = ranking.get(i).getKey();
            double done = ranking.get(i).getValue();
            String name = Bukkit.getOfflinePlayer(id).getName();
            if (i < 3) {
                text.broadcast("ranking", "place", i + 1, "player", name, "damage", Math.round(done));
            }
            Player player = Bukkit.getPlayer(id);
            if (done < needed) {
                if (player != null) {
                    text.send(player, "too-little");
                }
                continue;
            }
            stats.add(id, name, done);
            if (player != null) {
                reward(player, boss.picks + (i < extra.size() ? extra.get(i) : 0));
                trophy(player, i == 0);
                if (i == 0) {
                    for (String command : boss.commands) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                                Text.fill(command, "player", player.getName()));
                    }
                }
            }
        }
        stats.save();
        cofres();
        Location spot = at.clone();
        Map<UUID, List<ItemStack>> prize = new HashMap<>(rewards);
        if (animated("death")) {
            celebrate(spot);
            Bukkit.getScheduler().runTaskLater(plugin, () -> chests.drop(spot, prize), 40L);
        } else {
            chests.drop(spot, prize);
        }
        stop();
    }

    private void celebrate(Location at) {
        World world = at.getWorld();
        for (int i = 0; i < 8; i++) {
            int step = i;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Location point = at.clone().add(0, 0.5 + step * 0.45, 0);
                world.spawnParticle(Particle.END_ROD, point, 25, 0.5, 0.3, 0.5, 0.12);
                world.spawnParticle(Particle.EXPLOSION, point, 2, 0.8, 0.4, 0.8);
                world.playSound(point, "entity.firework_rocket.blast", 1.5f, 0.6f + step * 0.1f);
            }, i * 5L);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            world.spawnParticle(Particle.TOTEM_OF_UNDYING, at.clone().add(0, 2, 0), 200, 1.5, 1.5, 1.5, 0.6);
            world.strikeLightningEffect(at);
        }, 40L);
    }

    private void reward(Player player, int picks) {
        if (boss.loot.isEmpty() || picks <= 0) {
            return;
        }
        List<ItemStack> won = rewards.computeIfAbsent(player.getUniqueId(), id -> new ArrayList<>());
        for (int i = 0; i < picks; i++) {
            won.add(boss.loot.get(ThreadLocalRandom.current().nextInt(boss.loot.size())).clone());
        }
    }

    private void trophy(Player player, boolean first) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        ItemStack weapon = items.weaponFor(boss.model);
        double chance = number(first ? "weapons.top-chance" : "weapons.chance");
        if (weapon != null && random.nextDouble(100) < chance) {
            rewards.computeIfAbsent(player.getUniqueId(), id -> new ArrayList<>()).add(weapon);
            text.broadcast("trophy", "player", player.getName(), "boss", boss.name);
        }
        List<ItemStack> set = items.armor(boss.model);
        if (!set.isEmpty() && random.nextDouble(100) < number(first ? "armor.top-chance" : "armor.chance")) {
            rewards.computeIfAbsent(player.getUniqueId(), id -> new ArrayList<>())
                    .add(set.get(random.nextInt(set.size())));
            text.broadcast("armor-drop", "player", player.getName(), "boss", boss.name);
        }
    }

    private void cofres() {
        if (!chests.enabled()) {
            rewards.forEach((id, list) -> {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    chests.give(player, list);
                }
            });
            rewards.clear();
        }
    }
    private void escape() {
        text.broadcast("escaped", "boss", boss.name);
        stop();
    }

    void stop() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        delayed.forEach(BukkitTask::cancel);
        delayed.clear();
        minions.forEach(Entity::remove);
        minions.clear();
        puppets.forEach(Puppet::remove);
        puppets.clear();
        helpers.clear();
        props.forEach(Entity::remove);
        props.clear();
        if (puppet != null) {
            puppet.remove();
            puppet = null;
        }
        if (mob != null) {
            Mob old = mob;
            mob = null;
            if (!old.isDead()) {
                old.remove();
            }
        }
        if (bar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(bar);
            }
            bar = null;
        }
        if (home != null) {
            home.getWorld().removePluginChunkTicket(home.getBlockX() >> 4, home.getBlockZ() >> 4, plugin);
            home = null;
        }
        silence();
        dry();
        flying = false;
        dashing = false;
        damage.clear();
        rewards.clear();
        numbers.forEach(Entity::remove);
        numbers.clear();
        arriving = false;
        if (rankBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(rankBar);
            }
            rankBar = null;
        }
        boss = null;
    }
}
