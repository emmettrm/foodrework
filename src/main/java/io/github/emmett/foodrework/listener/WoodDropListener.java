package io.github.emmett.foodrework.listener;

import com.jeff_media.customblockdata.CustomBlockData;
import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import io.github.emmett.foodrework.drops.DropMultiplier;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.plugin.Plugin;

/** Pumpkin pie: more wood from natural logs. */
public final class WoodDropListener implements Listener {

    private final Plugin plugin;
    private final BuffManager buffs;

    // Logs that should get extra drops, waiting for their drop event.
    private final Set<Location> boostedBreaks = new HashSet<>();

    public WoodDropListener(Plugin plugin, BuffManager buffs) {
        this.plugin = plugin;
        this.buffs = buffs;
    }

    // Step 1: decide while the log still exists. CustomBlockData deletes the
    // "placed" mark at MONITOR priority, so we must check before that (HIGH).
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!Tag.LOGS.isTagged(block.getType())) {
            return;
        }
        if (!buffs.has(event.getPlayer(), Buff.LUMBER)) {
            return;
        }
        if (CustomBlockData.hasCustomBlockData(block, plugin)) {
            return; // a player placed this log
        }

        Location location = block.getLocation();
        boostedBreaks.add(location);
        // Forget it next tick in case the drop event never comes.
        plugin.getServer().getScheduler().runTask(plugin, () -> boostedBreaks.remove(location));
    }

    // Step 2: the drops are ready, so multiply them.
    @EventHandler(ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        if (!boostedBreaks.remove(event.getBlock().getLocation())) {
            return;
        }
        DropMultiplier.multiply(event.getItems(), buffs.multiplier(Buff.LUMBER), Set.of());
    }
}
