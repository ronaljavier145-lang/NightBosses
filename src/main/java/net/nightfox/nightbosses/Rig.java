package net.nightfox.nightbosses;

import java.util.List;

final class Rig {

    enum Role { HEAD, BODY, ARM_R, ARM_L, LEG_R, LEG_L, CAPE, CRYSTAL_R, CRYSTAL_L, JAW, TAIL, FRONT_R, FRONT_L, BACK_R, BACK_L, STAFF, MACE }

    enum Anim { IDLE, WALK, ATTACK, SMASH, CAST, ROAR, DEATH, ATTACK2, SIT }

    record Part(String name, Role role, double x, double y, double z) {
    }

    record Model(String id, String title, double height, List<Part> parts) {
    }

    static final double DEATH_SECONDS = 2.0;

    static final List<Model> MODELS = List.of(
            new Model("rey", "Rey Zombi", 53, List.of(
                    new Part("leg_r", Role.LEG_R, -5, 17, 0),
                    new Part("leg_l", Role.LEG_L, 5, 17, 0),
                    new Part("body", Role.BODY, 0, 17, 0),
                    new Part("cape", Role.CAPE, 0, 34, -5.5),
                    new Part("arm_r", Role.ARM_R, -13, 32, 0),
                    new Part("mace", Role.MACE, -13, 20, 8),
                    new Part("arm_l", Role.ARM_L, 13, 32, 0),
                    new Part("head", Role.HEAD, 0, 35, 0))),
            new Model("guardian", "Guardián Oscuro", 56, List.of(
                    new Part("leg_r", Role.LEG_R, -5, 20, 0),
                    new Part("leg_l", Role.LEG_L, 5, 20, 0),
                    new Part("body", Role.BODY, 0, 20, 0),
                    new Part("cape", Role.CAPE, 0, 37, -5.5),
                    new Part("arm_r", Role.ARM_R, -12, 35, 0),
                    new Part("arm_l", Role.ARM_L, 12, 35, 0),
                    new Part("head", Role.HEAD, 0, 38, 0),
                    new Part("crystal_r", Role.CRYSTAL_R, -17, 46, -4),
                    new Part("crystal_l", Role.CRYSTAL_L, 17, 46, -4))),
            new Model("bestia", "La Bestia", 38, List.of(
                    new Part("back_r", Role.BACK_R, -9, 15, -13),
                    new Part("back_l", Role.BACK_L, 9, 15, -13),
                    new Part("front_r", Role.FRONT_R, -10, 17, 9),
                    new Part("front_l", Role.FRONT_L, 10, 17, 9),
                    new Part("body", Role.BODY, 0, 22, -2),
                    new Part("tail", Role.TAIL, 0, 27, -21),
                    new Part("head", Role.HEAD, 0, 24, 16),
                    new Part("jaw", Role.JAW, 0, 19, 18))),
            new Model("mago", "Archimago", 56, List.of(
                    new Part("leg_r", Role.LEG_R, -4, 14, 0),
                    new Part("leg_l", Role.LEG_L, 4, 14, 0),
                    new Part("body", Role.BODY, 0, 18, 0),
                    new Part("arm_r", Role.ARM_R, -14, 34, 0),
                    new Part("arm_l", Role.ARM_L, 14, 34, 0),
                    new Part("staff", Role.STAFF, -14, 34, 5),
                    new Part("head", Role.HEAD, 0, 37, 0),
                    new Part("crystal_r", Role.CRYSTAL_R, -18, 22, 0),
                    new Part("crystal_l", Role.CRYSTAL_L, 18, 22, 0))),
            new Model("esqueleto", "Esqueleto", 45, List.of(
                    new Part("leg_r", Role.LEG_R, -3, 17, 0),
                    new Part("leg_l", Role.LEG_L, 3, 17, 0),
                    new Part("body", Role.BODY, 0, 17, 0),
                    new Part("arm_r", Role.ARM_R, -9, 32, 0),
                    new Part("arm_l", Role.ARM_L, 9, 32, 0),
                    new Part("head", Role.HEAD, 0, 35, 0))),
            new Model("bruja", "Bruja", 47, List.of(
                    new Part("leg_r", Role.LEG_R, -3, 15, 0),
                    new Part("leg_l", Role.LEG_L, 3, 15, 0),
                    new Part("body", Role.BODY, 0, 15, 0),
                    new Part("arm_r", Role.ARM_R, -9, 30, 0),
                    new Part("arm_l", Role.ARM_L, 9, 30, 0),
                    new Part("head", Role.HEAD, 0, 33, 0))),
            new Model("golem", "Gólem", 46, List.of(
                    new Part("leg_r", Role.LEG_R, -6, 14, 0),
                    new Part("leg_l", Role.LEG_L, 6, 14, 0),
                    new Part("body", Role.BODY, 0, 14, 0),
                    new Part("arm_r", Role.ARM_R, -14, 31, 0),
                    new Part("arm_l", Role.ARM_L, 14, 31, 0),
                    new Part("head", Role.HEAD, 0, 33, 0))),
            new Model("zombi", "Zombi", 45, List.of(
                    new Part("leg_r", Role.LEG_R, -5, 17, 0),
                    new Part("leg_l", Role.LEG_L, 5, 17, 0),
                    new Part("body", Role.BODY, 0, 17, 0),
                    new Part("arm_r", Role.ARM_R, -10, 32, 0),
                    new Part("arm_l", Role.ARM_L, 10, 32, 0),
                    new Part("head", Role.HEAD, 0, 35, 0))),
            new Model("sombra", "Sombra", 48, List.of(
                    new Part("leg_r", Role.LEG_R, -4, 20, 0),
                    new Part("leg_l", Role.LEG_L, 4, 20, 0),
                    new Part("body", Role.BODY, 0, 20, 0),
                    new Part("arm_r", Role.ARM_R, -9, 35, 0),
                    new Part("arm_l", Role.ARM_L, 9, 35, 0),
                    new Part("head", Role.HEAD, 0, 38, 0))),
            new Model("cria", "Cría", 34, List.of(
                    new Part("back_r", Role.BACK_R, -7, 15, -10),
                    new Part("back_l", Role.BACK_L, 7, 15, -10),
                    new Part("front_r", Role.FRONT_R, -7, 17, 8),
                    new Part("front_l", Role.FRONT_L, 7, 17, 8),
                    new Part("body", Role.BODY, 0, 19, -1),
                    new Part("tail", Role.TAIL, 0, 22, -13),
                    new Part("head", Role.HEAD, 0, 23, 12),
                    new Part("jaw", Role.JAW, 0, 18, 13))));

    static boolean minion(String id) {
        return List.of("zombi", "sombra", "cria", "esqueleto", "bruja", "golem").contains(id);
    }

    static String minionOf(String boss) {
        return switch (boss) {
            case "guardian", "mago" -> "sombra";
            case "bestia" -> "cria";
            default -> "zombi";
        };
    }

    static Model model(String id) {
        return MODELS.stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
    }

    static double seconds(Anim anim) {
        return switch (anim) {
            case ATTACK -> 1.0;
            case SMASH -> 1.8;
            case CAST, ROAR -> 1.6;
            case ATTACK2 -> 1.1;
            case DEATH -> DEATH_SECONDS;
            default -> 0;
        };
    }

    static double[] pose(Model model, Part part, Anim anim, double t) {
        if (part.role() == Role.MACE) {
            Part arm = model.parts().stream().filter(o -> o.role() == Role.ARM_R).findFirst().orElseThrow();
            double[] a = pose(model, arm, anim, t);
            double[] off = rotate(part.x() - arm.x(), part.y() - arm.y(), part.z() - arm.z(), a);
            a[3] += arm.x() + off[0] - part.x();
            a[4] += arm.y() + off[1] - part.y();
            a[5] += arm.z() + off[2] - part.z();
            return a;
        }        double[] p = new double[6];
        switch (model.id()) {
            case "rey", "zombi", "esqueleto", "golem" -> king(p, part, anim, t);
            case "guardian", "sombra", "bruja" -> guardian(p, part, anim, t);
            case "mago" -> mage(p, part, anim, t);
            default -> beast(p, part, anim, t);
        }
        return p;
    }

    private static double key(double t, double... frames) {
        if (t <= frames[0]) {
            return frames[1];
        }
        for (int i = 2; i < frames.length; i += 2) {
            if (t < frames[i]) {
                double k = (t - frames[i - 2]) / (frames[i] - frames[i - 2]);
                k = k * k * (3 - 2 * k);
                return frames[i - 1] + (frames[i + 1] - frames[i - 1]) * k;
            }
        }
        return frames[frames.length - 1];
    }

    private static double wave(double t, double hertz) {
        return Math.sin(t * Math.PI * 2 * Math.min(hertz, 2));
    }

    private static void turn(double[] p, double rx, double ry, double rz) {
        p[0] += rx;
        p[1] += ry;
        p[2] += rz;
    }

    private static void move(double[] p, double dx, double dy, double dz) {
        p[3] += dx;
        p[4] += dy;
        p[5] += dz;
    }

    private static void swing(double[] p, Part part, double px, double py, double pz, double rx, double ry, double rz) {
        double x = part.x() + p[3] - px;
        double y = part.y() + p[4] - py;
        double z = part.z() + p[5] - pz;
        double x1 = x * Math.cos(rz) - y * Math.sin(rz);
        double y1 = x * Math.sin(rz) + y * Math.cos(rz);
        double x2 = x1 * Math.cos(ry) + z * Math.sin(ry);
        double z2 = -x1 * Math.sin(ry) + z * Math.cos(ry);
        double y3 = y1 * Math.cos(rx) - z2 * Math.sin(rx);
        double z3 = y1 * Math.sin(rx) + z2 * Math.cos(rx);
        move(p, x2 - x, y3 - y, z3 - z);
        double[] own = {p[0], p[1], p[2]};
        double[] body = {rx, ry, rz};
        double[] a = turned(1, 0, 0, own, body);
        double[] b = turned(0, 1, 0, own, body);
        double[] c = turned(0, 0, 1, own, body);
        p[0] = Math.atan2(-c[1], c[2]);
        p[1] = Math.asin(Math.max(-1, Math.min(1, c[0])));
        p[2] = Math.atan2(-b[0], a[0]);
    }

    private static double[] turned(double x, double y, double z, double[] first, double[] then) {
        double[] v = rotate(x, y, z, first);
        return rotate(v[0], v[1], v[2], then);
    }


    private static void king(double[] p, Part part, Anim anim, double t) {
        Role role = part.role();
        boolean upper = role != Role.LEG_R && role != Role.LEG_L;
        double leanX = 0, twist = 0, roll = 0, sink = 0;
        switch (anim) {
            case IDLE -> {
                leanX = 0.1 + wave(t, 0.35) * 0.03;
                roll = wave(t, 0.2) * 0.04;
                sink = wave(t, 0.35) * 0.6;
                switch (role) {
                    case HEAD -> turn(p, 0.05, wave(t, 0.15) * 0.35, key(t % 5, 3.8, 0, 4.0, 0.35, 4.5, 0.35, 4.7, 0));
                    case ARM_R -> turn(p, -0.15 + wave(t, 0.35) * 0.08, 0, -0.12);
                    case ARM_L -> turn(p, -0.25 + key(t % 4, 2.6, 0, 2.7, -0.3, 2.8, 0, 2.9, -0.3, 3.0, 0), 0, 0.1);
                    case CAPE -> turn(p, 0.06 + wave(t, 0.35) * 0.04, 0, 0);
                    default -> {
                    }
                }
                double g = t % 14;
                if (role == Role.ARM_R) {
                    turn(p, key(g, 4, 0, 4.8, -1.25, 5.2, -0.1, 5.7, -1.25, 6.1, -0.1, 7, 0), 0, 0);
                } else if (role == Role.ARM_L) {
                    double beat = key(g, 10, 0, 10.5, 1, 12, 1, 12.5, 0);
                    turn(p, beat * (-1.0 + wave(t, 2.5) * 0.3), 0, -0.55 * beat);
                } else if (role == Role.HEAD) {
                    double laugh = key(g, 10, 0, 10.5, 1, 12, 1, 12.5, 0);
                    turn(p, laugh * (-0.45 + wave(t, 4) * 0.14), 0, 0);
                }
            }
            case ATTACK2 -> {
                leanX = key(t, 0, 0, 0.45, -0.25, 0.65, 0.5, 0.9, 0.3, 1.1, 0);
                sink = key(t, 0.4, 0, 0.55, -2, 0.8, -2, 1.1, 0);
                switch (role) {
                    case ARM_R -> turn(p, key(t, 0, 0, 0.45, -2.5, 0.7, -0.55, 0.9, -0.3, 1.1, 0), 0, key(t, 0, 0, 0.45, -0.85, 0.7, -0.4, 0.9, -0.25, 1.1, 0));
                    case ARM_L -> turn(p, key(t, 0, 0, 0.4, -1.0, 0.55, 0.5, 1.1, 0), 0, 0.25);
                    case LEG_R -> turn(p, key(t, 0, 0, 0.55, -0.45, 0.8, -0.45, 1.1, 0), 0, 0);
                    case HEAD -> turn(p, key(t, 0, 0, 0.4, -0.3, 0.55, 0.25, 1.1, 0), 0, 0);
                    case CAPE -> turn(p, key(t, 0, 0, 0.55, 0.7, 1.1, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case WALK -> {
                double step = wave(t, 0.8);
                leanX = 0.22;
                roll = step * 0.13;
                twist = step * 0.1;
                sink = Math.abs(step) * 1.4;
                switch (role) {
                    case LEG_R -> turn(p, step * 0.6, 0, 0);
                    case LEG_L -> turn(p, -step * 0.35, 0, 0);
                    case HEAD -> turn(p, -0.15, -step * 0.15, -step * 0.2);
                    case ARM_R -> turn(p, 0.15 + step * 0.25, 0, -0.2);
                    case ARM_L -> turn(p, -1.35 + step * 0.15, 0, 0.05);
                    case CAPE -> turn(p, 0.35 + Math.abs(step) * 0.15, 0, -step * 0.1);
                    default -> {
                    }
                }
            }
            case ATTACK -> {
                twist = key(t, 0, 0, 0.25, -0.75, 0.42, 0.8, 0.65, 0.8, 1.0, 0);
                leanX = 0.1 + key(t, 0, 0, 0.42, 0.2, 1.0, 0);
                switch (role) {
                    case ARM_R -> turn(p, key(t, 0, 0, 0.25, -1.6, 0.42, -1.4, 0.65, -1.2, 1.0, 0),
                            key(t, 0, 0, 0.25, -0.7, 0.42, 0.9, 0.65, 0.9, 1.0, 0),
                            key(t, 0, 0, 0.25, -0.5, 0.42, 0, 1.0, 0));
                    case ARM_L -> turn(p, key(t, 0, 0, 0.42, 0.6, 1.0, 0), 0, key(t, 0, 0, 0.42, 0.5, 1.0, 0));
                    case HEAD -> turn(p, 0, -twist * 0.5, 0);
                    case CAPE -> turn(p, key(t, 0, 0, 0.42, 0.5, 1.0, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case SMASH -> {
                leanX = key(t, 0, 0, 0.8, -0.35, 1.0, 0.75, 1.35, 0.7, 1.8, 0);
                sink = key(t, 0, 0, 0.8, 1.5, 1.0, -5, 1.35, -5, 1.8, 0);
                double arms = key(t, 0, 0, 0.6, -2.35, 0.85, -2.55, 1.0, -0.9, 1.35, -0.9, 1.8, 0);
                switch (role) {
                    case ARM_R -> turn(p, arms, 0, key(t, 0, 0, 0.6, -0.9, 0.85, -0.9, 1.0, -0.2, 1.35, -0.2, 1.8, 0));
                    case ARM_L -> turn(p, arms, key(t, 0, 0, 0.6, -0.25, 1.35, -0.25, 1.8, 0), 0);
                    case HEAD -> turn(p, key(t, 0, 0, 0.8, -0.2, 1.0, -0.4, 1.8, 0), 0, 0);
                    case LEG_R -> turn(p, key(t, 0, 0, 1.0, -0.45, 1.35, -0.45, 1.8, 0), 0, 0);
                    case LEG_L -> turn(p, key(t, 0, 0, 1.0, 0.45, 1.35, 0.45, 1.8, 0), 0, 0);
                    case CAPE -> turn(p, key(t, 0, 0, 0.8, 0.1, 1.05, 1.1, 1.35, 0.3, 1.8, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case CAST -> {
                double on = key(t, 0, 0, 0.5, 1, 1.15, 1, 1.6, 0);
                double swirl = key(t, 0.3, 0, 0.55, 1, 1.1, 1, 1.4, 0);
                double turnX = Math.cos((t - 0.5) * Math.PI * 2.5) * swirl;
                double turnZ = Math.sin((t - 0.5) * Math.PI * 2.5) * swirl;
                leanX = -0.12 * on + turnX * 0.06;
                sink = 0;
                switch (role) {
                    case ARM_R -> turn(p, -2.4 * on + turnX * 0.35, 0, -0.95 * on + turnZ * 0.3);
                    case ARM_L -> turn(p, -0.5 * on - turnX * 0.25, 0, 1.2 * on + turnZ * 0.25);
                    case HEAD -> turn(p, -0.45 * on, turnZ * 0.15, 0);
                    case CAPE -> turn(p, (0.4 + wave(t, 2) * 0.15) * on, 0, 0);
                    default -> {
                    }
                }
            }
            case ROAR -> {
                double on = key(t, 0, 0, 0.55, 1, 1.15, 1, 1.6, 0);
                double armX = key(t, 0, 0, 0.35, -0.9, 0.65, 0.4, 1.15, 0.4, 1.6, 0);
                double armZ = key(t, 0, 0, 0.35, 0.15, 0.65, -1.0, 1.15, -1.0, 1.6, 0);
                double flex = wave(t, 1.8) * 0.16 * key(t, 0.6, 0, 0.75, 1, 1.1, 1, 1.3, 0);
                leanX = key(t, 0, 0, 0.35, 0.4, 0.65, -0.3, 1.15, -0.3, 1.6, 0);
                sink = -2.5 * on;
                switch (role) {
                    case ARM_R -> turn(p, armX + flex, 0, armZ - flex);
                    case ARM_L -> turn(p, armX + flex, 0, -armZ + flex);
                    case HEAD -> turn(p, -0.55 * on, wave(t, 2) * 0.22 * on, 0);
                    case LEG_R -> turn(p, 0, 0, -0.2 * on);
                    case LEG_L -> turn(p, 0, 0, 0.2 * on);
                    case CAPE -> turn(p, (0.6 + wave(t, 2) * 0.15) * on, 0, 0);
                    default -> {
                    }
                }
            }
            case DEATH -> {
                double tip = key(t, 0, 0, 0.45, 0.12, 1.5, -Math.PI / 2);
                swing(p, part, 0, 0, 0, 0, 0, tip);
                move(p, 0, 13 * Math.max(0, -tip) / (Math.PI / 2), 0);
                return;
            }
        }
        move(p, 0, sink, 0);
        if (upper) {
            swing(p, part, 0, 17 + sink, 0, leanX, twist, roll);
        }
    }


    private static void guardian(double[] p, Part part, Anim anim, double t) {
        Role role = part.role();
        boolean crystal = role == Role.CRYSTAL_R || role == Role.CRYSTAL_L;
        boolean upper = role != Role.LEG_R && role != Role.LEG_L && !crystal;
        double side = role == Role.CRYSTAL_R || role == Role.ARM_R || role == Role.LEG_R ? -1 : 1;
        double leanX = 0, twist = 0, sink = 0, hover = 0;
        double wide = 1, spin = 0.25, lift = 0;
        switch (anim) {
            case IDLE -> {
                sink = wave(t, 0.3) * 0.5;
                switch (role) {
                    case HEAD -> turn(p, 0, key(t % 10, 3, 0, 3.6, 0.5, 5, 0.5, 6.2, -0.5, 7.6, -0.5, 8.2, 0), 0);
                    case ARM_R -> turn(p, -0.3 + wave(t, 0.3) * 0.04, 0, -0.08);
                    case ARM_L -> turn(p, wave(t, 0.3) * 0.04, 0, 0.1);
                    case CAPE -> turn(p, 0.07 + wave(t, 0.3) * 0.05, 0, 0);
                    default -> {
                    }
                }
                double g = t % 14;
                double salute = key(g, 4, 0, 4.7, 1, 6.3, 1, 7, 0);
                double guard = key(g, 10, 0, 10.6, 1, 12, 1, 12.6, 0);
                if (role == Role.ARM_R) {
                    turn(p, -2.2 * salute, 0, 0.2 * salute);
                } else if (role == Role.ARM_L) {
                    turn(p, -1.5 * guard, 0, -0.3 * guard);
                } else if (role == Role.HEAD) {
                    turn(p, 0.3 * salute, wave(t, 0.8) * 0.3 * guard, 0);
                } else if (role == Role.LEG_R) {
                    turn(p, key(g, 10, 0, 10.3, -0.5, 10.55, 0), 0, 0);
                } else if (crystal) {
                    lift = 8 * salute;
                }
            }
            case ATTACK2 -> {
                twist = key(t, 0, 0, 0.35, -0.9, 0.55, 0.9, 0.75, 0.9, 1.1, 0);
                leanX = key(t, 0, 0, 0.55, 0.2, 1.1, 0);
                switch (role) {
                    case ARM_R -> turn(p, key(t, 0, 0, 0.35, -1.5, 0.75, -1.5, 1.1, 0), 0,
                            key(t, 0, 0, 0.35, -0.9, 0.55, 0.5, 0.75, 0.5, 1.1, 0));
                    case ARM_L -> turn(p, 0, 0, key(t, 0, 0, 0.35, 0.8, 0.75, 0.8, 1.1, 0));
                    case LEG_R -> turn(p, key(t, 0, 0, 0.55, -0.35, 0.75, -0.35, 1.1, 0), 0, 0);
                    case CAPE -> turn(p, key(t, 0, 0, 0.55, 0.9, 1.1, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case WALK -> {
                double step = wave(t, 1.0);
                leanX = 0.08;
                sink = Math.abs(step) * 0.9;
                switch (role) {
                    case LEG_R -> turn(p, step * 0.55, 0, 0);
                    case LEG_L -> turn(p, -step * 0.55, 0, 0);
                    case ARM_R -> turn(p, -0.7 + step * 0.08, 0, -0.05);
                    case ARM_L -> turn(p, step * 0.6, 0, 0.1);
                    case CAPE -> turn(p, 0.55 + wave(t, 2.0) * 0.1, 0, 0);
                    default -> {
                    }
                }
                lift = -2;
            }
            case ATTACK -> {
                twist = key(t, 0, 0, 0.3, -0.55, 0.45, 0.45, 0.65, 0.45, 1.0, 0);
                leanX = key(t, 0, 0, 0.3, -0.1, 0.45, 0.3, 0.65, 0.3, 1.0, 0);
                switch (role) {
                    case ARM_R -> {
                        turn(p, key(t, 0, 0, 0.3, 0.5, 0.45, -1.55, 0.65, -1.55, 1.0, 0), 0, 0);
                        move(p, 0, 0, key(t, 0, 0, 0.3, -5, 0.45, 9, 0.65, 9, 1.0, 0));
                    }
                    case ARM_L -> turn(p, key(t, 0, 0, 0.3, -0.9, 0.45, 0.5, 1.0, 0), 0, 0.2);
                    case LEG_R -> turn(p, key(t, 0, 0, 0.45, -0.5, 0.65, -0.5, 1.0, 0), 0, 0);
                    case LEG_L -> turn(p, key(t, 0, 0, 0.45, 0.4, 0.65, 0.4, 1.0, 0), 0, 0);
                    case CAPE -> turn(p, key(t, 0, 0, 0.45, 0.8, 1.0, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case SMASH -> {
                leanX = key(t, 0, 0, 0.8, -0.2, 1.0, 0.5, 1.4, 0.5, 1.8, 0);
                sink = key(t, 0, 0, 1.0, 0, 1.1, -7, 1.4, -7, 1.8, 0);
                double arms = key(t, 0, 0, 0.6, -2.9, 0.85, -3.15, 1.0, -0.45, 1.4, -0.45, 1.8, 0);
                lift = key(t, 0, 0, 0.8, 9, 1.0, -24, 1.4, -24, 1.8, 0);
                wide = key(t, 0, 1, 0.8, 0.4, 1.0, 1.7, 1.8, 1);
                switch (role) {
                    case ARM_R -> turn(p, arms, 0, key(t, 0, 0, 0.6, 0.2, 1.4, 0.2, 1.8, 0));
                    case ARM_L -> turn(p, arms, 0, key(t, 0, 0, 0.6, -0.2, 1.4, -0.2, 1.8, 0));
                    case LEG_R -> turn(p, key(t, 0, 0, 1.1, -0.9, 1.4, -0.9, 1.8, 0), 0, 0);
                    case LEG_L -> turn(p, key(t, 0, 0, 1.1, 0.9, 1.4, 0.9, 1.8, 0), 0, 0);
                    case CAPE -> turn(p, key(t, 0, 0, 1.0, 0.2, 1.15, 1.2, 1.5, 0.3, 1.8, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case CAST -> {
                double on = key(t, 0, 0, 0.55, 1, 1.25, 1, 1.6, 0);
                hover += 7 * on;
                wide = 1 - 0.45 * on;
                lift = 9 * on;
                spin = 0.25 + 1.75 * on;
                switch (role) {
                    case ARM_R -> turn(p, -0.4 * on, 0, -2.0 * on);
                    case ARM_L -> turn(p, -0.4 * on, 0, 2.0 * on);
                    case HEAD -> turn(p, -0.4 * on, 0, 0);
                    case LEG_R -> turn(p, 0.25 * on, 0, -0.06 * on);
                    case LEG_L -> turn(p, 0.45 * on, 0, 0.06 * on);
                    case CAPE -> turn(p, (0.55 + wave(t, 2.5) * 0.2) * on, 0, 0);
                    default -> {
                    }
                }
            }
            case ROAR -> {
                double on = key(t, 0, 0, 0.4, 1, 1.25, 1, 1.6, 0);
                leanX = 0.12 * on;
                wide = 1 + 0.9 * on;
                lift = -12 * on;
                spin = 0.25 + 1.0 * on;
                switch (role) {
                    case ARM_R -> {
                        turn(p, key(t, 0, 0, 0.4, -1.8, 0.65, -0.6, 1.25, -0.6, 1.6, 0), 0, -0.35 * on);
                    }
                    case ARM_L -> turn(p, -1.9 * on, -0.3 * on, 0.2 * on);
                    case HEAD -> turn(p, 0.2 * on, wave(t, 4) * 0.12 * on, 0);
                    case LEG_R -> turn(p, -0.3 * on, 0, -0.12 * on);
                    case LEG_L -> turn(p, 0.3 * on, 0, 0.12 * on);
                    case CAPE -> turn(p, (0.4 + wave(t, 4) * 0.15) * on, 0, 0);
                    default -> {
                    }
                }
            }
            case DEATH -> {
                double fall = key(t, 0.7, 0, 1.6, 1);
                if (crystal) {
                    move(p, side * 8 * fall, key(t, 0, 0, 0.7, 10, 1.2, -42), 0);
                    turn(p, side * 1.2 * fall, t * 6 * (1 - fall), 0);
                    return;
                }
                switch (role) {
                    case ARM_R -> turn(p, -0.8 * fall, 0, -1.2 * fall);
                    case ARM_L -> turn(p, -0.8 * fall, 0, 1.2 * fall);
                    case HEAD -> {
                        turn(p, key(t, 0, 0, 0.6, 0.6, 1.6, -0.2), 0, 0);
                        move(p, 0, 0, -4 * fall);
                    }
                    default -> {
                    }
                }
                swing(p, part, 0, 3, -4, -1.52 * fall, 0, 0);
                return;
            }
        }
        if (crystal) {
            double lap = anim == Anim.CAST || anim == Anim.ROAR ? Math.PI * 2 * key(t, 0, 0, 1.6, 1) : 0;
            double angle = (side < 0 ? Math.PI : 0) + wave(t, 0.05) * 0.3 + lap;
            move(p, Math.cos(angle) * 17 * wide - side * 17,
                    wave(t, 0.7) * 2.2 * side + lift + hover, Math.sin(angle) * 14 * wide);
            turn(p, 0, t * Math.PI * 2 * 0.4 + lap, 0);
            return;
        }
        move(p, 0, sink + hover, 0);
        if (upper) {
            swing(p, part, 0, 20 + sink + hover, 0, leanX, twist, 0);
        }
    }


    private static void mage(double[] p, Part part, Anim anim, double t) {
        Role role = part.role();
        boolean orb = role == Role.CRYSTAL_R || role == Role.CRYSTAL_L;
        double side = role == Role.CRYSTAL_R || role == Role.ARM_R || role == Role.LEG_R ? -1 : 1;
        double hover = 3 + wave(t, 0.45) * 1.8, lean = 0, spin = 0.2, wide = 1, lift = 0, yaw = 0;
        switch (anim) {
            case IDLE -> {
                if (role == Role.HEAD) {
                    turn(p, 0.05, wave(t, 0.18) * 0.4, wave(t, 0.3) * 0.08);
                } else if (role == Role.ARM_L) {
                    turn(p, -0.5 + wave(t, 0.45) * 0.15, 0, 0.3);
                }
                double read = key(t % 14, 10, 0, 10.6, 1, 12.4, 1, 13, 0);
                if (role == Role.ARM_L) {
                    turn(p, -0.9 * read, 0, -0.5 * read);
                } else if (role == Role.HEAD) {
                    turn(p, 0.4 * read, 0, 0);
                }
            }
            case ATTACK2 -> {
                yaw = key(t, 0, 0, 0.35, -0.7, 0.6, 0.7, 0.75, 0.7, 1.1, 0);
                if (role == Role.ARM_L) {
                    turn(p, key(t, 0, 0, 0.6, 0.6, 1.1, 0), 0, 0.5);
                }
            }
            case WALK -> {
                lean = 0.25;
                hover = 4 + wave(t, 1.2);
                if (role == Role.ARM_L) {
                    turn(p, 0.5, 0, 0.35);
                } else if (role == Role.LEG_R || role == Role.LEG_L) {
                    turn(p, 0.5 + wave(t, 1.2) * 0.1 * side, 0, 0);
                }
            }
            case ATTACK -> {
                yaw = key(t, 0, 0, 0.3, -0.6, 0.5, 0.5, 1.0, 0);
                if (role == Role.ARM_L) {
                    turn(p, key(t, 0, 0, 0.5, 0.7, 1.0, 0), 0, 0.3);
                }
            }
            case SMASH -> {
                hover = 3 + key(t, 0, 0, 0.8, 9, 1.0, -3, 1.4, -3, 1.8, 0);
                yaw = key(t, 0, 0, 1.05, Math.PI * 2, 1.8, Math.PI * 2);
                lift = key(t, 0, 0, 0.8, 12, 1.0, -18, 1.8, 0);
                if (role == Role.ARM_L) {
                    turn(p, key(t, 0, 0, 0.7, -3.0, 1.0, -0.6, 1.8, 0), 0, key(t, 0, 0, 0.7, 0.3, 1.8, 0));
                }
            }
            case CAST -> {
                double on = key(t, 0, 0, 0.5, 1, 1.25, 1, 1.6, 0);
                hover += 5 * on;
                spin = 0.2 + 2 * on;
                wide = 1 - 0.3 * on;
                lift = 6 * on;
                lean = -0.15 * on;
                if (role == Role.ARM_L) {
                    turn(p, -1.6 * on, -0.3 * on, wave(t, 8) * 0.12 * on);
                } else if (role == Role.HEAD) {
                    turn(p, -0.25 * on, 0, 0);
                }
            }
            case ROAR -> {
                double on = key(t, 0, 0, 0.45, 1, 1.25, 1, 1.6, 0);
                hover += 8 * on;
                spin = 0.2 + 1.2 * on;
                wide = 1 + 0.6 * on;
                if (role == Role.ARM_L) {
                    turn(p, -2.8 * on, 0, 0.5 * on);
                } else if (role == Role.HEAD) {
                    turn(p, -0.5 * on, wave(t, 6) * 0.2 * on, 0);
                }
            }
            case DEATH -> {
                double fall = key(t, 0.8, 0, 1.6, 1);
                hover = key(t, 0, 3, 0.8, 8, 1.9, 0);
                yaw = key(t, 0, 0, 1.8, Math.PI * 2);
                wide = 1 + 1.5 * fall;
                lift = -30 * fall;
                if (role == Role.ARM_L) {
                    turn(p, 0, 0, side * 2.2 * key(t, 0, 0, 0.6, 1, 1.6, 0.2));
                } else if (role == Role.HEAD) {
                    turn(p, -0.25 * fall, 0, 0);
                }
            }
        }
        if (orb) {
            double lap = anim == Anim.CAST || anim == Anim.ROAR ? Math.PI * 2 * key(t, 0, 0, 1.6, 1) : 0;
            double angle = (side < 0 ? Math.PI : 0) + t * 0.44 + lap;
            move(p, Math.cos(angle) * 18 * wide - side * 18, hover + lift + wave(t + side, 0.8) * 2,
                    Math.sin(angle) * 15 * wide);
            turn(p, 0, -angle, 0);
            return;
        }
        if (role == Role.ARM_R || role == Role.STAFF) {
            double[] arm = mageArm(anim, t);
            if (role == Role.ARM_R) {
                turn(p, arm[0], arm[1], arm[2]);
            } else {
                double[] staff = mageStaff(anim, t, arm);
                double[] hand = rotate(0, -15, 5, arm);
                double[] top = rotate(0, 15, 0, staff);
                move(p, -14 + hand[0] + top[0] - part.x(), 34 + hand[1] + top[1] - part.y(), hand[2] + top[2] - part.z());
                turn(p, staff[0], staff[1], staff[2]);
            }
        }
        move(p, 0, hover, 0);
        double[] own = {p[0], p[1], p[2]};
        swing(p, part, 0, 18 + hover, 0, lean, yaw, 0);
        double[] x = spun(rotate(1, 0, 0, own), lean, yaw);
        double[] y = spun(rotate(0, 1, 0, own), lean, yaw);
        double[] z = spun(rotate(0, 0, 1, own), lean, yaw);
        p[0] = Math.atan2(-z[1], z[2]);
        p[1] = Math.asin(Math.max(-1, Math.min(1, z[0])));
        p[2] = Math.atan2(-y[0], x[0]);
    }

    private static double[] spun(double[] v, double lean, double yaw) {
        double[] turned = rotate(v[0], v[1], v[2], new double[]{0, yaw, 0});
        return rotate(turned[0], turned[1], turned[2], new double[]{lean, 0, 0});
    }

    private static double[] mageArm(Anim anim, double t) {
        double on = key(t, 0, 0, 0.45, 1, 1.25, 1, 1.6, 0);
        return switch (anim) {
            case IDLE -> {
                double twirl = key(t % 14, 4, 0, 4.6, 1, 6.4, 1, 7, 0);
                yield new double[]{-0.25 - 0.9 * twirl, 0, -0.15 + wave(t, 0.45) * 0.05 - 0.3 * twirl};
            }
            case ATTACK2 -> new double[]{key(t, 0, 0, 0.35, -1.5, 0.75, -1.5, 1.1, 0), 0,
                    key(t, 0, 0, 0.35, -0.8, 0.6, 0.3, 0.75, 0.3, 1.1, 0)};
            case SIT -> new double[]{-0.25, 0, -0.15};
            case WALK -> new double[]{0.5, 0, -0.35};
            case ATTACK -> new double[]{key(t, 0, 0, 0.3, -2.6, 0.5, -0.7, 0.7, -0.7, 1.0, 0), 0, 0};
            case SMASH -> new double[]{key(t, 0, 0, 0.35, -2.6, 1.0, -2.6, 1.2, -0.9, 1.4, -0.9, 1.8, 0), 0,
                    key(t, 0, 0, 0.35, 1, 1.0, 1, 1.2, 0, 1.8, 0) * (-0.3 + wave(t, 2.5) * 0.25)};
            case CAST -> new double[]{key(t, 0, 0, 0.3, -2.6, 0.9, -2.8, 1.05, -1.3, 1.3, -1.3, 1.6, 0), 0,
                    key(t, 0, 0, 0.3, 1, 0.8, 1, 1.0, 0, 1.6, 0) * (-0.3 + wave(t, 2.5) * 0.25)};
            case ROAR -> new double[]{-2.8 * on, 0, -0.5 * on};
            case DEATH -> new double[]{0, 0, -2.2 * key(t, 0, 0, 0.6, 1, 1.6, 0.2)};
        };
    }

    private static double[] mageStaff(Anim anim, double t, double[] arm) {
        double on = key(t, 0, 0, 0.45, 1, 1.25, 1, 1.6, 0);
        return switch (anim) {
            case ATTACK -> new double[]{key(t, 0, 0, 0.3, -0.5, 0.5, 1.3, 0.7, 1.3, 1.0, 0), 0, 0};
            case ATTACK2 -> new double[]{key(t, 0, 0, 0.35, 1.45, 0.75, 1.45, 1.1, 0), 0,
                    key(t, 0, 0, 0.35, 1.0, 0.6, -0.9, 0.75, -0.9, 1.1, 0)};
            case IDLE -> {
                double twirl = key(t % 14, 4, 0, 4.6, 1, 6.4, 1, 7, 0);
                yield new double[]{arm[0] * (1 - twirl), 0, arm[2] * (1 - twirl)
                        + key(t % 14, 4.6, 0, 6.4, Math.PI * 4)};
            }
            case SMASH -> {
                double up = key(t, 0, 0, 0.35, 1, 1.0, 1, 1.2, 0, 1.8, 0);
                yield new double[]{up * Math.cos(t * Math.PI * 2.5) * 0.4 + key(t, 1.0, 0, 1.2, 1.2, 1.4, 1.2, 1.8, 0),
                        0, up * (0.35 + wave(t, 2.5) * 0.45)};
            }
            case CAST -> {
                double spinning = key(t, 0, 0, 0.3, 1, 0.8, 1, 0.95, 0, 1.6, 0);
                yield new double[]{spinning * Math.cos(t * Math.PI * 2.5) * 0.45
                        + key(t, 0.8, 0, 0.9, -0.5, 1.05, 1.6, 1.3, 1.6, 1.6, 0), 0,
                        spinning * (0.35 + wave(t, 2.5) * 0.5)};
            }
            case ROAR -> new double[]{0, 0, 0.35 * on};
            default -> arm;
        };
    }

    private static double[] rotate(double x, double y, double z, double[] r) {
        double x1 = x * Math.cos(r[2]) - y * Math.sin(r[2]);
        double y1 = x * Math.sin(r[2]) + y * Math.cos(r[2]);
        double x2 = x1 * Math.cos(r[1]) + z * Math.sin(r[1]);
        double z2 = -x1 * Math.sin(r[1]) + z * Math.cos(r[1]);
        return new double[]{x2, y1 * Math.cos(r[0]) - z2 * Math.sin(r[0]), y1 * Math.sin(r[0]) + z2 * Math.cos(r[0])};
    }


    private static void beast(double[] p, Part part, Anim anim, double t) {
        Role role = part.role();
        boolean front = role == Role.FRONT_R || role == Role.FRONT_L;
        boolean back = role == Role.BACK_R || role == Role.BACK_L;
        double side = role == Role.FRONT_R || role == Role.BACK_R ? -1 : 1;
        double rear = 0, sink = 0, shake = 0;
        switch (anim) {
            case IDLE -> {
                sink = back || front ? 0 : wave(t, 0.5) * 0.7;
                switch (role) {
                    case HEAD, JAW -> {
                        double sniff = key(t % 10, 4, 0, 4.8, 1, 6.6, 1, 7.4, 0);
                        turn(p, 0.04 + 0.38 * sniff + wave(t, 6) * 0.03 * sniff, wave(t, 0.2) * 0.22, 0);
                        move(p, 0, -5 * sniff, 0);
                        if (role == Role.JAW) {
                            turn(p, 0.1 + Math.max(0, wave(t, 1.0)) * 0.14, 0, 0);
                        }
                    }
                    case TAIL -> turn(p, wave(t, 0.5) * 0.1, wave(t, 0.35) * 0.5, 0);
                    case FRONT_R -> turn(p, key(t % 10, 8, 0, 8.7, -0.45, 9.4, 0.1, 9.9, 0), 0, 0);
                    default -> {
                    }
                }
                double howl = key(t % 17, 12, 0, 12.6, 1, 14, 1, 14.6, 0);
                if (role == Role.HEAD) {
                    turn(p, -0.75 * howl, 0, wave(t, 5) * 0.1 * howl);
                } else if (role == Role.JAW) {
                    turn(p, -0.25 * howl, 0, wave(t, 5) * 0.1 * howl);
                    move(p, 0, 2 * howl, -2 * howl);
                } else if (role == Role.TAIL) {
                    turn(p, 0.6 * howl, wave(t, 2.5) * 0.5 * howl, 0);
                }
            }
            case SIT -> {
                double down = key(t, 0, 0, 0.7, 1);
                double howl = key(t % 9, 5, 0, 5.6, 1, 7, 1, 7.6, 0);
                rear = -0.42 * down;
                sink = -9 * down;
                switch (role) {
                    case BACK_R, BACK_L -> turn(p, -1.45 * down, 0, side * 0.12 * down);
                    case FRONT_R, FRONT_L -> turn(p, 0.42 * down, 0, 0);
                    case HEAD -> turn(p, (0.36 - 0.8 * howl) * down, wave(t, 0.18) * 0.3 * (1 - howl) * down, 0);
                    case JAW -> {
                        turn(p, (0.36 - 0.35 * howl) * down, wave(t, 0.18) * 0.3 * (1 - howl) * down, 0);
                        move(p, 0, 2 * howl, -2 * howl);
                    }
                    case TAIL -> turn(p, 0.25 * down, wave(t, 0.7) * 0.55 * down, 0);
                    default -> {
                    }
                }
            }
            case ATTACK2 -> {
                rear = key(t, 0, 0, 0.3, -0.3, 0.8, -0.22, 1.1, 0);
                double bite = key(t, 0, 0, 0.25, 0.35, 0.45, -0.35, 0.65, -0.35, 0.85, 0.3, 1.1, 0);
                switch (role) {
                    case FRONT_R -> turn(p, key(t, 0, 0, 0.25, -1.3, 0.45, 0.35, 1.1, 0),
                            key(t, 0, 0, 0.25, -0.5, 0.45, 0.6, 1.1, 0), 0);
                    case FRONT_L -> turn(p, key(t, 0.35, 0, 0.6, -1.3, 0.8, 0.35, 1.1, 0),
                            key(t, 0.35, 0, 0.6, 0.5, 0.8, -0.6, 1.1, 0), 0);
                    case HEAD -> turn(p, 0, bite, 0);
                    case JAW -> turn(p, key(t, 0, 0, 0.3, 0.7, 0.8, 0.7, 1.1, 0), bite, 0);
                    case TAIL -> turn(p, 0.4, bite * 1.5, 0);
                    default -> {
                    }
                }
            }
            case WALK -> {
                double run = wave(t, 0.9);
                double lift = Math.cos(t * Math.PI * 2 * 0.9);
                rear = 0;
                sink = Math.abs(run) * 0.8;
                switch (role) {
                    case FRONT_R -> turn(p, run * 0.18, 0, 0);
                    case FRONT_L -> turn(p, -run * 0.18, 0, 0);
                    case BACK_L -> {
                        turn(p, run * 0.27, 0, 0);
                        move(p, 0, Math.max(0, -lift) * 1.6, 0);
                    }
                    case BACK_R -> {
                        turn(p, -run * 0.27, 0, 0);
                        move(p, 0, Math.max(0, lift) * 1.6, 0);
                    }
                    case HEAD -> turn(p, 0.16 - run * 0.06, 0, 0);
                    case JAW -> turn(p, 0.24 - run * 0.06, 0, 0);
                    case TAIL -> turn(p, 0.35 + run * 0.12, wave(t, 0.45) * 0.3, 0);
                    default -> {
                    }
                }
            }
            case ATTACK -> {
                double lunge = key(t, 0, 0, 0.28, -6, 0.45, 13, 0.65, 11, 1.0, 0);
                switch (role) {
                    case HEAD -> {
                        turn(p, key(t, 0, 0, 0.28, -0.35, 0.45, 0.25, 0.65, 0.2, 1.0, 0),
                                key(t, 0.45, 0, 0.55, 0.35, 0.65, -0.35, 0.8, 0), 0);
                        move(p, 0, 0, lunge);
                    }
                    case JAW -> {
                        turn(p, key(t, 0, 0, 0.28, 0.95, 0.4, 0.95, 0.48, -0.05, 1.0, 0),
                                key(t, 0.45, 0, 0.55, 0.35, 0.65, -0.35, 0.8, 0), 0);
                        move(p, 0, key(t, 0, 0, 0.28, 2, 0.48, 0), lunge);
                    }
                    case BODY -> move(p, 0, 0, lunge * 0.35);
                    case FRONT_R, FRONT_L -> turn(p, key(t, 0, 0, 0.28, 0.35, 0.45, -0.45, 0.65, -0.4, 1.0, 0), 0, 0);
                    case TAIL -> turn(p, key(t, 0, 0, 0.28, 0.6, 0.65, -0.2, 1.0, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case SMASH -> {
                rear = key(t, 0, 0, 0.75, -0.75, 0.88, -0.8, 1.02, 0.14, 1.2, -0.04, 1.4, 0);
                sink = key(t, 0.95, 0, 1.05, -3, 1.45, -3, 1.8, 0);
                switch (role) {
                    case FRONT_R -> turn(p, key(t, 0, 0, 0.6, -0.9, 0.75, -0.4, 0.88, -1.0, 1.02, 0, 1.8, 0), 0, -0.1);
                    case FRONT_L -> turn(p, key(t, 0, 0, 0.6, -0.4, 0.75, -0.9, 0.88, -0.5, 1.02, 0, 1.8, 0), 0, 0.1);
                    case BACK_R, BACK_L -> turn(p, key(t, 0, 0, 0.8, 0.15, 1.05, -0.2, 1.8, 0), 0, 0);
                    case HEAD -> turn(p, key(t, 0, 0, 0.8, 0.35, 1.05, -0.25, 1.8, 0), 0, 0);
                    case JAW -> turn(p, key(t, 0, 0, 0.7, 0.9, 1.0, 0.1, 1.8, 0), 0, 0);
                    case TAIL -> turn(p, key(t, 0, 0, 0.8, -0.3, 1.1, 0.7, 1.8, 0), 0, 0);
                    default -> {
                    }
                }
            }
            case CAST -> {
                double on = key(t, 0, 0, 0.5, 1, 1.25, 1, 1.6, 0);
                rear = -0.2 * on;
                shake = 0;
                switch (role) {
                    case HEAD -> turn(p, -0.8 * on, 0, wave(t, 5) * 0.12 * on);
                    case JAW -> {
                        turn(p, -0.8 * on + 0.85 * on, 0, wave(t, 5) * 0.12 * on);
                        move(p, 0, 2 * on, -2 * on);
                    }
                    case TAIL -> turn(p, 0.9 * on, wave(t, 4) * 0.4 * on, 0);
                    case BACK_R, BACK_L -> turn(p, 0, 0, side * 0.12 * on);
                    default -> {
                    }
                }
            }
            case ROAR -> {
                double on = key(t, 0, 0, 0.55, 1, 1.3, 1, 1.6, 0);
                sink = back ? 0 : key(t, 0, 0, 0.35, -5, 0.6, -1.5, 1.3, -1.5, 1.6, 0);
                shake = 0;
                switch (role) {
                    case HEAD -> turn(p, key(t, 0, 0, 0.35, 0.5, 0.6, -0.4, 1.3, -0.4, 1.6, 0), wave(t, 7) * 0.15 * on, 0);
                    case JAW -> turn(p, key(t, 0, 0, 0.35, 0.05, 0.6, 0.75, 1.3, 0.75, 1.6, 0), wave(t, 7) * 0.15 * on, 0);
                    case FRONT_R, FRONT_L -> turn(p, -0.15 * on, 0, side * 0.25 * on);
                    case TAIL -> turn(p, 0.8 * on, wave(t, 3) * 0.6 * on, 0);
                    default -> {
                    }
                }
            }
            case DEATH -> {
                double roll = key(t, 0.5, 0, 1.4, 1);
                sink = back || front ? 0 : key(t, 0, 0, 0.5, -3);
                switch (role) {
                    case HEAD -> turn(p, key(t, 0, 0, 0.35, -0.6, 0.8, 0.15), 0, 0);
                    case JAW -> turn(p, key(t, 0, 0, 0.35, 0.8, 0.8, 0.3, 1.6, 0.6), 0, 0);
                    case FRONT_R, FRONT_L -> turn(p, -0.5 * roll, 0, side * 0.2 * roll);
                    case BACK_R, BACK_L -> turn(p, 0.5 * roll, 0, side * 0.2 * roll);
                    case TAIL -> turn(p, key(t, 1.2, 0, 1.8, -0.4), 0, 0);
                    default -> {
                    }
                }
                move(p, 0, sink, 0);
                swing(p, part, 0, 11, 0, 0, 0, 1.45 * roll);
                move(p, 0, key(t, 1.4, 0, 1.52, 1.5, 1.65, 0), 0);
                return;
            }
        }
        move(p, shake, sink, 0);
        if (!back) {
            swing(p, part, 0, 14, -13, rear, 0, 0);
        }
    }
}
