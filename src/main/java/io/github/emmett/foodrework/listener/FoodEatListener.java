package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import io.github.emmett.foodrework.food.CustomFoods;
import io.github.emmett.foodrework.food.FoodEffects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/** Gives players a bonus effect when they eat certain foods. */
public final class FoodEatListener implements Listener {

    private final BuffManager buffs;
    private final CustomFoods customFoods;

    public FoodEatListener(BuffManager buffs, CustomFoods customFoods) {
        this.buffs = buffs;
        this.customFoods = customFoods;
    }

    @EventHandler(ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        Player player = event.getPlayer();

        // Our own foods come first. An apple pie is a pumpkin pie underneath,
        // so without this check it would also get the pumpkin pie's Lumber Bonus.
        String customFoodId = customFoods.customFoodId(item);
        if (customFoodId != null) {
            PotionEffect customEffect = FoodEffects.forCustomFood(customFoodId);
            if (customEffect != null) {
                player.addPotionEffect(customEffect);
            }
            return; // stop here: skip the vanilla food lookups below
        }

        Material food = item.getType();

        PotionEffect effect = FoodEffects.forFood(food);
        if (effect != null) {
            player.addPotionEffect(effect);
        }

        Buff buff = FoodEffects.buffForFood(food);
        if (buff != null) {
            buffs.give(player, buff);
            player.sendMessage(Component.text(
                    buff.displayName() + " active for " + buffs.durationSeconds(buff) + " seconds!",
                    NamedTextColor.GREEN));
        }
    }
}
