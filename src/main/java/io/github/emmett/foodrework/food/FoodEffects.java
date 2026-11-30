package io.github.emmett.foodrework.food;
import io.github.emmett.foodrework.buff.Buff;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * The list of foods and the effect each one gives.
 * To add a new food, add one line to EFFECTS, BUFFS or CUSTOM_FOOD_EFFECTS.
 */
public final class FoodEffects {

    private static final int TICKS_PER_SECOND = 20;

    private static final Map<Material, PotionEffect> EFFECTS = Map.of(
            Material.COOKIE, new PotionEffect(PotionEffectType.SPEED, 20 * TICKS_PER_SECOND, 0)
    );

    // Foods that give one of our own custom bonuses.
    private static final Map<Material, Buff> BUFFS = Map.of(
            Material.RABBIT_STEW, Buff.HARVEST,
            Material.PUMPKIN_PIE, Buff.LUMBER
    );

    // Our own foods, looked up by their custom_food tag instead of their material.
    private static final Map<String, PotionEffect> CUSTOM_FOOD_EFFECTS = Map.of(
            CustomFoods.APPLE_PIE, new PotionEffect(PotionEffectType.REGENERATION, 10 * TICKS_PER_SECOND, 0)
    );

    // Private constructor: this class only holds data, so nobody needs to create one.
    private FoodEffects() {
    }

    /** Returns the effect for one of our custom foods, or null if it has none. */
    public static PotionEffect forCustomFood(String customFoodId) {
        return CUSTOM_FOOD_EFFECTS.get(customFoodId);
    }

    /** Returns the effect for this food, or null if the food has no effect. */
    public static PotionEffect forFood(Material food) {
        return EFFECTS.get(food);
    }

    /** Returns the custom bonus for this food, or null if the food has none. */
    public static Buff buffForFood(Material food) {
        return BUFFS.get(food);
    }
}
