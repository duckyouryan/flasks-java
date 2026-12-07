package flasks;

/** Общий модальный поп-ап. */
public class Popup {
    public static final int INFO = 0;
    public static final int TIMER = 1;
    public static final int DEAD = 2;
    public static final int WIN = 3;
    public static final int CONFIRM = 4;

    public final int type;
    public final String title;
    public final String text;
    public final String left;
    public final String right;
    public long endTime = -1;
    public final long duration;
    public String[] lines;
    public int lineCount;
    private long pausedAt = -1;
    private int secsCached = -1;
    private String secsStr = "";

    public Popup(int type, String title, String text, String left, String right,
                 long durationMs, long now) {
        this.type = type;
        this.title = title;
        this.text = text;
        this.left = left;
        this.right = right;
        this.duration = durationMs;
        this.endTime = durationMs < 0 ? -1 : now + durationMs;
    }

    public String secondsText(int secs) {
        if (secs != secsCached) {
            secsCached = secs;
            secsStr = String.valueOf(secs);
        }
        return secsStr;
    }

    public long remaining(long now) {
        if (endTime < 0) return -1;
        long leftMs = endTime - now;
        return leftMs < 0 ? 0 : leftMs;
    }

    public void pause(long now) {
        if (endTime >= 0 && pausedAt < 0) pausedAt = now;
    }

    public void resume(long now) {
        if (pausedAt >= 0) {
            endTime += now - pausedAt;
            pausedAt = -1;
        }
    }
}
