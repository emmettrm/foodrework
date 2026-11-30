package io.github.emmett.foodrework.listener;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.Plugin;

/**
 * Unlocks every Foodrework recipe in each player's recipe book when they join.
 * New recipes are included automatically, as long as their key uses this plugin
 * (new NamespacedKey(plugin, "...")).
 */
public final class RecipeUnlockListener implements Listener {

    private final Plugin plugin;

    public RecipeUnlockListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Go through every recipe on the server and keep the ones whose key starts with "foodrework:".
        List<NamespacedKey> ourRecipes = new ArrayList<>();
        Iterator<Recipe> recipes = plugin.getServer().recipeIterator();
        while (recipes.hasNext()) {
            if (recipes.next() instanceof Keyed recipe
                    && recipe.getKey().getNamespace().equals(plugin.namespace())) {
                ourRecipes.add(recipe.getKey());
            }
        }

        // Recipes the player already knows are skipped.
        event.getPlayer().discoverRecipes(ourRecipes);
    }
}
