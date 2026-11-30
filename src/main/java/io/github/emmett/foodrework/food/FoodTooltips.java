package io.github.emmett.foodrework.food;

import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;

/**
 * Writes the "When eaten:" lines into a food's tooltip, saying which effect it gives and
 * for how long, in the same style as a potion's tooltip:
 *
 *   When eaten:
 *    Speed (0:20)
 *    Harvest Bonus (3:00)
 *     Crops drop extra items.
 *
 * The lines are stored on the item itself (its "lore"), so every player sees them without
 * needing anything extra. FoodTooltipListener adds them to items as players get them.
 */
public final class FoodTooltips {

    private final BuffManager buffs;
    private final CustomFoods customFoods;
    // Remembers which tooltip an item already has, so unchanged items are left alone.
    private final NamespacedKey tooltipKey;

    public FoodTooltips(Plugin plugin, BuffManager buffs, CustomFoods customFoods) {
        this.buffs = buffs;
        this.customFoods = customFoods;
        this.tooltipKey = new NamespacedKey(plugin, "food_tooltip");
    }

    /** The tooltip lines for this food, or an empty list if eating it gives no effect. */
    public List<Component> linesFor(ItemStack item) {
        String customFoodId = customFoods.customFoodId(item);
        PotionEffect effect;
        Buff buff = null;
        if (customFoodId != null) {
            // Our own foods only use the custom food list (see FoodEatListener).
            effect = FoodEffects.forCustomFood(customFoodId);
        } else {
            effect = FoodEffects.forFood(item.getType());
            buff = FoodEffects.buffForFood(item.getType());
        }
        if (effect == null && buff == null) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(plain(Component.text("When eaten:", NamedTextColor.GRAY)));
        if (effect != null) {
            // The effect's name in the player's own language, like "Speed".
            Component name = Component.translatable(effect.getType().translationKey());
            if (effect.getAmplifier() > 0) {
                // Level II and up are shown the same way potions show them: "Speed II".
                name = name.append(Component.text(" "))
                        .append(Component.translatable("potion.potency." + effect.getAmplifier()));
            }
            long millis = effect.getDuration() * 50L; // 20 ticks a second, so 50 ms a tick
            lines.add(plain(Component.text(" ", NamedTextColor.BLUE)
                    .append(name)
                    .append(Component.text(" (" + BuffManager.formatTime(millis) + ")"))));
        }
        if (buff != null) {
            long millis = buffs.durationSeconds(buff) * 1000L;
            lines.add(plain(Component.text(
                    " " + buff.displayName() + " (" + BuffManager.formatTime(millis) + ")", NamedTextColor.BLUE)));
            lines.add(plain(Component.text("  " + buff.description(), NamedTextColor.DARK_GRAY)));
        }
        return lines;
    }

    /**
     * Puts the tooltip lines on this item if it is a food with an effect and doesn't have
     * the current lines yet. Returns true if the item was changed.
     */
    public boolean apply(ItemStack item) {
        if (item == null || item.isEmpty()) {
            return false;
        }
        List<Component> lines = linesFor(item);
        if (lines.isEmpty()) {
            return false;
        }
        // A short fingerprint of the lines. If the effect or its length changes in config.yml,
        // the fingerprint changes too and the item gets the new lines.
        String fingerprint = Integer.toHexString(lines.stream()
                .map(GsonComponentSerializer.gson()::serialize)
                .toList()
                .hashCode());
        if (fingerprint.equals(item.getPersistentDataContainer().get(tooltipKey, PersistentDataType.STRING))) {
            return false;
        }
        item.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
        item.editPersistentDataContainer(data -> data.set(tooltipKey, PersistentDataType.STRING, fingerprint));
        return true;
    }

    /** Lore is shown in purple italics unless told otherwise; make it look like a potion's tooltip instead. */
    private static Component plain(Component line) {
        return line.decoration(TextDecoration.ITALIC, false);
    }
}
