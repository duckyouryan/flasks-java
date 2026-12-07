package flasks.core;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Кодек levels.bin версии 1 (generate_levels.md, раздел 5).
 * Читает заголовок и одну запись, не загружая весь файл в память.
 */
public class LevelsCodec {
    public static final String MAGIC = "WSLV";
    public static final int VERSION = 1;
    public static final int HEADER_SIZE = 9;

    public static class Header {
        public long count;
    }

    /** Цвета в tubes сдвинуты на 1: 0 зарезервировано под пустоту. */
    public static class Level {
        public int difficulty;
        public int flaskCount;
        public int colorCount;
        public int capacity;
        public int[] fill;
        public int[][] tubes;
    }

    public static Header readHeader(DataInputStream in) throws IOException {
        byte[] magic = new byte[4];
        in.readFully(magic);
        if (magic[0] != 'W' || magic[1] != 'S' || magic[2] != 'L' || magic[3] != 'V') {
            throw new IOException("levels.bin: неверный magic");
        }
        int version = in.readUnsignedByte();
        if (version != VERSION) {
            throw new IOException("levels.bin: неизвестная версия " + version);
        }
        Header h = new Header();
        h.count = ((long) in.readInt()) & 0xFFFFFFFFL;
        return h;
    }

    /** uint32 как long, без знака. */
    public static long readRecordSize(DataInputStream in) throws IOException {
        return ((long) in.readInt()) & 0xFFFFFFFFL;
    }

    /** Пропуск произвольного числа байт; один skip() может пропустить меньше. */
    public static void skipFully(InputStream in, long bytes) throws IOException {
        byte[] buf = new byte[128];
        long left = bytes;
        while (left > 0) {
            long skipped = in.skip(left);
            if (skipped > 0) {
                left -= skipped;
                continue;
            }
            int want = left < buf.length ? (int) left : buf.length;
            int got = in.read(buf, 0, want);
            if (got < 0) throw new IOException("levels.bin: неожиданный конец файла");
            left -= got;
        }
    }

    public static int bitsPerColor(int colorCount) {
        int bits = 1;
        while ((1 << bits) < colorCount && bits < 8) bits++;
        return bits;
    }

    /** Прочитать payload длиной recordSize (без четырёх байт самой длины). */
    public static Level readLevel(DataInputStream in, long recordSize) throws IOException {
        if (recordSize < 4) throw new IOException("levels.bin: короткая запись");
        long left = recordSize;
        Level lv = new Level();
        lv.difficulty = in.readUnsignedByte();
        lv.flaskCount = in.readUnsignedByte();
        lv.colorCount = in.readUnsignedByte();
        lv.capacity = in.readUnsignedByte();
        left -= 4;
        if (lv.difficulty < 1 || lv.difficulty > 10) {
            throw new IOException("levels.bin: сложность вне 1..10");
        }
        if (lv.flaskCount < 1 || lv.colorCount < 1 || lv.capacity < 1) {
            throw new IOException("levels.bin: нулевое метаполе записи");
        }
        if (left < lv.flaskCount) throw new IOException("levels.bin: нет fill_counts");

        lv.fill = new int[lv.flaskCount];
        int total = 0;
        for (int i = 0; i < lv.flaskCount; i++) {
            int n = in.readUnsignedByte();
            if (n > lv.capacity) throw new IOException("levels.bin: сегментов больше вместимости");
            lv.fill[i] = n;
            total += n;
        }
        left -= lv.flaskCount;

        int bits = bitsPerColor(lv.colorCount);
        long packed = ((long) total * bits + 7L) / 8L;
        if (packed > left) throw new IOException("levels.bin: обрезан битовый поток");

        lv.tubes = new int[lv.flaskCount][lv.capacity];
        int bitPos = 0;
        int cur = 0;
        for (int t = 0; t < lv.flaskCount; t++) {
            for (int s = 0; s < lv.fill[t]; s++) {
                int idx = 0;
                for (int b = 0; b < bits; b++) {
                    if ((bitPos & 7) == 0) cur = in.readUnsignedByte();
                    idx = (idx << 1) | ((cur >>> (7 - (bitPos & 7))) & 1);
                    bitPos++;
                }
                if (idx >= lv.colorCount) throw new IOException("levels.bin: индекс цвета вне диапазона");
                lv.tubes[t][s] = idx + 1;
            }
        }
        int used = bitPos & 7;
        if (used != 0) {
            int padMask = (1 << (8 - used)) - 1;
            if ((cur & padMask) != 0) throw new IOException("levels.bin: ненулевые padding-биты");
        }
        // Неизвестный хвост (>= v1) просто пропускаем.
        skipFully(in, left - packed);
        return lv;
    }

    /** Кодирование одной записи с заголовком — только для тестов. */
    public static byte[] encode(Level lv) {
        int bits = bitsPerColor(lv.colorCount);
        int total = 0;
        for (int i = 0; i < lv.flaskCount; i++) total += lv.fill[i];
        int packed = (total * bits + 7) / 8;
        int recordSize = 4 + lv.flaskCount + packed;
        byte[] out = new byte[HEADER_SIZE + 4 + recordSize];
        out[0] = 'W'; out[1] = 'S'; out[2] = 'L'; out[3] = 'V';
        out[4] = (byte) VERSION;
        out[5] = 0; out[6] = 0; out[7] = 0; out[8] = 1;
        int p = HEADER_SIZE;
        out[p++] = (byte) (recordSize >>> 24);
        out[p++] = (byte) (recordSize >>> 16);
        out[p++] = (byte) (recordSize >>> 8);
        out[p++] = (byte) recordSize;
        out[p++] = (byte) lv.difficulty;
        out[p++] = (byte) lv.flaskCount;
        out[p++] = (byte) lv.colorCount;
        out[p++] = (byte) lv.capacity;
        for (int i = 0; i < lv.flaskCount; i++) out[p++] = (byte) lv.fill[i];
        int bitPos = 0;
        int cur = 0;
        for (int t = 0; t < lv.flaskCount; t++) {
            for (int s = 0; s < lv.fill[t]; s++) {
                int idx = lv.tubes[t][s] - 1;
                for (int b = bits - 1; b >= 0; b--) {
                    cur = (cur << 1) | ((idx >>> b) & 1);
                    bitPos++;
                    if ((bitPos & 7) == 0) {
                        out[p++] = (byte) cur;
                        cur = 0;
                    }
                }
            }
        }
        if ((bitPos & 7) != 0) out[p++] = (byte) (cur << (8 - (bitPos & 7)));
        return out;
    }
}
