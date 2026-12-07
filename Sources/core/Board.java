package flasks.core;

/** Чистая модель колб. Не зависит от javax.microedition. */
public class Board {
    public static final int REGULAR_TUBES = 8; // 8 колб уровня, 9-я — резерв
    public static final int MAX_TUBES = REGULAR_TUBES + 1;
    public static final int CAP = 4;

    private final int[][] colors = new int[MAX_TUBES][CAP];
    private final int[] count = new int[MAX_TUBES];
    private final int[] cap = new int[MAX_TUBES];
    private int k;

    public void init(int regular, int[][] data) {
        if (regular < 1 || regular > REGULAR_TUBES || data == null || data.length < regular) {
            throw new IllegalArgumentException("invalid regular tube count or data");
        }
        for (int t = 0; t < regular; t++) {
            if (data[t] == null || data[t].length < CAP) throw new IllegalArgumentException("invalid tube data");
            boolean emptySeen = false;
            for (int i = 0; i < CAP; i++) {
                if (data[t][i] < 0 || data[t][i] > 8) throw new IllegalArgumentException("invalid color");
                if (data[t][i] == 0) emptySeen = true;
                else if (emptySeen) throw new IllegalArgumentException("non-contiguous tube");
            }
        }
        k = regular;
        for (int t = 0; t < MAX_TUBES; t++) {
            count[t] = 0;
            cap[t] = 0;
            for (int i = 0; i < CAP; i++) {
                colors[t][i] = 0;
            }
        }
        for (int t = 0; t < k; t++) {
            cap[t] = CAP;
            for (int i = 0; i < CAP; i++) {
                int c = data[t][i];
                if (c != 0) {
                    colors[t][i] = c;
                    count[t]++;
                }
            }
        }
    }

    public int regularCount() {
        return k;
    }

    public int reserveIndex() {
        return k;
    }

    public int cap(int t) {
        return cap[t];
    }

    public int count(int t) {
        return count[t];
    }

    public int colorAt(int t, int idx) {
        return colors[t][idx];
    }

    public int topColor(int t) {
        return count[t] > 0 ? colors[t][count[t] - 1] : 0;
    }

    public void setReserveCap(int value) {
        if (value < 0) value = 0;
        if (value > CAP) value = CAP;
        cap[k] = value;
        if (count[k] > cap[k]) count[k] = cap[k];
    }

    public void setReserveState(int value, int[] data) {
        if (data == null || data.length < CAP) throw new IllegalArgumentException("invalid reserve data");
        setReserveCap(value);
        count[k] = 0;
        boolean emptySeen = false;
        for (int i = 0; i < CAP; i++) {
            int color = data[i];
            if (color < 0 || color > 8) throw new IllegalArgumentException("invalid reserve color");
            if (color == 0) emptySeen = true;
            else if (emptySeen) throw new IllegalArgumentException("non-contiguous reserve");
            colors[k][i] = color;
            if (color != 0) count[k]++;
        }
        if (count[k] > cap[k]) throw new IllegalArgumentException("reserve exceeds capacity");
    }

    public boolean complete(int t) {
        if (cap[t] != CAP || count[t] != CAP) return false;
        int c = colors[t][0];
        for (int i = 1; i < CAP; i++) {
            if (colors[t][i] != c) return false;
        }
        return true;
    }

    public boolean canPour(int s, int d) {
        if (s == d) return false;
        if (s < 0 || d < 0 || s >= MAX_TUBES || d >= MAX_TUBES) return false;
        if (cap[d] <= 0) return false;
        if (count[s] <= 0) return false;
        if (complete(s) || complete(d)) return false;
        if (count[d] >= cap[d]) return false;
        if (count[d] > 0 && topColor(s) != topColor(d)) return false;
        return true;
    }

    /** Переливает верхний блок целиком, но не больше свободного места. */
    public int pour(int s, int d) {
        if (!canPour(s, d)) return 0;
        int top = topColor(s);
        int block = 0;
        for (int i = count[s] - 1; i >= 0 && colors[s][i] == top; i--) {
            block++;
        }
        int room = cap[d] - count[d];
        int amount = block < room ? block : room;
        for (int i = 0; i < amount; i++) {
            int c = colors[s][count[s] - 1];
            colors[s][count[s] - 1] = 0;
            count[s]--;
            colors[d][count[d]++] = c;
        }
        return amount;
    }

    /** Откат: вернуть amount верхних сегментов из d в s. */
    public void undoPour(int s, int d, int amount) {
        if (s < 0 || d < 0 || s >= MAX_TUBES || d >= MAX_TUBES || s == d
                || amount < 1 || amount > CAP || count[d] < amount || count[s] + amount > cap[s]) {
            throw new IllegalArgumentException("invalid undo move");
        }
        for (int i = 0; i < amount; i++) {
            int c = colors[d][count[d] - 1];
            colors[d][count[d] - 1] = 0;
            count[d]--;
            colors[s][count[s]++] = c;
        }
    }

    public boolean isWon() {
        for (int t = 0; t < MAX_TUBES; t++) {
            if (count[t] == 0) continue;
            if (cap[t] != CAP) return false; // резерв с cap < 4 блокирует победу
            if (!complete(t)) return false;
        }
        return true;
    }

    public boolean hasAnyMove() {
        for (int s = 0; s < MAX_TUBES; s++) {
            for (int d = 0; d < MAX_TUBES; d++) {
                if (canPour(s, d)) return true;
            }
        }
        return false;
    }

    public void copyTo(int[][] target) {
        if (target == null || target.length < MAX_TUBES) throw new IllegalArgumentException("target too small");
        for (int t = 0; t < MAX_TUBES; t++) {
            if (target[t] == null || target[t].length < CAP) throw new IllegalArgumentException("target tube too small");
            for (int i = 0; i < CAP; i++) target[t][i] = colors[t][i];
        }
    }

    public boolean equalTo(Board other) {
        if (other == null || other.k != k) return false;
        for (int t = 0; t < MAX_TUBES; t++) {
            if (count[t] != other.count[t] || cap[t] != other.cap[t]) return false;
            for (int i = 0; i < CAP; i++) {
                if (colors[t][i] != other.colors[t][i]) return false;
            }
        }
        return true;
    }
}
