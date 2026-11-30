package io.github.emmett.foodrework.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.emmett.foodrework.food.CustomFoods;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * /foodrework give <item> [amount]: gives yourself one of our custom items, for testing.
 * Only operators can use it (permission foodrework.admin).
 */
public final class GiveCommand {

    private final Map<String, Supplier<ItemStack>> items = new LinkedHashMap<>();

    public GiveCommand(CustomFoods customFoods) {
        items.put(CustomFoods.APPLE_PIE, customFoods::createApplePie);
        items.put(CustomFoods.CORN, customFoods::createCorn);
        items.put(CustomFoods.CORN_SEEDS, customFoods::createCornSeeds);
        items.put(CustomFoods.CORN_BREAD, customFoods::createCornBread);
        items.put(CustomFoods.POPCORN, customFoods::createPopcorn);
    }

    /** The command tree, registered in Foodrework.onEnable. */
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("foodrework")
                .requires(source -> source.getSender().hasPermission("foodrework.admin"))
                .then(Commands.literal("give")
                        .then(Commands.argument("item", StringArgumentType.word())
                                // Suggest the item names while typing.
                                .suggests((context, builder) -> {
                                    items.keySet().forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(context -> give(context, 1))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                        .executes(context -> give(context, IntegerArgumentType.getInteger(context, "amount"))))))
                .build();
    }

    private int give(CommandContext<CommandSourceStack> context, int amount) {
        if (!(context.getSource().getExecutor() instanceof Player player)) {
            context.getSource().getSender().sendMessage(Component.text("Only players can use this.", NamedTextColor.RED));
            return 0;
        }
        String name = StringArgumentType.getString(context, "item");
        Supplier<ItemStack> maker = items.get(name);
        if (maker == null) {
            player.sendMessage(Component.text("Unknown item. Try: " + String.join(", ", items.keySet()), NamedTextColor.RED));
            return 0;
        }
        ItemStack item = maker.get();
        item.setAmount(amount);
        // Anything that doesn't fit in the inventory is dropped at the player's feet.
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        player.sendMessage(Component.text("Gave " + amount + " " + name + ".", NamedTextColor.GREEN));
        return 1;
    }
}
