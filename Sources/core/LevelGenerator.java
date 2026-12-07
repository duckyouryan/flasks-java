package flasks.core;

/** Детерминированная генерация уровня на устройстве (CLDC 1.1). */
public final class LevelGenerator {
    public static final int MAX_ATTEMPTS = 400;
    public static final int MAX_NODES = Solver.MAX_NODES_LEVEL;
    private static final long GAMMA = 0x9E3779B97F4A7C15L;
    private static final long M1 = 0xBF58476D1CE4E5B9L;
    private static final long M2 = 0x94D049BB133111EBL;
    private static final long SALT = 0x9E3779B97F4A7C15L;

    /** Maximum number of regular flasks; the ninth keypad position is reserved. */
    private static final int MAX_REGULAR = Board.REGULAR_TUBES;

    public static final class Level {
        public int difficulty;
        public long counter;
        public int ordinal;
        public int regular;
        public int[][] tubes;
        public int[][] initialTubes;
        public int reserveCap;
        public int[] reserveColors = new int[Board.CAP];
        public int undoCharges = 3;
        public int timerUndoGrants;
        public int[][] moves = new int[0][3];
    }

    private LevelGenerator() {}

    public static long mix(long value) {
        long state = value + GAMMA;
        long z = state;
        z = (z ^ (z >>> 30)) * M1;
        z = (z ^ (z >>> 27)) * M2;
        return z ^ (z >>> 31);
    }

    public static long seed(long counter, int difficulty) {
        return mix(counter ^ ((long) difficulty * SALT));
    }

    private static long next(long[] state) {
        state[0] += GAMMA;
        long z = state[0];
        z = (z ^ (z >>> 30)) * M1;
        z = (z ^ (z >>> 27)) * M2;
        return z ^ (z >>> 31);
    }

    private static int below(long[] state, int n) {
        if (n <= 0) return 0;
        long value = next(state);
        if (value < 0) value &= 0x7FFFFFFFFFFFFFFFL;
        return (int) (value % n);
    }

    private static void shuffle(int[] a, int n, long[] rng) {
        for (int i = n - 1; i > 0; i--) {
            int j = below(rng, i + 1);
            int tmp = a[i];
            a[i] = a[j];
            a[j] = tmp;
        }
    }

    private static boolean complete(int[] tube) {
        if (tube[0] == 0) return false;
        for (int i = 1; i < Board.CAP; i++) if (tube[i] != tube[0]) return false;
        return true;
    }

    private static boolean meaningful(Board board, int regular) {
        for (int src = 0; src < regular; src++) {
            if (board.count(src) == 0 || board.complete(src)) continue;
            int top = board.topColor(src);
            boolean whole = true;
            for (int i = 0; i < board.count(src); i++) {
                if (board.colorAt(src, i) != top) { whole = false; break; }
            }
            for (int dst = 0; dst < regular; dst++) {
                if (!board.canPour(src, dst)) continue;
                if (whole && board.count(dst) == 0) continue;
                return true;
            }
        }
        return false;
    }

    public static Level generate(long seed, int difficulty) {
        return generate(seed, difficulty, 2);
    }

    /** Setting 1..4 controls the minimum number of colors (2..5). */
    public static Level generate(long seed, int difficulty, int setting) {
        if (difficulty < 1 || difficulty > 10) return null;
        if (setting < 1) setting = 1;
        if (setting > 4) setting = 4;
        int empty = difficulty <= 5 ? 2 : 1;
        int minColors = setting + 1;
        int minRegular = minColors + empty;
        if (minRegular > MAX_REGULAR) return null;

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            long[] rng = new long[1];
            rng[0] = mix(seed + (long) attempt * GAMMA);
            int regular = minRegular + below(rng, MAX_REGULAR - minRegular + 1);
            int colors = regular - empty;
            int[] segments = new int[colors * Board.CAP];
            int t = 0;
            for (int c = 0; c < colors; c++) {
                for (int i = 0; i < Board.CAP; i++) segments[t++] = c;
            }
            shuffle(segments, segments.length, rng);

            int[][] tubes = new int[regular][Board.CAP];
            for (int i = 0; i < regular; i++) {
                for (int j = 0; j < Board.CAP; j++) tubes[i][j] = 0;
            }
            for (int i = 0; i < colors; i++) {
                for (int j = 0; j < Board.CAP; j++) tubes[i][j] = segments[i * Board.CAP + j] + 1;
            }
            for (int i = 0; i < regular; i++) {
                int j = below(rng, regular);
                int[] tmp = tubes[i];
                tubes[i] = tubes[j];
                tubes[j] = tmp;
            }

            boolean bad = false;
            for (int i = 0; i < regular; i++) {
                if (complete(tubes[i])) { bad = true; break; }
            }
            if (bad) continue;

            Board board = new Board();
            board.init(regular, tubes);
            if (!meaningful(board, regular)) continue;
            if (Solver.solve(board, MAX_NODES) < 0) continue;

            Level out = new Level();
            out.difficulty = difficulty;
            out.counter = seed;
            out.regular = regular;
            out.tubes = tubes;
            out.initialTubes = new int[regular][Board.CAP];
            for (int i = 0; i < regular; i++) {
                System.arraycopy(tubes[i], 0, out.initialTubes[i], 0, Board.CAP);
            }
            return out;
        }
        return null;
    }
}
