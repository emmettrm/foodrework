package io.github.emmett.foodrework.buff;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Runs once a second: shows each active bonus as an effect icon with a timer in the
 * top-right corner, and ends bonuses that ran out.
 *
 * How the icons get there: the plugin sends them as action bar text (the line above the
 * hotbar), coloured with a "secret" colour. The resource pack's text shader
 * (resourcepack/assets/minecraft/shaders/core/text.vsh) spots that colour and moves the
 * icons into the effect row instead. Players without the shader see them above the hotbar.
 */
public final class BuffDisplayTask implements Runnable {

    // The resource pack font that turns these characters into pictures:
    // resourcepack/assets/foodrework/font/icons.json
    private static final Key ICON_FONT = Key.key("foodrework", "icons");

    /** The character for vanilla's effect frame (the dark square behind each effect icon). */
    private static final char FRAME = '';

    /** The timer font's characters for 0 to 9 are  to  (textures/font/timer_digits.png). */
    private static final char TIMER_ZERO = '';
    private static final char TIMER_COLON = '';
    private static final char TIMER_MINUTES = ''; // a small "m"

    // The blue part of the secret colour says which piece a character is. Must match text.vsh.
    private static final int FRAME_PIECE = 1;
    private static final int ICON_PIECE = 2;
    /** Timer characters use 64 + how many pixels from the frame's left edge they start. */
    private static final int TIMER_PIECE_START = 64;

    /** The frame is 24 pixels wide. The timer ends 1 pixel inside its right edge. */
    private static final int TIMER_RIGHT_EDGE = 23;

    /** Like vanilla effects, icons blink during the last 10 seconds. */
    private static final long BLINK_MILLIS = 10_000;

    private final BuffManager buffs;

    public BuffDisplayTask(BuffManager buffs) {
        this.buffs = buffs;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Our icons go to the left of the player's vanilla good-effect icons (top row).
            int slot = countBeneficialEffectIcons(player);
            Component line = Component.empty();
            boolean hasBonus = false;
            boolean endedOne = false;

            for (Buff buff : Buff.values()) {
                if (!buffs.hasEntry(player, buff)) {
                    continue;
                }

                long remaining = buffs.remainingMillis(player, buff);
                if (remaining == 0) {
                    buffs.clear(player, buff);
                    player.sendMessage(Component.text(buff.displayName() + " has worn off.", NamedTextColor.GRAY));
                    endedOne = true;
                    continue;
                }

                hasBonus = true;
                slot++;

                // Blink: near the end, hide the frame and icon every other second.
                // The timer stays, so you can still read how long is left.
                boolean hiddenThisSecond = remaining <= BLINK_MILLIS && (remaining / 1000) % 2 == 1;
                if (!hiddenThisSecond) {
                    line = line.append(piece(FRAME, slot, FRAME_PIECE))
                            .append(piece(buff.icon(), slot, ICON_PIECE));
                }
                line = line.append(timer(remaining, slot));
            }

            // Send only when we have something to show, so other action bar messages aren't
            // wiped every second. When the last bonus ends, send an empty line once so its
            // icon disappears straight away.
            if (hasBonus || endedOne) {
                player.sendActionBar(line);
            }
        }
    }

    /**
     * The time left, such as 2:31, drawn at the bottom-right of the frame like an item count.
     * Ten minutes or more is shown as whole minutes, such as 12m, so it always fits.
     */
    private static Component timer(long remainingMillis, int slot) {
        long totalSeconds = (remainingMillis + 999) / 1000; // round up
        long minutes = totalSeconds / 60;
        String text = minutes < 10
                ? minutes + ":" + String.format("%02d", totalSeconds % 60)
                : Math.min(minutes, 99) + "m";

        // Each character is told exactly where it goes, so first add up the total width.
        // Digits and "m" are 5 pixels wide plus a 1-pixel gap; the colon is 1 pixel plus a gap.
        int width = 0;
        for (char c : text.toCharArray()) {
            width += advance(c);
        }

        Component timer = Component.empty();
        int x = TIMER_RIGHT_EDGE - width;
        for (char c : text.toCharArray()) {
            timer = timer.append(piece(timerCharacter(c), slot, TIMER_PIECE_START + x));
            x += advance(c);
        }
        return timer;
    }

    /** How many pixels a timer character moves the next one along. */
    private static int advance(char c) {
        return c == ':' ? 2 : 6;
    }

    /** The timer font's character for a normal digit, colon or "m". */
    private static char timerCharacter(char c) {
        if (c == ':') {
            return TIMER_COLON;
        }
        if (c == 'm') {
            return TIMER_MINUTES;
        }
        return (char) (TIMER_ZERO + (c - '0'));
    }

    /**
     * One character of the icon font, coloured with the secret colour the shader looks for:
     * red 254 = "this is ours", green = slot counted from the right edge, blue = which piece.
     */
    private static Component piece(char character, int slot, int pieceType) {
        return Component.text(String.valueOf(character))
                .font(ICON_FONT)
                .color(TextColor.color(254, Math.min(slot, 255), pieceType))
                // No text shadow, so the shader doesn't have to move a second copy.
                // (The timer digits have their own shadow drawn into the picture.)
                .shadowColor(ShadowColor.none());
    }

    /** How many icons vanilla is already drawing in the top row (good effects with a visible icon). */
    private static int countBeneficialEffectIcons(Player player) {
        int count = 0;
        for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.hasIcon() && effect.getType().getEffectCategory() == PotionEffectType.Category.BENEFICIAL) {
                count++;
            }
        }
        return count;
    }
}
