package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.food.FoodTooltips;
import java.util.Set;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Adds the "When eaten:" tooltip lines (see food/FoodTooltips) to foods as players get them:
 * when they craft one, pick one up, open a chest with some in it, or join the game.
 * A timer also checks every player's inventory twice a second, which catches anything else,
 * such as foods bought from villagers or given with commands.
 */
public final class FoodTooltipListener implements Listener {

    /** Storage blocks whose contents get the tooltip too, so it shows while looking in a chest. */
    private static final Set<InventoryType> STORAGE = Set.of(
            InventoryType.CHEST, InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.ENDER_CHEST,
            InventoryType.HOPPER, InventoryType.DISPENSER, InventoryType.DROPPER);

    private final Plugin plugin;
    private final FoodTooltips tooltips;

    public FoodTooltipListener(Plugin plugin, FoodTooltips tooltips) {
        this.plugin = plugin;
        this.tooltips = tooltips;
    }

    /** Starts the twice-a-second inventory check. Call once, in onEnable. */
    public void startTimer() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                update(player.getInventory());
            }
        }, 10L, 10L);
    }

    /** The item in the crafting result slot shows the tooltip before it is even taken. */
    // MONITOR runs last, after CustomItemCraftListener may have emptied the result slot.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (tooltips.apply(result)) {
            event.getInventory().setResult(result);
        }
    }

    /** Foods picked up off the ground get the tooltip on the way in, so they stack with the others. */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Item item = event.getItem();
        ItemStack stack = item.getItemStack();
        if (tooltips.apply(stack)) {
            item.setItemStack(stack);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (STORAGE.contains(event.getInventory().getType())) {
            update(event.getInventory());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        update(event.getPlayer().getInventory());
    }

    /** Adds the tooltip to every food in this inventory that needs it. */
    private void update(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (tooltips.apply(item)) {
                inventory.setItem(slot, item);
            }
        }
    }
}
