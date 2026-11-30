package io.github.emmett.foodrework.buff;

/** The custom bonuses a food can give. */
public enum Buff {
    // '' is a "private use" character: it has no letter of its own, so the
    // resource pack's foodrework:icons font can draw a picture for it instead.
    HARVEST("harvest", "Harvest Bonus", "Crops drop extra items.", ''),
    LUMBER("lumber", "Lumber Bonus", "Logs drop extra items.", '');

    private final String id;
    private final String displayName;
    private final String description;
    private final char icon;

    Buff(String id, String displayName, String description, char icon) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.icon = icon;
    }

    /**
     * Short name used in config.yml and in the saved player data. It is also the start of the
     * resource pack's item model name, such as foodrework:harvest_bonus.
     */
    public String id() {
        return id;
    }

    /** Name shown to players. */
    public String displayName() {
        return displayName;
    }

    /** One sentence saying what the bonus does, shown in the pause menu's Food Bonuses window. */
    public String description() {
        return description;
    }

    /**
     * The character that the resource pack's foodrework:icons font draws as this bonus's icon.
     * Must match a "chars" entry in resourcepack/assets/foodrework/font/icons.json.
     */
    public char icon() {
        return icon;
    }
}
