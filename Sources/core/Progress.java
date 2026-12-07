package flasks.core;

/** Persisted game progress and the complete resumable state of the current level. */
public final class Progress {
    public static final int VERSION = 3;
    public static final int MAX_SAVED_MOVES = 1024;

    public int nextOrdinal = 1;
    public boolean hasCurrent;
    public int currentOrdinal;
    public int currentDifficulty;
    public long currentSeed;
    public int currentRegular;
    public int currentReserveCap;
    public int currentUndoCharges;
    public int currentTimerUndoGrants;
    public final int[][] initialTubes = new int[Board.MAX_TUBES][Board.CAP];
    public final int[][] currentTubes = new int[Board.MAX_TUBES][Board.CAP];
    public final int[][] moves = new int[MAX_SAVED_MOVES][3];
    public int moveCount;

    private Progress() {}

    public static Progress create() { return new Progress(); }

    public static Progress decode(byte[] data) {
        Progress p = create();
        if (data == null || data.length < 2) return p;
        if ((data[0] & 255) == 2) return decodeV2(data);
        if ((data[0] & 255) != VERSION) return p;
        try {
            int pos = 1;
            p.nextOrdinal = readInt(data, pos); pos += 4;
            if (p.nextOrdinal < 1) return create();
            p.hasCurrent = readByte(data, pos++) == 1;
            if (!p.hasCurrent) return p;
            p.currentOrdinal = readInt(data, pos); pos += 4;
            p.currentDifficulty = readByte(data, pos++);
            p.currentSeed = readLong(data, pos); pos += 8;
            p.currentRegular = readByte(data, pos++);
            p.currentReserveCap = readByte(data, pos++);
            p.currentUndoCharges = readByte(data, pos++);
            p.currentTimerUndoGrants = readByte(data, pos++);
            if (p.currentOrdinal < 1 || p.currentDifficulty < 1 || p.currentDifficulty > 10
                    || p.currentRegular < 2 || p.currentRegular > Board.REGULAR_TUBES
                    || p.currentReserveCap < 0 || p.currentReserveCap > Board.CAP
                    || p.currentUndoCharges > 255 || p.currentTimerUndoGrants > 255) return create();
            pos = readTubes(data, pos, p.currentRegular, p.initialTubes);
            pos = readTubes(data, pos, p.currentRegular + 1, p.currentTubes);
            validateTubes(p.initialTubes, p.currentRegular);
            validateTubes(p.currentTubes, p.currentRegular + 1);
            int reserveCount = 0;
            for (int i = 0; i < Board.CAP; i++) if (p.currentTubes[p.currentRegular][i] != 0) reserveCount++;
            if (reserveCount > p.currentReserveCap) return create();
            p.moveCount = (readByte(data, pos++) << 8) | readByte(data, pos++);
            if (p.moveCount > MAX_SAVED_MOVES) return create();
            for (int i = 0; i < p.moveCount; i++) {
                for (int j = 0; j < 3; j++) p.moves[i][j] = readByte(data, pos++);
                int[] m = p.moves[i];
                if (m[0] >= p.currentRegular + 1 || m[1] >= p.currentRegular + 1
                        || m[0] == m[1] || m[2] < 1 || m[2] > Board.CAP) return create();
            }
            if (pos != data.length) return create();
            return p;
        } catch (RuntimeException e) {
            return create();
        }
    }

    /** Best-effort migration from v2: keep a non-tutorial in-progress board. */
    private static Progress decodeV2(byte[] data) {
        Progress p = create();
        try {
            int pos = 2 + 10 * 8;
            if (readByte(data, pos++) != 1) return p;
            boolean tutorial = readByte(data, pos++) == 1;
            int difficulty = readByte(data, pos++);
            long oldCounter = readLong(data, pos); pos += 8;
            int regular = readByte(data, pos++);
            int reserveCap = readByte(data, pos++);
            if (tutorial || difficulty < 1 || difficulty > 10 || regular < 2
                    || regular > Board.REGULAR_TUBES || reserveCap > Board.CAP) return p;
            p.hasCurrent = true;
            p.currentOrdinal = 1;
            p.currentDifficulty = difficulty;
            p.currentSeed = oldCounter;
            p.currentRegular = regular;
            p.currentReserveCap = reserveCap;
            p.currentUndoCharges = 3;
            pos = readTubes(data, pos, regular, p.initialTubes);
            copyTubes(p.initialTubes, regular, p.currentTubes);
            validateTubes(p.initialTubes, regular);
            return p;
        } catch (RuntimeException e) {
            return create();
        }
    }

    public static byte[] encode(Progress p) {
        int size = 1 + 4 + 1;
        if (p.hasCurrent) size += 4 + 1 + 8 + 4 + (2 * p.currentRegular + 1) * Board.CAP
                + 2 + p.moveCount * 3;
        byte[] out = new byte[size];
        int pos = 0;
        out[pos++] = (byte) VERSION;
        writeInt(out, pos, p.nextOrdinal); pos += 4;
        out[pos++] = (byte) (p.hasCurrent ? 1 : 0);
        if (p.hasCurrent) {
            writeInt(out, pos, p.currentOrdinal); pos += 4;
            out[pos++] = (byte) p.currentDifficulty;
            writeLong(out, pos, p.currentSeed); pos += 8;
            out[pos++] = (byte) p.currentRegular;
            out[pos++] = (byte) p.currentReserveCap;
            out[pos++] = (byte) p.currentUndoCharges;
            out[pos++] = (byte) p.currentTimerUndoGrants;
            pos = writeTubes(out, pos, p.currentRegular, p.initialTubes);
            pos = writeTubes(out, pos, p.currentRegular + 1, p.currentTubes);
            out[pos++] = (byte) (p.moveCount >>> 8);
            out[pos++] = (byte) p.moveCount;
            for (int i = 0; i < p.moveCount; i++) {
                for (int j = 0; j < 3; j++) out[pos++] = (byte) p.moves[i][j];
            }
        }
        return out;
    }

    public void setCurrent(LevelGenerator.Level level, int ordinal) {
        hasCurrent = true;
        currentOrdinal = ordinal;
        currentDifficulty = level.difficulty;
        currentSeed = level.counter;
        currentRegular = level.regular;
        currentReserveCap = 0;
        currentUndoCharges = 3;
        currentTimerUndoGrants = 0;
        moveCount = 0;
        copyTubes(level.tubes, level.regular, initialTubes);
        copyTubes(level.tubes, level.regular, currentTubes);
    }

    public void setCurrentState(int reserveCap, int undoCharges, int timerGrants,
                                int[][] tubes, int[][] moveData, int movesSize) {
        if (!hasCurrent) return;
        currentReserveCap = reserveCap < 0 ? 0 : (reserveCap > Board.CAP ? Board.CAP : reserveCap);
        currentUndoCharges = undoCharges < 0 ? 0 : (undoCharges > 255 ? 255 : undoCharges);
        currentTimerUndoGrants = timerGrants < 0 ? 0 : (timerGrants > 255 ? 255 : timerGrants);
        copyTubes(tubes, currentRegular + 1, currentTubes);
        moveCount = movesSize > MAX_SAVED_MOVES ? MAX_SAVED_MOVES : movesSize;
        for (int i = 0; i < moveCount; i++) {
            for (int j = 0; j < 3; j++) moves[i][j] = moveData[i][j];
        }
    }

    public static LevelGenerator.Level toLevel(Progress p) {
        LevelGenerator.Level level = new LevelGenerator.Level();
        level.difficulty = p.currentDifficulty;
        level.counter = p.currentSeed;
        level.ordinal = p.currentOrdinal;
        level.regular = p.currentRegular;
        level.tubes = new int[level.regular][Board.CAP];
        level.initialTubes = new int[level.regular][Board.CAP];
        for (int t = 0; t < level.regular; t++) {
            for (int i = 0; i < Board.CAP; i++) {
                level.tubes[t][i] = p.currentTubes[t][i];
                level.initialTubes[t][i] = p.initialTubes[t][i];
            }
        }
        level.reserveCap = p.currentReserveCap;
        level.reserveColors = new int[Board.CAP];
        System.arraycopy(p.currentTubes[level.regular], 0, level.reserveColors, 0, Board.CAP);
        level.undoCharges = p.currentUndoCharges;
        level.timerUndoGrants = p.currentTimerUndoGrants;
        level.moves = new int[p.moveCount][3];
        for (int i = 0; i < p.moveCount; i++) {
            for (int j = 0; j < 3; j++) level.moves[i][j] = p.moves[i][j];
        }
        return level;
    }

    public static void copyTubes(int[][] src, int regular, int[][] dst) {
        for (int t = 0; t < Board.MAX_TUBES; t++) {
            for (int i = 0; i < Board.CAP; i++) dst[t][i] = 0;
        }
        for (int t = 0; t < regular; t++) {
            for (int i = 0; i < Board.CAP; i++) dst[t][i] = src[t][i];
        }
    }

    private static void validateTubes(int[][] tubes, int count) {
        for (int t = 0; t < count; t++) {
            int zeroSeen = 0;
            for (int i = 0; i < Board.CAP; i++) {
                int color = tubes[t][i];
                if (color < 0 || color > 8) throw new IllegalArgumentException("invalid saved color");
                if (color == 0) zeroSeen++;
                else if (zeroSeen > 0) throw new IllegalArgumentException("non-contiguous saved tube");
            }
        }
    }
    private static int readTubes(byte[] data, int pos, int regular, int[][] tubes) {
        for (int t = 0; t < regular; t++) for (int i = 0; i < Board.CAP; i++) tubes[t][i] = readByte(data, pos++);
        return pos;
    }
    private static int writeTubes(byte[] out, int pos, int regular, int[][] tubes) {
        for (int t = 0; t < regular; t++) for (int i = 0; i < Board.CAP; i++) out[pos++] = (byte) tubes[t][i];
        return pos;
    }
    private static int readByte(byte[] d, int p) { if (p < 0 || p >= d.length) throw new IllegalArgumentException(); return d[p] & 255; }
    private static int readInt(byte[] d, int p) { return (readByte(d,p)<<24)|(readByte(d,p+1)<<16)|(readByte(d,p+2)<<8)|readByte(d,p+3); }
    private static long readLong(byte[] d, int p) { long v=0; for(int i=0;i<8;i++) v=(v<<8)|readByte(d,p+i); return v; }
    private static void writeInt(byte[] d,int p,int v) { for(int i=3;i>=0;i--) d[p+3-i]=(byte)(v >>> (i*8)); }
    private static void writeLong(byte[] d,int p,long v) { for(int i=7;i>=0;i--) d[p+7-i]=(byte)(v >>> (i*8)); }
}
