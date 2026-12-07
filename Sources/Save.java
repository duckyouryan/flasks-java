package flasks;

import javax.microedition.rms.RecordStore;
import flasks.core.Progress;
import flasks.core.SaveCodec;

/** Progress and settings stored in RMS. */
public class Save {
    private static final String STORE = "flasks";
    private final Progress progress;
    private boolean sound;
    private int lang;
    private int difficultyLevel = 2;
    private int animationSpeed = GameConfig.SPEED_DEFAULT;

    public Save() { progress = Progress.create(); load(); }
    public Progress progress() { return progress; }
    public int difficultyLevel() {
        if (difficultyLevel < 1 || difficultyLevel > 4) difficultyLevel = 2;
        return difficultyLevel;
    }
    public void setDifficultyLevel(int level) { difficultyLevel = level < 1 || level > 4 ? 2 : level; persistSettings(); }
    public int animationSpeed() {
        if (animationSpeed < GameConfig.SPEED_VERY_FAST || animationSpeed > GameConfig.SPEED_VERY_SLOW) animationSpeed = GameConfig.SPEED_DEFAULT;
        return animationSpeed;
    }
    public void setAnimationSpeed(int value) {
        animationSpeed = value < GameConfig.SPEED_VERY_FAST || value > GameConfig.SPEED_VERY_SLOW ? GameConfig.SPEED_DEFAULT : value;
        persistSettings();
    }
    public boolean sound() { return sound; }
    public void setSound(boolean value) { sound = value; persistSettings(); }
    public int lang() { return lang; }
    public void setLang(int value) { lang = value == 1 ? 1 : 0; persistSettings(); }

    public synchronized void rememberCurrent(flasks.core.LevelGenerator.Level level, int ordinal) {
        progress.setCurrent(level, ordinal);
        persistProgress();
    }

    public synchronized void persistCurrentState(int reserveCap, int undoCharges, int timerGrants,
                                    int[][] tubes, int[][] moves, int moveCount) {
        progress.setCurrentState(reserveCap, undoCharges, timerGrants, tubes, moves, moveCount);
        persistProgress();
    }

    public synchronized void completeCurrentLevel() {
        if (!progress.hasCurrent) return;
        if (progress.currentOrdinal >= progress.nextOrdinal) {
            progress.nextOrdinal = progress.currentOrdinal == Integer.MAX_VALUE
                ? Integer.MAX_VALUE : progress.currentOrdinal + 1;
        }
        progress.hasCurrent = false;
        progress.moveCount = 0;
        persistProgress();
    }

    public synchronized void clearCurrent() { progress.hasCurrent = false; progress.moveCount = 0; persistProgress(); }
    public synchronized void persistProgress() { writeRecord(1, Progress.encode(progress)); }
    public synchronized void persistSettings() { writeRecord(2, SaveCodec.encodeSettings(sound, lang, difficultyLevel, animationSpeed())); }

    public synchronized void resetProgress() {
        progress.nextOrdinal = 1;
        progress.hasCurrent = false;
        progress.moveCount = 0;
        persistProgress();
    }

    private void load() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(STORE, true);
            if (rs.getNumRecords() >= 1) {
                Progress decoded = Progress.decode(rs.getRecord(1));
                copyProgress(decoded);
            }
            if (rs.getNumRecords() >= 2) {
                int[] s = SaveCodec.decodeSettings(rs.getRecord(2));
                sound = s[1] == 1;
                lang = s[2];
                difficultyLevel = s[3];
                animationSpeed = s.length >= 5 ? s[4] : GameConfig.SPEED_DEFAULT;
            }
        } catch (Exception e) {
            // Continue with defaults if RMS is unavailable or corrupt.
        } finally { close(rs); }
    }

    private void copyProgress(Progress p) {
        progress.nextOrdinal = p.nextOrdinal;
        progress.hasCurrent = p.hasCurrent;
        progress.currentOrdinal = p.currentOrdinal;
        progress.currentDifficulty = p.currentDifficulty;
        progress.currentSeed = p.currentSeed;
        progress.currentRegular = p.currentRegular;
        progress.currentReserveCap = p.currentReserveCap;
        progress.currentUndoCharges = p.currentUndoCharges;
        progress.currentTimerUndoGrants = p.currentTimerUndoGrants;
        progress.moveCount = p.moveCount;
        Progress.copyTubes(p.initialTubes, p.currentRegular, progress.initialTubes);
        Progress.copyTubes(p.currentTubes, p.currentRegular + 1, progress.currentTubes);
        for (int i = 0; i < p.moveCount; i++) System.arraycopy(p.moves[i], 0, progress.moves[i], 0, 3);
    }

    private synchronized void writeRecord(int number, byte[] data) {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(STORE, true);
            int n = rs.getNumRecords();
            if (n >= number) rs.setRecord(number, data, 0, data.length);
            else {
                while (rs.getNumRecords() < number - 1) rs.addRecord(new byte[1], 0, 1);
                rs.addRecord(data, 0, data.length);
            }
        } catch (Exception e) {
            // Keep the in-memory state usable if RMS writes fail.
        } finally { close(rs); }
    }
    private static void close(RecordStore rs) {
        if (rs != null) try { rs.closeRecordStore(); } catch (Exception e) { }
    }
}
