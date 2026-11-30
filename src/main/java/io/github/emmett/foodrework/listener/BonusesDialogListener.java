package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.dialog.BonusesDialog;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** Opens a player's own Food Bonuses window when they click "Show my bonuses" or "Refresh". */
public final class BonusesDialogListener implements Listener {

    private final Plugin plugin;
    private final BonusesDialog dialog;

    public BonusesDialogListener(Plugin plugin, BonusesDialog dialog) {
        this.plugin = plugin;
        this.dialog = dialog;
    }

    @EventHandler
    public void onCustomClick(PlayerCustomClickEvent event) {
        if (!event.getIdentifier().equals(BonusesDialog.SHOW_BONUSES_CLICK)) {
            return;
        }
        // Only players who are in the game (not still joining) have bonuses to show.
        if (!(event.getCommonConnection() instanceof PlayerGameConnection connection)) {
            return;
        }
        Player player = connection.getPlayer();

        // This event can arrive on a network thread. Player data must be read on the
        // main server thread, so hand the work over to it.
        Runnable show = () -> {
            if (player.isOnline()) {
                player.showDialog(dialog.createFor(player));
            }
        };
        if (Bukkit.isPrimaryThread()) {
            show.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, show);
        }
    }
}
