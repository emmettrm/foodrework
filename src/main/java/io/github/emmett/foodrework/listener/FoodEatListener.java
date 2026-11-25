package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.food.FoodEffects;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.potion.PotionEffect;

/** Gives players a bonus effect when they eat certain foods. */
public final class FoodEatListener implements Listener {

    @EventHandler
    public void onEat(PlayerItemConsumeEvent event) {
        PotionEffect effect = FoodEffects.forFood(event.getItem().getType());

        // This food has no bonus effect, so do nothing.
        if (effect == null) {
            return;
        }

        event.getPlayer().addPotionEffect(effect);
    }
}