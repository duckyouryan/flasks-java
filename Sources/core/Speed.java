package flasks.core;

/** Скорость анимации: те же пять значений, что в iPad-версии. */
public final class Speed {
    public static final int VERY_FAST = 0;
    public static final int FAST = 1;
    public static final int STANDARD = 2;
    public static final int SLOW = 3;
    public static final int VERY_SLOW = 4;
    public static final int DEFAULT = STANDARD;
    public static final int COUNT = 5;

    private Speed() {}

    /** Множитель длительности в промилле: ×0.25, ×0.5, ×1, ×2, ×4. */
    public static int scale(int value) {
        if (value == VERY_FAST) return 250;
        if (value == FAST) return 500;
        if (value == SLOW) return 2000;
        if (value == VERY_SLOW) return 4000;
        return 1000;
    }
}
