package io.github.emmett.foodrework.food;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * The list of foods and the effect each one gives.
 * To add a new food, add one line to EFFECTS.
 */
public final class FoodEffects {

    private static final int TICKS_PER_SECOND = 20;

    private static final Map<Material, PotionEffect> EFFECTS = Map.of(
            Material.COOKIE, new PotionEffect(PotionEffectType.SPEED, 20 * TICKS_PER_SECOND, 0)
    );

    // Private constructor: this class only holds data, so nobody needs to create one.
    private FoodEffects() {
    }

    /** Returns the effect for this food, or null if the food has no effect. */
    public static PotionEffect forFood(Material food) {
        return EFFECTS.get(food);
    }
}
