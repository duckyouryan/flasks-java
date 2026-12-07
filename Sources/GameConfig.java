package flasks;

/** Все числа и коды клавиш в одном месте (task.md, раздел 12). */
public class GameConfig {
    public static final int UNDO_PER_LEVEL = 3;
    public static final int HINTS_PER_LEVEL = 3;
    public static final int RESERVE_MAX_CAP = 4;
    public static final int TIMER_BASE_SEC = 10;
    public static final int FLASK_CAP = 4;
    public static final int MAX_FLASKS = 8;
    public static final int TARGET_FPS = 30;
    public static final int INPUT_QUEUE_MAX = 16;
    public static final boolean DEBUG_FPS = false;

    public static final int POUR_BASE_MS = 120;
    public static final int POUR_PER_SEGMENT_MS = 80;
    public static final int BLINK_MS = 2000;
    public static final int BLINK_PHASES = 6;
    public static final int WIN_DELAY_MS = 500;

    public static final int KEY_LEFT_SOFT = -6;
    public static final int KEY_RIGHT_SOFT = -7;
    public static final int KEY_UP = -1;
    public static final int KEY_DOWN = -2;
    public static final int KEY_LEFT = -3;
    public static final int KEY_RIGHT = -4;
    public static final int KEY_FIRE = -5;
    public static final int KEY_0 = 48;
    public static final int KEY_1 = 49;
    public static final int KEY_8 = 56;
    public static final int KEY_9 = 57;
    public static final int KEY_STAR = 42;
    public static final int KEY_POUND = 35;

    /** Скорость анимации: 0..4 как в iPad-версии. */
    public static final int SPEED_VERY_FAST = flasks.core.Speed.VERY_FAST;
    public static final int SPEED_FAST = flasks.core.Speed.FAST;
    public static final int SPEED_STANDARD = flasks.core.Speed.STANDARD;
    public static final int SPEED_SLOW = flasks.core.Speed.SLOW;
    public static final int SPEED_VERY_SLOW = flasks.core.Speed.VERY_SLOW;
    public static final int SPEED_DEFAULT = flasks.core.Speed.DEFAULT;
    public static final int SPEED_COUNT = flasks.core.Speed.COUNT;

    public static int speedScale(int speed) { return flasks.core.Speed.scale(speed); }

    /** Внутренние коды для очереди ввода. */
    public static final int IN_UNDO = 10;
    public static final int IN_RESERVE = 11;
    public static final int IN_LEFT_SOFT = 12;

    public static final int COLOR_BG = 0x1E2230;
    public static final int COLOR_GLASS = 0x2A3042;
    public static final int COLOR_OUTLINE = 0x8A94A8;
    public static final int COLOR_GLOSS = 0x4A5470;
    public static final int COLOR_TEXT = 0xE8ECF4;
    public static final int COLOR_ACCENT = 0x5BC0EB;
    public static final int COLOR_DIM = 0x6B7280;
    public static final int COLOR_RED = 0xE8564F;

    private GameConfig() {
    }
}
