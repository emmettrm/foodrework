package io.github.emmett.foodrework;

import io.github.emmett.foodrework.listener.FoodEatListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class Foodrework extends JavaPlugin {

    @Override
    public void onEnable() {
        // Hand each listener to Paper so it starts receiving events.
        getServer().getPluginManager().registerEvents(new FoodEatListener(), this);

        getLogger().info("Foodrework enabled!");
    }
}