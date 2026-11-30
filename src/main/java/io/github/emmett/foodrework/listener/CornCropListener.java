package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.crop.CornCrops;
import io.github.emmett.foodrework.food.CustomFoods;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Makes corn plants behave like vanilla crops: planting seeds, harvesting, bone meal,
 * breaking when the farmland goes away or water flows in, and corn seeds from grass.
 * The crop itself lives in crop/CornCrops.
 */
public final class CornCropListener implements Listener {

    private static final List<Material> GRASS = List.of(
            Material.SHORT_GRASS, Material.TALL_GRASS, Material.FERN, Material.LARGE_FERN);

    private final Plugin plugin;
    private final CornCrops corn;
    private final CustomFoods customFoods;
    private final double seedChanceFromGrass;

    public CornCropListener(Plugin plugin, CornCrops corn, CustomFoods customFoods) {
        this.plugin = plugin;
        this.corn = corn;
        this.customFoods = customFoods;
        this.seedChanceFromGrass = plugin.getConfig().getDouble("corn.seed-chance-from-grass", 0.05);
    }

    // --- Planting ---

    @EventHandler
    public void onUseSeeds(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !customFoods.isCornSeeds(item)) {
            return;
        }
        // Corn seeds are pumpkin seeds underneath: never let them plant a pumpkin stem.
        // (Clicking a chest or composter with them still works as normal.)
        event.setUseItemInHand(Event.Result.DENY);

        Block clicked = event.getClickedBlock();
        Block space = clicked.getType() == Material.FARMLAND
                ? clicked.getRelative(BlockFace.UP)
                : clicked.getRelative(event.getBlockFace());
        if (!corn.canPlantAt(space)) {
            return;
        }

        event.setCancelled(true);
        corn.plant(space);
        Player player = event.getPlayer();
        if (player.getGameMode() != GameMode.CREATIVE) {
            item.subtract();
        }
        player.swingHand(event.getHand());
    }

    // --- Harvesting and bone meal ---

    // ignoreCancelled is false on purpose: Paper sends this event already cancelled for
    // entities that can't normally be attacked, like our invisible hitbox.
    @EventHandler
    public void onHit(PrePlayerAttackEntityEvent event) {
        if (!corn.isCorn(event.getAttacked())) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        // Like vanilla crops, breaking one in creative mode drops nothing.
        corn.breakCrop((Interaction) event.getAttacked(), player.getGameMode() != GameMode.CREATIVE, player);
    }

    @EventHandler
    public void onRightClick(PlayerInteractEntityEvent event) {
        if (!corn.isCorn(event.getRightClicked())) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getHand());
        if (item.getType() == Material.BONE_MEAL && corn.boneMeal((Interaction) event.getRightClicked())) {
            if (player.getGameMode() != GameMode.CREATIVE) {
                item.subtract();
            }
            player.swingHand(event.getHand());
        }
    }

    // --- Keeping the space free and the farmland under it ---

    /** No placing blocks inside a corn plant. */
    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (corn.findAt(event.getBlockPlaced()) != null) {
            event.setCancelled(true);
        }
    }

    /** Breaking the farmland breaks the corn on it, like vanilla crops. */
    @EventHandler(ignoreCancelled = true)
    public void onBreakFarmland(BlockBreakEvent event) {
        Block broken = event.getBlock();
        if (broken.getType() != Material.FARMLAND) {
            return;
        }
        Interaction crop = corn.findAt(broken.getRelative(BlockFace.UP));
        if (crop != null) {
            corn.breakCrop(crop, event.getPlayer().getGameMode() != GameMode.CREATIVE, event.getPlayer());
        }
    }

    /**
     * Farmland with nothing on it slowly dries back into dirt. The game doesn't know our corn
     * is there (the block is air), so stop that from happening under corn.
     */
    @EventHandler(ignoreCancelled = true)
    public void onFarmlandDries(BlockFadeEvent event) {
        Block block = event.getBlock();
        if (block.getType() == Material.FARMLAND && corn.findAt(block.getRelative(BlockFace.UP)) != null) {
            event.setCancelled(true);
        }
    }

    /** A player or mob jumping on the farmland turns it to dirt: the corn on top breaks. */
    @EventHandler(ignoreCancelled = true)
    public void onTrample(EntityChangeBlockEvent event) {
        if (event.getBlock().getType() == Material.FARMLAND) {
            checkSoon(event.getBlock());
        }
    }

    /** Water or lava flowing into corn washes it away, dropping its items. */
    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        Interaction crop = corn.findAt(event.getToBlock());
        if (crop != null) {
            corn.breakCrop(crop, true, null);
        }
    }

    /** Pistons pushing blocks into corn break it. */
    @EventHandler(ignoreCancelled = true)
    public void onPistonPush(BlockPistonExtendEvent event) {
        breakCropsInPath(event.getBlock(), event.getBlocks(), event.getDirection());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonPull(BlockPistonRetractEvent event) {
        breakCropsInPath(event.getBlock(), event.getBlocks(), event.getDirection());
    }

    private void breakCropsInPath(Block piston, List<Block> moved, BlockFace direction) {
        breakIfCorn(piston.getRelative(direction));
        for (Block block : moved) {
            breakIfCorn(block.getRelative(direction));
            // Moving farmland away also leaves its corn with nothing to stand on.
            if (block.getType() == Material.FARMLAND) {
                checkSoon(block);
            }
        }
    }

    private void breakIfCorn(Block block) {
        Interaction crop = corn.findAt(block);
        if (crop != null) {
            corn.breakCrop(crop, true, null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().forEach(this::checkSoon);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().forEach(this::checkSoon);
    }

    /**
     * Once the block change has happened (next tick), break the corn above this block
     * if it no longer has farmland to stand on.
     */
    private void checkSoon(Block farmland) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Interaction crop = corn.findAt(farmland.getRelative(BlockFace.UP));
            if (crop != null) {
                corn.breakIfUnsupported(crop);
            }
        });
    }

    // --- Getting the first seeds ---

    /** Breaking grass by hand sometimes drops corn seeds, like wheat seeds. */
    @EventHandler(ignoreCancelled = true)
    public void onBreakGrass(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!GRASS.contains(event.getBlock().getType())
                || player.getGameMode() == GameMode.CREATIVE
                || player.getInventory().getItemInMainHand().getType() == Material.SHEARS) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() < seedChanceFromGrass) {
            Block block = event.getBlock();
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), customFoods.createCornSeeds());
        }
    }
}
