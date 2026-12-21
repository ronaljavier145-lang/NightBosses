package net.nightfox.nightbosses;

import org.bukkit.plugin.java.JavaPlugin;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class Schedule {

    record Rule(int every, List<String> times, List<String> days) {
        boolean empty() {
            return every <= 0 && times.isEmpty();
        }
    }

    static final String GENERAL = "";

    private static final List<String> SPANISH = List.of(
            "lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("H:mm");

    private final JavaPlugin plugin;
    private final Map<String, Integer> seconds = new HashMap<>();
    private final Map<String, String> lastMinute = new HashMap<>();

    Schedule(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    Rule general() {
        return new Rule(plugin.getConfig().getInt("schedule.every-minutes"),
                plugin.getConfig().getStringList("schedule.times"),
                plugin.getConfig().getStringList("schedule.days"));
    }

    static LocalTime time(String text) {
        try {
            return LocalTime.parse(text.trim(), CLOCK);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static boolean day(String text) {
        String name = plain(text);
        for (DayOfWeek day : DayOfWeek.values()) {
            if (name.equalsIgnoreCase(day.name()) || name.equals(SPANISH.get(day.getValue() - 1))) {
                return true;
            }
        }
        return false;
    }

    private static String plain(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replace('é', 'e').replace('á', 'a');
    }

    private LocalDateTime now() {
        String zone = plugin.getConfig().getString("schedule.timezone");
        if (zone != null && !zone.isBlank()) {
            try {
                return LocalDateTime.now(ZoneId.of(zone));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("schedule.timezone no válida: " + zone);
            }
        }
        return LocalDateTime.now();
    }

    private static boolean dayAllowed(Rule rule, DayOfWeek day) {
        if (rule.days().isEmpty()) {
            return true;
        }
        return rule.days().stream().map(Schedule::plain).anyMatch(name ->
                name.equalsIgnoreCase(day.name()) || name.equals(SPANISH.get(day.getValue() - 1)));
    }

    private static List<LocalTime> times(Rule rule) {
        return rule.times().stream().map(Schedule::time).filter(Objects::nonNull).toList();
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("schedule.enabled", true);
    }

    boolean due(String key, Rule rule) {
        if (!enabled()) {
            return false;
        }
        LocalDateTime now = now();
        String minute = now.truncatedTo(ChronoUnit.MINUTES).toString();
        boolean fixed = !minute.equals(lastMinute.get(key)) && dayAllowed(rule, now.getDayOfWeek())
                && times(rule).stream().anyMatch(t -> t.getHour() == now.getHour() && t.getMinute() == now.getMinute());
        int every = rule.every() * 60;
        boolean interval = every > 0 && seconds.merge(key, 1, Integer::sum) >= every
                && dayAllowed(rule, now.getDayOfWeek());
        if (fixed) {
            lastMinute.put(key, minute);
        }
        return fixed || interval;
    }

    void reset(String key) {
        seconds.remove(key);
    }

    long waiting(String key, Rule rule) {
        long best = Long.MAX_VALUE;
        if (!enabled()) {
            return best;
        }
        LocalDateTime now = now();
        int every = rule.every() * 60;
        if (every > 0 && dayAllowed(rule, now.getDayOfWeek())) {
            best = Math.max(0, every - seconds.getOrDefault(key, 0));
        }
        for (int day = 0; day <= 7; day++) {
            for (LocalTime time : times(rule)) {
                LocalDateTime when = now.toLocalDate().plusDays(day).atTime(time);
                if (when.isAfter(now) && dayAllowed(rule, when.getDayOfWeek())) {
                    best = Math.min(best, ChronoUnit.SECONDS.between(now, when));
                }
            }
        }
        return best;
    }

    static String pretty(long wait) {
        long minutes = (wait + 59) / 60;
        return minutes >= 60 ? (minutes / 60) + " h " + (minutes % 60) + " min" : minutes + " min";
    }
}
