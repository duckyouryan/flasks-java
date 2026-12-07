package flasks;

import javax.microedition.media.Manager;

/** Простые тоны: перелив, ошибка, победа. Ошибки не ломают игру. */
public class Sound {
    private Sound() {
    }

    public static void pour(boolean enabled) {
        if (enabled) tone(72, 60, 30);
    }

    public static void error(boolean enabled) {
        if (enabled) tone(48, 120, 30);
    }

    public static void win(boolean enabled) {
        if (!enabled) return;
        tone(72, 80, 30);
        tone(76, 80, 30);
        tone(79, 140, 30);
    }

    private static void tone(int note, int duration, int volume) {
        try {
            Manager.playTone(note, duration, volume);
        } catch (Exception e) {
            // Звук недоступен — продолжаем без него.
        }
    }
}
