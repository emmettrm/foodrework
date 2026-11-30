package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.food.CustomFoods;
import org.bukkit.Keyed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;

/**
 * Stops custom items from working as their vanilla item in crafting.
 * Corn seeds are pumpkin seeds underneath, so without this, corn seeds could be crafted
 * into pumpkin pie. Our own recipes may only use a custom item where they ask for it
 * by name (an ExactChoice), so four corn can't be used as "three wheat plus a corn".
 */
public final class CustomItemCraftListener implements Listener {

    private final Plugin plugin;
    private final CustomFoods customFoods;

    public CustomItemCraftListener(Plugin plugin, CustomFoods customFoods) {
        this.plugin = plugin;
        this.customFoods = customFoods;
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        Recipe recipe = event.getRecipe();
        if (recipe == null) {
            return;
        }

        int customItems = 0;
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (customFoods.customFoodId(ingredient) != null) {
                customItems++;
            }
        }

        if (customItems > allowedCustomItems(recipe)) {
            event.getInventory().setResult(null); // nothing appears in the result slot
        }
    }

    /** How many custom items this recipe may contain: one for each "exact item" ingredient of ours. */
    private int allowedCustomItems(Recipe recipe) {
        if (!(recipe instanceof Keyed keyed) || !keyed.getKey().getNamespace().equals(plugin.namespace())) {
            return 0; // vanilla and other plugins' recipes never take our items
        }

        int allowed = 0;
        if (recipe instanceof ShapelessRecipe shapeless) {
            for (RecipeChoice choice : shapeless.getChoiceList()) {
                if (choice instanceof RecipeChoice.ExactChoice) {
                    allowed++;
                }
            }
        } else if (recipe instanceof ShapedRecipe shaped) {
            for (String row : shaped.getShape()) {
                for (char key : row.toCharArray()) {
                    if (shaped.getChoiceMap().get(key) instanceof RecipeChoice.ExactChoice) {
                        allowed++;
                    }
                }
            }
        }
        return allowed;
    }
}
