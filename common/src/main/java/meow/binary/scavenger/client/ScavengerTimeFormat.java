package meow.binary.scavenger.client;

import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.Identifier;

public final class ScavengerTimeFormat {
    private ScavengerTimeFormat() {
    }

    public static double tickrate(Identifier modifierId) {
        return modifierId.equals(Modifiers.SPEED_UP.getId()) ? 40d : 20d;
    }

    public static double totalSeconds(long ticks, Identifier modifierId) {
        return ticks / tickrate(modifierId);
    }

    public static String format(long ticks, Identifier modifierId) {
        return format(ticks, modifierId, true);
    }

    public static String format(long ticks, Identifier modifierId, boolean showMs) {
        return format(totalSeconds(ticks, modifierId), showMs);
    }

    public static String format(double totalSeconds, boolean showMs) {
        return showMs ? timeText(totalSeconds) + millisText(totalSeconds) : timeText(totalSeconds);
    }

    /**
     * Width of the timer text as rendered by {@code ScavengerClient.renderTimerText}, whose whole-second
     * part is drawn at double size and the milliseconds at normal size.
     */
    public static int timerWidth(Font font, double totalSeconds, boolean showMs) {
        int width = font.width(timeText(totalSeconds)) * 2;
        return showMs ? width + font.width(millisText(totalSeconds)) : width;
    }

    private static String timeText(double totalSeconds) {
        int hours = (int) (totalSeconds / 3600);
        int minutes = (int) ((totalSeconds % 3600) / 60);
        int seconds = (int) (totalSeconds % 60);
        return String.format("%d:%02d:%02d", hours, minutes, seconds);
    }

    private static String millisText(double totalSeconds) {
        int millis = (int) ((totalSeconds - Math.floor(totalSeconds)) * 100);
        return String.format(".%02d", millis);
    }
}
