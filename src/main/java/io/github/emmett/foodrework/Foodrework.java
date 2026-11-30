package io.github.emmett.foodrework;

import com.jeff_media.customblockdata.CustomBlockData;
import io.github.emmett.foodrework.buff.BuffDisplayTask;
import io.github.emmett.foodrework.buff.BuffManager;
import io.github.emmett.foodrework.command.GiveCommand;
import io.github.emmett.foodrework.crop.CornCrops;
import io.github.emmett.foodrework.dialog.BonusesDialog;
import io.github.emmett.foodrework.food.CustomFoods;
import io.github.emmett.foodrework.food.FoodTooltips;
import io.github.emmett.foodrework.listener.BonusesDialogListener;
import io.github.emmett.foodrework.listener.BuffDeathListener;
import io.github.emmett.foodrework.listener.CornCropListener;
import io.github.emmett.foodrework.listener.CropDropListener;
import io.github.emmett.foodrework.listener.CustomItemCraftListener;
import io.github.emmett.foodrework.listener.FoodEatListener;
import io.github.emmett.foodrework.listener.FoodTooltipListener;
import io.github.emmett.foodrework.listener.PlacedLogListener;
import io.github.emmett.foodrework.listener.RecipeUnlockListener;
import io.github.emmett.foodrework.listener.WoodDropListener;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class Foodrework extends JavaPlugin {

    @Override
    public void onEnable() {
        // Copy config.yml into the plugin folder the first time the plugin runs.
        saveDefaultConfig();

        BuffManager buffs = new BuffManager(this);

        // Our own items, such as the apple pie and corn, and their crafting and cooking recipes.
        CustomFoods customFoods = new CustomFoods(this);
        customFoods.registerRecipes();

        // The corn crop: planting, growing and harvesting.
        CornCrops corn = new CornCrops(this, customFoods, buffs);

        // Let CustomBlockData clean up marks when blocks break, burn, explode or are pushed.
        CustomBlockData.registerListener(this);

        // Hand each listener to Paper so it starts receiving events.
        PluginManager plugins = getServer().getPluginManager();
        plugins.registerEvents(new FoodEatListener(buffs, customFoods), this);
        plugins.registerEvents(new RecipeUnlockListener(this), this);
        plugins.registerEvents(new BuffDeathListener(buffs), this);
        plugins.registerEvents(new CropDropListener(buffs), this);
        plugins.registerEvents(new PlacedLogListener(this), this);
        plugins.registerEvents(new WoodDropListener(this, buffs), this);
        plugins.registerEvents(new BonusesDialogListener(this, new BonusesDialog(buffs)), this);
        plugins.registerEvents(new CustomItemCraftListener(this, customFoods), this);
        plugins.registerEvents(new CornCropListener(this, corn, customFoods), this);

        // "When eaten: Speed (0:20)" lines in the tooltip of every food that gives an effect.
        FoodTooltips foodTooltips = new FoodTooltips(this, buffs, customFoods);
        FoodTooltipListener foodTooltipListener = new FoodTooltipListener(this, foodTooltips);
        plugins.registerEvents(foodTooltipListener, this);
        foodTooltipListener.startTimer();

        // Update the bonus icons once a second (20 ticks).
        getServer().getScheduler().runTaskTimer(this, new BuffDisplayTask(buffs), 20L, 20L);

        // Check every corn plant for growth every few seconds (config: corn.growth-check-seconds).
        long growthTicks = Math.max(1, getConfig().getLong("corn.growth-check-seconds", 30)) * 20L;
        getServer().getScheduler().runTaskTimer(this, corn::growthTick, growthTicks, growthTicks);

        // /foodrework give <item> [amount], for operators to test custom items.
        GiveCommand giveCommand = new GiveCommand(customFoods);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(giveCommand.build(), "Foodrework admin commands"));

        getLogger().info("Foodrework enabled!");
    }
}
