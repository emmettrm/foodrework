package io.github.emmett.foodrework.crop;

import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import io.github.emmett.foodrework.drops.DropMultiplier;
import io.github.emmett.foodrework.food.CustomFoods;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The corn crop. Minecraft has no corn block, so each corn plant is made of two invisible-to-
 * the-game pieces that the plugin manages:
 *
 * - an item display: a floating 3D model that draws the plant. The model for each growth
 *   stage is in resourcepack/assets/foodrework/models/block/corn_stage_N.json.
 * - an interaction entity: an invisible box that players can hit (to harvest) and
 *   right-click (to use bone meal). It also stores the growth stage.
 *
 * The block where the plant stands stays air. Both entities are saved with the world, so
 * crops survive restarts. Growth is checked every few seconds (see growthTick).
 */
public final class CornCrops {

    /** Growth stages go from 0 (just planted) to MAX_STAGE (ready to harvest). */
    public static final int MAX_STAGE = 7;
    /** How many blocks tall the plant is at each stage. It needs the blocks above it free to grow taller. */
    private static final int[] BLOCKS_TALL = {1, 1, 1, 2, 2, 3, 3, 3};
    /** The tallest the plant gets, in blocks. */
    private static final int MAX_BLOCKS_TALL = 3;
    /** How tall the hitbox is at each stage, in blocks. */
    private static final float[] HITBOX_HEIGHT = {0.35f, 0.65f, 0.95f, 1.6f, 1.95f, 2.25f, 2.6f, 2.95f};
    private static final float HITBOX_WIDTH = 0.8f;
    /** Like vanilla crops, corn needs a light level of at least 9 to grow. */
    private static final int MIN_LIGHT = 9;
    /**
     * Farmland is 1/16 of a block shorter than a full block. Vanilla crops sink their model
     * by that much so they sit on the soil instead of floating; the corn model does the same.
     */
    private static final double FARMLAND_DROP = 1.0 / 16;

    private final Plugin plugin;
    private final CustomFoods customFoods;
    private final BuffManager buffs;

    // Saved on the hitbox: the growth stage, and which display entity draws this plant.
    private final NamespacedKey stageKey;
    private final NamespacedKey displayKey;
    // Saved on the display: which hitbox it belongs to, so leftover displays can be cleaned up.
    private final NamespacedKey ownerKey;

    private final double growChanceHydrated;
    private final double growChanceDry;

    public CornCrops(Plugin plugin, CustomFoods customFoods, BuffManager buffs) {
        this.plugin = plugin;
        this.customFoods = customFoods;
        this.buffs = buffs;
        this.stageKey = new NamespacedKey(plugin, "corn_stage");
        this.displayKey = new NamespacedKey(plugin, "corn_display");
        this.ownerKey = new NamespacedKey(plugin, "corn_owner");

        FileConfiguration config = plugin.getConfig();
        this.growChanceHydrated = config.getDouble("corn.grow-chance-hydrated", 0.35);
        this.growChanceDry = config.getDouble("corn.grow-chance-dry", 0.15);
    }

    /** True if a corn plant could be planted in this (empty) block. */
    public boolean canPlantAt(Block space) {
        return space.getType().isAir()
                && space.getRelative(BlockFace.DOWN).getType() == Material.FARMLAND
                && findAt(space) == null;
    }

    /** Plants a new corn plant (stage 0) in this block. Check canPlantAt first. */
    public void plant(Block space) {
        World world = space.getWorld();
        ItemDisplay display = world.spawn(modelCenter(space, 0), ItemDisplay.class, d -> {
            d.setItemStack(stageModel(0));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        });

        // The hitbox stands on the bottom-middle of the block.
        Location hitboxFeet = space.getLocation().add(0.5, 0, 0.5);
        Interaction hitbox = world.spawn(hitboxFeet, Interaction.class, i -> {
            i.setInteractionWidth(HITBOX_WIDTH);
            i.setInteractionHeight(HITBOX_HEIGHT[0]);
            // Responsive: the player's arm swings when they click it, like hitting a real crop.
            i.setResponsive(true);
            i.getPersistentDataContainer().set(stageKey, PersistentDataType.INTEGER, 0);
            i.getPersistentDataContainer().set(displayKey, PersistentDataType.STRING, display.getUniqueId().toString());
        });
        display.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, hitbox.getUniqueId().toString());

        world.playSound(hitboxFeet, Sound.ITEM_CROP_PLANT, 1f, 1f);
    }

    /**
     * Where the model goes. It is drawn around the entity's position, so this is the middle
     * of the block, lowered a little to sit on the farmland like vanilla crops.
     *
     * Minecraft models can only reach one block past their centre block, so a 3-block model
     * (models/block/corn_triple_cross.json) is centred on the middle block instead.
     */
    private static Location modelCenter(Block base, int stage) {
        double raise = BLOCKS_TALL[stage] == 3 ? 1 : 0;
        return base.getLocation().add(0.5, 0.5 - FARMLAND_DROP + raise, 0.5);
    }

    /** How many blocks tall this plant is now. */
    public int blocksTall(Interaction crop) {
        return BLOCKS_TALL[Math.min(stage(crop), MAX_STAGE)];
    }

    /** True if this entity is the hitbox of a corn plant. */
    public boolean isCorn(Entity entity) {
        return entity instanceof Interaction
                && entity.getPersistentDataContainer().has(stageKey, PersistentDataType.INTEGER);
    }

    public int stage(Interaction crop) {
        return crop.getPersistentDataContainer().getOrDefault(stageKey, PersistentDataType.INTEGER, 0);
    }

    /** The block a corn plant stands in (its lower half). */
    public Block baseBlock(Interaction crop) {
        return crop.getLocation().getBlock();
    }

    /** Finds the corn plant that fills this block (lower or upper half), or null if there is none. */
    public Interaction findAt(Block block) {
        Location bottomMiddle = block.getLocation().add(0.5, 0, 0.5);
        // Look a little around the block, and a few blocks down for the bottom of a tall plant.
        double searchHeight = MAX_BLOCKS_TALL + 0.5;
        for (Interaction candidate : block.getWorld().getNearbyEntitiesByType(Interaction.class, bottomMiddle, 0.5, searchHeight, 0.5)) {
            if (!isCorn(candidate)) {
                continue;
            }
            Block base = baseBlock(candidate);
            int above = block.getY() - base.getY();
            if (base.getX() == block.getX() && base.getZ() == block.getZ()
                    && above >= 0 && above < blocksTall(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /** Grows the plant by one stage if it can. Returns true if it grew. */
    public boolean grow(Interaction crop) {
        int stage = stage(crop);
        if (stage >= MAX_STAGE) {
            return false;
        }
        int next = stage + 1;
        // A plant needs the blocks above it to be empty before it can grow taller.
        for (int above = 1; above < BLOCKS_TALL[next]; above++) {
            if (!baseBlock(crop).getRelative(BlockFace.UP, above).getType().isAir()) {
                return false;
            }
        }
        setStage(crop, next);
        return true;
    }

    private void setStage(Interaction crop, int stage) {
        crop.getPersistentDataContainer().set(stageKey, PersistentDataType.INTEGER, stage);
        crop.setInteractionHeight(HITBOX_HEIGHT[stage]);
        ItemDisplay display = display(crop);
        if (display != null) {
            display.setItemStack(stageModel(stage));
            display.teleport(modelCenter(baseBlock(crop), stage));
        }
    }

    /**
     * Breaks a corn plant. When dropItems is true it drops what it grew, like a vanilla crop:
     * a ripe plant gives 2-3 corn and 1-2 seeds, an unripe one gives back its seed.
     * The Harvest Bonus multiplies the corn (not the seeds) for the player who broke it.
     */
    public void breakCrop(Interaction crop, boolean dropItems, Player breaker) {
        Location center = baseBlock(crop).getLocation().add(0.5, 0.5, 0.5);
        World world = crop.getWorld();
        int stage = stage(crop);

        ItemDisplay display = display(crop);
        if (display != null) {
            display.remove();
        }
        crop.remove();

        world.playSound(center, Sound.BLOCK_CROP_BREAK, 1f, 1f);
        world.spawnParticle(Particle.ITEM, center, 12, 0.2, 0.3, 0.2, 0.05, customFoods.createCorn());

        if (!dropItems) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (stage >= MAX_STAGE) {
            int corn = 2 + random.nextInt(2); // 2 or 3
            if (breaker != null && buffs.has(breaker, Buff.HARVEST)) {
                corn = DropMultiplier.multiply(corn, buffs.multiplier(Buff.HARVEST));
            }
            dropStack(world, center, customFoods.createCorn(), corn);
            dropStack(world, center, customFoods.createCornSeeds(), 1 + random.nextInt(2)); // 1 or 2
        } else {
            dropStack(world, center, customFoods.createCornSeeds(), 1);
        }
    }

    private static void dropStack(World world, Location at, ItemStack item, int amount) {
        if (amount <= 0) {
            return;
        }
        item.setAmount(amount);
        world.dropItemNaturally(at, item);
    }

    /** Uses bone meal on the plant: grows it one stage, with the green sparkles. Returns true if it worked. */
    public boolean boneMeal(Interaction crop) {
        if (!grow(crop)) {
            return false;
        }
        Location center = baseBlock(crop).getLocation().add(0.5, 0.5, 0.5);
        crop.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, center, 10, 0.3, 0.3, 0.3);
        crop.getWorld().playSound(center, Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
        return true;
    }

    /** Breaks the plant (dropping its items) if the farmland under it is gone. Returns true if it broke. */
    public boolean breakIfUnsupported(Interaction crop) {
        Block base = baseBlock(crop);
        boolean farmlandGone = base.getRelative(BlockFace.DOWN).getType() != Material.FARMLAND;
        // Something solid ended up where the plant is (for example pushed in by a piston).
        boolean spaceTaken = false;
        for (int above = 0; above < blocksTall(crop); above++) {
            if (!base.getRelative(BlockFace.UP, above).isPassable()) {
                spaceTaken = true;
            }
        }
        if (farmlandGone || spaceTaken) {
            breakCrop(crop, true, null);
            return true;
        }
        return false;
    }

    /**
     * Runs every few seconds (see config corn.growth-check-seconds). For every corn plant in
     * loaded chunks: break it if its farmland is gone, otherwise maybe grow one stage.
     * Wet farmland makes growth about twice as likely, like vanilla crops.
     */
    public void growthTick() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (World world : plugin.getServer().getWorlds()) {
            for (Interaction crop : world.getEntitiesByClass(Interaction.class)) {
                if (!isCorn(crop) || breakIfUnsupported(crop)) {
                    continue;
                }
                Block base = baseBlock(crop);
                // Put models from older versions of the plugin in the right place.
                ItemDisplay display = display(crop);
                Location wanted = modelCenter(base, stage(crop));
                if (display != null && display.getLocation().distanceSquared(wanted) > 0.0001) {
                    display.teleport(wanted);
                }
                if (base.getLightLevel() < MIN_LIGHT) {
                    continue;
                }
                boolean hydrated = base.getRelative(BlockFace.DOWN).getBlockData() instanceof Farmland farmland
                        && farmland.getMoisture() == farmland.getMaximumMoisture();
                if (random.nextDouble() < (hydrated ? growChanceHydrated : growChanceDry)) {
                    grow(crop);
                }
            }

            // Clean up any model whose hitbox was removed some other way (for example /kill).
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class)) {
                String owner = display.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
                if (owner != null && world.getEntity(UUID.fromString(owner)) == null) {
                    display.remove();
                }
            }
        }
    }

    /** The model entity of this plant, or null if it is missing. */
    private ItemDisplay display(Interaction crop) {
        String id = crop.getPersistentDataContainer().get(displayKey, PersistentDataType.STRING);
        if (id == null) {
            return null;
        }
        return crop.getWorld().getEntity(UUID.fromString(id)) instanceof ItemDisplay display ? display : null;
    }

    /** A display-only item showing the model for this growth stage, such as foodrework:corn_stage_2. */
    private ItemStack stageModel(int stage) {
        ItemStack model = ItemStack.of(Material.PAPER);
        model.setData(DataComponentTypes.ITEM_MODEL, new NamespacedKey(plugin, "corn_stage_" + stage));
        return model;
    }
}
