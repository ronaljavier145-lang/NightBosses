package net.nightfox.nightbosses;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

final class Puppet extends BukkitRunnable {

    private static final int STEP = 2;

    private final Rig.Model model;
    private final Mob mob;
    private final float scale;
    private final List<ItemDisplay> displays = new ArrayList<>();
    private Location at;
    private float yaw;
    private double clock;
    private double attack = -1;
    private Rig.Anim move = Rig.Anim.ATTACK;
    private double death = -1;
    private int combo;
    private final Deque<Location> trail = new ArrayDeque<>();
    private int flash;
    private final Runnable step;
    private int stride;
    private double stepping;
    private double hold;
    private double speed;
    private double gait;
    private boolean rage;
    private final boolean animated;

    Puppet(JavaPlugin plugin, Rig.Model model, Mob mob, float scale, boolean animated, Runnable step) {
        this.animated = animated;
        this.step = step;
        this.model = model;
        this.mob = mob;
        this.scale = scale;
        this.at = mob.getLocation();
        this.yaw = mob.getBodyYaw();
        for (Rig.Part part : model.parts()) {
            ItemStack stack = new ItemStack(Material.PAPER);
            ItemMeta meta = stack.getItemMeta();
            meta.setItemModel(new NamespacedKey("nightbosses", model.id() + "/" + part.name()));
            stack.setItemMeta(meta);
            Location spawn = at.clone();
            spawn.setYaw(yaw);
            spawn.setPitch(0);
            displays.add(at.getWorld().spawn(spawn, ItemDisplay.class, d -> {
                d.setItemStack(stack);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setPersistent(false);
                d.setTeleportDuration(STEP);
                d.setViewRange(2f);
                d.setGlowColorOverride(Color.RED);
                d.setTransformation(transform(part, Rig.pose(model, part, Rig.Anim.IDLE, 0)));
            }));
        }
        runTaskTimer(plugin, 1L, STEP);
    }

    static float scale(Boss boss, Rig.Model model) {
        return (float) (boss.size / 1.8 * (model.id().equals("bestia") ? 1.5 : 1));
    }

    static double height(Rig.Model model, float scale) {
        return model.height() / 16 * scale;
    }

    private Transformation transform(Rig.Part part, double[] p) {
        float unit = scale / 16f;
        return new Transformation(
                new Vector3f((float) (part.x() + p[3]) * unit, (float) (part.y() + p[4]) * unit,
                        (float) (part.z() + p[5]) * unit),
                new Quaternionf().rotationXYZ((float) p[0], (float) p[1], (float) p[2]),
                new Vector3f(scale, scale, scale),
                new Quaternionf());
    }

    void attack(Rig.Anim anim) {
        if (death < 0 && (attack < 0 || move == Rig.Anim.ATTACK || move == Rig.Anim.ATTACK2)) {
            if (anim == Rig.Anim.ATTACK && combo++ % 2 == 1) {
                anim = Rig.Anim.ATTACK2;
            }
            move = anim;
            attack = 0;
        }
    }

    void hurt() {
        flash = 3;
    }

    void rage() {
        rage = true;
        if (Rig.minion(model.id())) {
            return;
        }
        for (int i = 0; i < displays.size(); i++) {
            ItemStack stack = displays.get(i).getItemStack();
            ItemMeta meta = stack.getItemMeta();
            meta.setItemModel(new NamespacedKey("nightbosses",
                    model.id() + "_furia/" + model.parts().get(i).name()));
            stack.setItemMeta(meta);
            displays.get(i).setItemStack(stack);
        }
    }

    Location eyes() {
        return at.clone().add(0, height(model, scale) * 0.85, 0);
    }

    void die() {
        death = 0;
    }

    void remove() {
        cancel();
        displays.forEach(ItemDisplay::remove);
        displays.clear();
    }

    @Override
    public void run() {
        double seconds = STEP / 20.0;
        clock += rage ? seconds * 1.35 : seconds;
        Rig.Anim anim = Rig.Anim.IDLE;
        double time = clock;
        if (death >= 0) {
            death += seconds;
            if (!animated || death > Rig.DEATH_SECONDS + 0.6) {
                remove();
                return;
            }
            anim = Rig.Anim.DEATH;
            time = death;
        } else if (!mob.isValid()) {
            remove();
            return;
        } else {
            Location now = mob.getLocation();
            trail.addLast(now);
            if (trail.size() > 4) {
                trail.removeFirst();
            }
            Location before = trail.getFirst();
            double gone = before.getWorld() == now.getWorld()
                    ? Math.hypot(now.getX() - before.getX(), now.getZ() - before.getZ()) : 0;
            hold = gone > (stepping > 0 ? 0.25 : 0.35) ? 0.15 : hold - seconds;
            stepping = Math.clamp(stepping + (hold > 0 ? seconds : -seconds) / 0.25, 0, 1);
            speed += (gone / Math.max(1, trail.size() - 1) - speed) * 0.2;
            at = now;
            float turn = mob.getBodyYaw() - yaw;
            turn = ((turn % 360) + 540) % 360 - 180;
            yaw += Math.clamp(turn * 0.4f, -18f, 18f);
            if (stepping > 0) {
                gait += seconds * Math.clamp(speed / 0.4, 0.55, 1.0);
            }
            if (attack >= 0) {
                anim = move;
                time = attack;
                attack += seconds;
                if (attack > Rig.seconds(move)) {
                    attack = -1;
                }
            } else if (stepping > 0) {
                anim = Rig.Anim.WALK;
                time = gait;
                if (stepping > 0.5 && ++stride % 6 == 0) {
                    step.run();
                }
            }        }
        if (!animated) {
            anim = Rig.Anim.IDLE;
            time = 0;
        }
        if (flash > 0) {
            flash--;
        }
        Location target = at.clone();
        target.setYaw(yaw);
        target.setPitch(0);
        for (int i = 0; i < displays.size(); i++) {
            ItemDisplay display = displays.get(i);
            display.teleport(target);
            display.setGlowColorOverride(flash > 0 || !rage ? Color.RED : Color.ORANGE);
            display.setGlowing(flash > 0 || rage && death < 0);
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(STEP);
            double[] p = Rig.pose(model, model.parts().get(i), anim, time);
            if (anim == Rig.Anim.WALK && stepping < 1) {
                double[] still = Rig.pose(model, model.parts().get(i), Rig.Anim.IDLE, clock);
                for (int k = 0; k < p.length; k++) {
                    p[k] = still[k] + (p[k] - still[k]) * stepping;
                }
            }
            display.setTransformation(transform(model.parts().get(i), p));
        }
    }
}
