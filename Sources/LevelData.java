package flasks;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import flasks.core.LevelsCodec;

/**
 * Потоковый доступ к levels.bin версии 1: в памяти только заголовок и текущий уровень.
 */
public class LevelData {
    private long countLong;
    private String error;

    public LevelData() {
        InputStream in = null;
        try {
            in = open();
            LevelsCodec.Header h = LevelsCodec.readHeader(new DataInputStream(in));
            countLong = h.count;
        } catch (Exception e) {
            error = message(e);
            countLong = 0;
        } finally {
            close(in);
        }
    }

    private InputStream open() throws IOException {
        InputStream in = getClass().getResourceAsStream("/levels.bin");
        if (in == null) throw new IOException("ресурс levels.bin не найден");
        return in;
    }

    private static String message(Exception e) {
        return e.getMessage() == null ? "неизвестная ошибка levels.bin" : e.getMessage();
    }

    private static void close(InputStream in) {
        if (in == null) return;
        try {
            in.close();
        } catch (IOException e) {
            // ignored
        }
    }

    public boolean valid() {
        return error == null;
    }

    public String error() {
        return error;
    }

    public long countLong() {
        return countLong;
    }

    /** Для UI: 65535 уровней помещаются в int без ошибок. */
    public int count() {
        if (countLong > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        return (int) countLong;
    }

    /** Прочитать один уровень; неверные записи пропускаются по record_size. */
    public LevelsCodec.Level load(int index) {
        if (index < 0 || countLong <= 0 || index >= countLong) return null;
        InputStream in = null;
        try {
            in = open();
            DataInputStream din = new DataInputStream(in);
            LevelsCodec.readHeader(din);
            for (int i = 0; i < index; i++) {
                LevelsCodec.skipFully(din, LevelsCodec.readRecordSize(din));
            }
            long size = LevelsCodec.readRecordSize(din);
            return LevelsCodec.readLevel(din, size);
        } catch (Exception e) {
            error = message(e);
            return null;
        } finally {
            close(in);
        }
    }
}
