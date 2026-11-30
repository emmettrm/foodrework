package io.github.emmett.foodrework.food;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Creates and recognises the plugin's own items.
 * A custom item is a vanilla item with a new name, a new look from the resource pack,
 * sometimes new food values, and a hidden "custom_food" tag that says which item it is.
 *
 * Each one is built on a vanilla item that has no other job that could get in the way:
 * for example corn seeds are pumpkin seeds underneath, and the plugin stops them from
 * planting pumpkins. CustomItemCraftListener stops them being used in vanilla recipes.
 */
public final class CustomFoods {

    // The tag values that say which custom item an item is.
    // Each is also the item model name, such as foodrework:corn (resourcepack/assets/foodrework/items/corn.json).
    public static final String APPLE_PIE = "apple_pie";
    public static final String CORN = "corn";
    public static final String CORN_SEEDS = "corn_seeds";
    public static final String CORN_BREAD = "corn_bread";
    public static final String POPCORN = "popcorn";

    private final Plugin plugin;
    private final NamespacedKey customFoodKey;

    public CustomFoods(Plugin plugin) {
        this.plugin = plugin;
        this.customFoodKey = new NamespacedKey(plugin, "custom_food");
    }

    /** Makes one new apple pie. */
    public ItemStack createApplePie() {
        // Start from a normal pumpkin pie. Only this one stack is changed.
        // How filling it is: 8 hunger points (4 drumsticks) and 4.8 saturation,
        // the same as a pumpkin pie. Change these numbers to make it more or less filling.
        ItemStack pie = customItem(Material.PUMPKIN_PIE, APPLE_PIE, "Apple Pie", NamedTextColor.GOLD);
        pie.setData(DataComponentTypes.FOOD, FoodProperties.food()
                .nutrition(8)
                .saturation(4.8f));
        return pie;
    }

    /**
     * One ear of corn. It can be eaten raw, like a carrot, but it is worth more as an ingredient.
     * Built on a baked potato: edible, but no vanilla recipe or animal uses it.
     */
    public ItemStack createCorn() {
        ItemStack corn = customItem(Material.BAKED_POTATO, CORN, "Corn", NamedTextColor.YELLOW);
        corn.setData(DataComponentTypes.FOOD, FoodProperties.food()
                .nutrition(3)
                .saturation(3.6f));
        return corn;
    }

    /**
     * Seeds that plant a corn crop on farmland (see crop/CornCrops).
     * Built on pumpkin seeds; the plugin stops them from planting a pumpkin stem.
     */
    public ItemStack createCornSeeds() {
        return customItem(Material.PUMPKIN_SEEDS, CORN_SEEDS, "Corn Seeds", NamedTextColor.YELLOW);
    }

    /** Corn bread: 3 wheat + 1 corn. A little more filling than normal bread. */
    public ItemStack createCornBread() {
        ItemStack bread = customItem(Material.BREAD, CORN_BREAD, "Corn Bread", NamedTextColor.GOLD);
        bread.setData(DataComponentTypes.FOOD, FoodProperties.food()
                .nutrition(6)
                .saturation(7.2f));
        return bread;
    }

    /** Popcorn: cooked corn. Quick to eat, but not very filling. */
    public ItemStack createPopcorn() {
        ItemStack popcorn = customItem(Material.BREAD, POPCORN, "Popcorn", NamedTextColor.WHITE);
        popcorn.setData(DataComponentTypes.FOOD, FoodProperties.food()
                .nutrition(4)
                .saturation(2.4f));
        // Eaten in 0.8 seconds instead of the normal 1.6, like dried kelp.
        popcorn.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable()
                .consumeSeconds(0.8f)
                .build());
        return popcorn;
    }

    /**
     * Starts a custom item from a vanilla one: gives it a name, a look from the resource pack
     * and the hidden tag. Players without the resource pack see the vanilla item instead.
     */
    private ItemStack customItem(Material base, String id, String name, NamedTextColor color) {
        ItemStack item = ItemStack.of(base);

        // The name players see. ITEM_NAME is the item's default name,
        // so it is not shown in italics like a name typed in an anvil.
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(name, color));

        // Which model the resource pack draws: foodrework:corn means
        // resourcepack/assets/foodrework/items/corn.json.
        item.setData(DataComponentTypes.ITEM_MODEL, new NamespacedKey(plugin, id));

        // The hidden tag that tells the plugin which custom item this is.
        item.editPersistentDataContainer(data ->
                data.set(customFoodKey, PersistentDataType.STRING, id));
        return item;
    }

    /** Returns which custom item this is (such as "apple_pie"), or null for any other item. */
    public String customFoodId(ItemStack item) {
        if (item == null || item.isEmpty()) {
            return null;
        }
        return item.getPersistentDataContainer().get(customFoodKey, PersistentDataType.STRING);
    }

    /** True if this item is one of our apple pies. */
    public boolean isApplePie(ItemStack item) {
        return APPLE_PIE.equals(customFoodId(item));
    }

    /** True if this item is our corn seeds. */
    public boolean isCornSeeds(ItemStack item) {
        return CORN_SEEDS.equals(customFoodId(item));
    }

    /** Adds all our crafting and cooking recipes to the server. Call once, in onEnable. */
    public void registerRecipes() {
        // Apple pie, shapeless: the ingredients can go anywhere in the crafting grid,
        // like the vanilla pumpkin pie (pumpkin + sugar + egg).
        ShapelessRecipe applePie = new ShapelessRecipe(new NamespacedKey(plugin, APPLE_PIE), createApplePie());
        applePie.addIngredient(Material.APPLE);
        applePie.addIngredient(Material.SUGAR);
        applePie.addIngredient(Material.EGG);
        plugin.getServer().addRecipe(applePie);

        // Corn bread, shapeless: 3 wheat and 1 corn anywhere in the grid.
        // ExactChoice means "this exact item", so only our corn counts, not a plain baked potato.
        ShapelessRecipe cornBread = new ShapelessRecipe(new NamespacedKey(plugin, CORN_BREAD), createCornBread());
        cornBread.addIngredient(3, Material.WHEAT);
        cornBread.addIngredient(RecipeChoice.exactChoice(createCorn()));
        plugin.getServer().addRecipe(cornBread);

        // Popcorn: cook corn in a furnace, smoker or campfire, the same times as vanilla food.
        RecipeChoice corn = RecipeChoice.exactChoice(createCorn());
        plugin.getServer().addRecipe(new FurnaceRecipe(
                new NamespacedKey(plugin, POPCORN), createPopcorn(), corn, 0.35f, 200));
        plugin.getServer().addRecipe(new SmokingRecipe(
                new NamespacedKey(plugin, POPCORN + "_from_smoking"), createPopcorn(), corn, 0.35f, 100));
        plugin.getServer().addRecipe(new CampfireRecipe(
                new NamespacedKey(plugin, POPCORN + "_from_campfire"), createPopcorn(), corn, 0.35f, 600));
    }
}
