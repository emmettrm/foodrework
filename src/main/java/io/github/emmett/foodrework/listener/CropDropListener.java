package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import io.github.emmett.foodrework.drops.DropMultiplier;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;

/** Rabbit stew: more drops from fully grown crops. */
public final class CropDropListener implements Listener {

    private static final Set<Material> CROPS = Set.of(
            Material.WHEAT,
            Material.CARROTS,
            Material.POTATOES,
            Material.BEETROOTS,
            Material.NETHER_WART
    );

    // Seeds are not multiplied, so players can't farm endless seeds.
    private static final Set<Material> NOT_BOOSTED = Set.of(
            Material.WHEAT_SEEDS,
            Material.BEETROOT_SEEDS
    );

    private final BuffManager buffs;

    public CropDropListener(BuffManager buffs) {
        this.buffs = buffs;
    }

    @EventHandler(ignoreCancelled = true)
    public void onCropDrop(BlockDropItemEvent event) {
        // The block is already air here, so look at its state from before it broke.
        BlockState brokenBlock = event.getBlockState();
        if (!CROPS.contains(brokenBlock.getType())) {
            return;
        }

        // Only fully grown crops count.
        if (!(brokenBlock.getBlockData() instanceof Ageable crop) || crop.getAge() < crop.getMaximumAge()) {
            return;
        }

        // Only the player who broke the crop matters.
        if (!buffs.has(event.getPlayer(), Buff.HARVEST)) {
            return;
        }

        DropMultiplier.multiply(event.getItems(), buffs.multiplier(Buff.HARVEST), NOT_BOOSTED);
    }
}
