package io.github.emmett.foodrework.drops;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;

/** Multiplies the amount of each dropped item. Decimals become a chance of one extra. */
public final class DropMultiplier {

    private DropMultiplier() {
    }

    /** Multiplies a single amount, such as how much corn to drop. Decimals become a chance of one extra. */
    public static int multiply(int amount, double multiplier) {
        double exact = amount * multiplier;
        int newAmount = (int) exact;
        if (ThreadLocalRandom.current().nextDouble() < exact - newAmount) {
            newAmount++;
        }
        return newAmount;
    }

    /** Multiplies every drop except the materials in skip. */
    public static void multiply(List<Item> drops, double multiplier, Set<Material> skip) {
        for (Item drop : drops) {
            ItemStack stack = drop.getItemStack();
            if (skip.contains(stack.getType())) {
                continue;
            }

            double exact = stack.getAmount() * multiplier; // e.g. 1 * 1.5 = 1.5
            int newAmount = (int) exact;                   // whole part: 1
            double leftover = exact - newAmount;           // chance part: 0.5

            // nextDouble() gives a random number from 0.0 up to (not including) 1.0.
            // It is below 0.5 half of the time.
            if (ThreadLocalRandom.current().nextDouble() < leftover) {
                newAmount++;
            }

            stack.setAmount(Math.min(newAmount, stack.getMaxStackSize()));
            drop.setItemStack(stack);
        }
    }
}
