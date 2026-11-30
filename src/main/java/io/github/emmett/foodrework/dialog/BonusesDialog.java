package io.github.emmett.foodrework.dialog;

import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.papermc.paper.registry.keys.DialogKeys;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The "Food Bonuses" button in the pause (Esc) menu and the window it opens.
 *
 * A pause menu button must be set up while the server starts, the same for every player,
 * so it can't show anyone's own timers. It opens a small fixed window with a
 * "Show my bonuses" button. Clicking that tells the plugin, and the plugin then opens a
 * second window made just for that player, with their bonuses and time left.
 */
public final class BonusesDialog {

    /** The fixed pause menu window. FoodreworkBootstrap registers it and adds it to the pause menu. */
    public static final TypedKey<Dialog> PAUSE_MENU_DIALOG = DialogKeys.create(Key.key("foodrework", "bonuses"));

    /** The message the client sends when a player clicks "Show my bonuses" or "Refresh". */
    public static final Key SHOW_BONUSES_CLICK = Key.key("foodrework", "show_bonuses");

    private static final Component TITLE = Component.text("Food Bonuses");

    private final BuffManager buffs;

    public BonusesDialog(BuffManager buffs) {
        this.buffs = buffs;
    }

    /** Fills in the fixed pause menu window. Runs once while the server starts. */
    public static void buildPauseMenuDialog(DialogRegistryEntry.Builder builder) {
        builder.base(DialogBase.builder(TITLE)
                        // externalTitle is the text on the pause menu button.
                        .externalTitle(TITLE)
                        .canCloseWithEscape(true)
                        .pause(false)
                        .body(List.of(DialogBody.plainMessage(
                                Component.text("See which food bonuses you have and how long they last."))))
                        .build())
                .type(DialogType.notice(showBonusesButton(Component.text("Show my bonuses"))));
    }

    /** Builds the window for one player, showing their bonuses right now. */
    public Dialog createFor(Player player) {
        List<DialogBody> body = new ArrayList<>();

        for (Buff buff : Buff.values()) {
            long remaining = buffs.remainingMillis(player, buff);
            if (remaining == 0) {
                continue;
            }
            Component text = Component.text()
                    .append(Component.text(buff.displayName(), NamedTextColor.GOLD))
                    .append(Component.text("  " + BuffManager.formatTime(remaining), NamedTextColor.WHITE))
                    .append(Component.newline())
                    .append(Component.text(buff.description(), NamedTextColor.GRAY))
                    .build();
            // An item body shows a 16x16 picture with the text beside it.
            body.add(DialogBody.item(iconItem(buff))
                    .description(DialogBody.plainMessage(text, 200))
                    .showTooltip(false)
                    .build());
        }

        if (body.isEmpty()) {
            body.add(DialogBody.plainMessage(Component.text(
                    "You don't have any food bonuses right now. Eat a bonus food to get one.",
                    NamedTextColor.GRAY)));
        }

        return Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(TITLE)
                        .canCloseWithEscape(true)
                        .pause(false)
                        .body(body)
                        .build())
                .type(DialogType.multiAction(List.of(showBonusesButton(Component.text("Refresh"))))
                        // A button with no action just closes the window.
                        .exitAction(ActionButton.builder(Component.text("Done")).build())
                        .build()));
    }

    /** A button that asks the plugin to open the player's own bonuses window. */
    private static ActionButton showBonusesButton(Component label) {
        return ActionButton.builder(label)
                .action(DialogAction.customClick(SHOW_BONUSES_CLICK, null))
                .build();
    }

    /**
     * A display-only item drawn with the bonus icon. foodrework:harvest_bonus means
     * resourcepack/assets/foodrework/items/harvest_bonus.json.
     */
    private static ItemStack iconItem(Buff buff) {
        ItemStack item = ItemStack.of(Material.PAPER);
        item.setData(DataComponentTypes.ITEM_MODEL, Key.key("foodrework", buff.id() + "_bonus"));
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(buff.displayName()));
        return item;
    }
}
