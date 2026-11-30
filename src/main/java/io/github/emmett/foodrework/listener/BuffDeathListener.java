package io.github.emmett.foodrework.listener;

import io.github.emmett.foodrework.buff.Buff;
import io.github.emmett.foodrework.buff.BuffManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/** Removes all custom bonuses when a player dies, like vanilla effects. */
public final class BuffDeathListener implements Listener {

    private final BuffManager buffs;

    public BuffDeathListener(BuffManager buffs) {
        this.buffs = buffs;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        for (Buff buff : Buff.values()) {
            buffs.clear(player, buff);
        }
    }
}
