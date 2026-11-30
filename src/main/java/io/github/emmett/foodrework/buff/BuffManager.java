package io.github.emmett.foodrework.buff;

import java.util.EnumMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Gives, checks and removes bonuses.
 * Each bonus is saved on the player as "active until this time" (in milliseconds),
 * so one player's bonus never affects anyone else.
 */
public final class BuffManager {

    private final Map<Buff, NamespacedKey> keys = new EnumMap<>(Buff.class);
    private final Map<Buff, Integer> durationSeconds = new EnumMap<>(Buff.class);
    private final Map<Buff, Double> multipliers = new EnumMap<>(Buff.class);

    public BuffManager(JavaPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        for (Buff buff : Buff.values()) {
            String path = "buffs." + buff.id();
            keys.put(buff, new NamespacedKey(plugin, buff.id() + "_until"));
            durationSeconds.put(buff, config.getInt(path + ".duration-seconds", 180));
            multipliers.put(buff, config.getDouble(path + ".multiplier", 2.0));
        }
    }

    /** Starts the bonus, or restarts it at full length if the player already has it. */
    public void give(Player player, Buff buff) {
        long until = System.currentTimeMillis() + durationSeconds(buff) * 1000L;
        player.getPersistentDataContainer().set(keys.get(buff), PersistentDataType.LONG, until);
    }

    /** True if the player has this bonus right now. */
    public boolean has(Player player, Buff buff) {
        return remainingMillis(player, buff) > 0;
    }

    /** True if the player has saved data for this bonus, even if it has run out. */
    public boolean hasEntry(Player player, Buff buff) {
        return player.getPersistentDataContainer().has(keys.get(buff), PersistentDataType.LONG);
    }

    /** How much time is left, or 0 if the bonus is not active. */
    public long remainingMillis(Player player, Buff buff) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        Long until = data.get(keys.get(buff), PersistentDataType.LONG);
        if (until == null) {
            return 0;
        }
        return Math.max(0, until - System.currentTimeMillis());
    }

    /** Removes the bonus from the player. */
    public void clear(Player player, Buff buff) {
        player.getPersistentDataContainer().remove(keys.get(buff));
    }

    /** Turns a time left into minutes:seconds, such as 2:05. Rounds up, so it never shows 0:00 early. */
    public static String formatTime(long millis) {
        long totalSeconds = (millis + 999) / 1000;
        return (totalSeconds / 60) + ":" + String.format("%02d", totalSeconds % 60);
    }

    public int durationSeconds(Buff buff) {
        return durationSeconds.get(buff);
    }

    public double multiplier(Buff buff) {
        return multipliers.get(buff);
    }
}
