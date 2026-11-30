package io.github.emmett.foodrework.listener;

import com.jeff_media.customblockdata.CustomBlockData;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Marks every log a player places, so we know it is not natural. */
public final class PlacedLogListener implements Listener {

    private final Plugin plugin;
    private final NamespacedKey placedKey;

    public PlacedLogListener(Plugin plugin) {
        this.plugin = plugin;
        this.placedKey = new NamespacedKey(plugin, "player_placed");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (!Tag.LOGS.isTagged(block.getType())) {
            return;
        }
        new CustomBlockData(block, plugin).set(placedKey, PersistentDataType.BOOLEAN, true);
    }
}
