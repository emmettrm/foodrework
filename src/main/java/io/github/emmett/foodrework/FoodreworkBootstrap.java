package io.github.emmett.foodrework;

import io.github.emmett.foodrework.dialog.BonusesDialog;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.tags.DialogTagKeys;
import io.papermc.paper.tag.TagEntry;
import java.util.Set;

/**
 * Runs while the server is starting, before worlds load (set as "bootstrapper" in
 * paper-plugin.yml). Some things, like pause menu buttons, can only be added this early.
 */
public final class FoodreworkBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {
        LifecycleEventManager<BootstrapContext> events = context.getLifecycleManager();

        // Add our "Food Bonuses" window to the server's list of dialogs.
        events.registerEventHandler(RegistryEvents.DIALOG.compose(), event ->
                event.registry().register(BonusesDialog.PAUSE_MENU_DIALOG, BonusesDialog::buildPauseMenuDialog));

        // Dialogs in the minecraft:pause_screen_additions tag get a button in the pause menu.
        events.registerEventHandler(LifecycleEvents.TAGS.preFlatten(RegistryKey.DIALOG), event ->
                event.registrar().addToTag(DialogTagKeys.PAUSE_SCREEN_ADDITIONS,
                        Set.of(TagEntry.valueEntry(BonusesDialog.PAUSE_MENU_DIALOG))));
    }
}
