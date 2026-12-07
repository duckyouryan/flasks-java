package flasks.core;

/** Версионированные записи RMS: прогресс и настройки. */
public class SaveCodec {
    public static final int VERSION = 1;

    /** Запись 1: version, затем битсет пройденных уровней. */
    public static byte[] encodeProgress(boolean[] done) {
        int bytes = (done.length + 7) / 8;
        byte[] out = new byte[1 + bytes];
        out[0] = VERSION;
        for (int i = 0; i < done.length; i++) {
            if (done[i]) {
                out[1 + (i >> 3)] |= (byte) (1 << (i & 7));
            }
        }
        return out;
    }

    /** Короткий битсет допустим: недостающие биты считаются нулями. */
    public static boolean[] decodeProgress(byte[] data, int levels) {
        boolean[] out = new boolean[levels];
        if (data == null || data.length < 1 || (data[0] & 255) != VERSION) return out;
        for (int i = 0; i < levels; i++) {
            int p = 1 + (i >> 3);
            if (p < data.length) {
                out[i] = (data[p] & (1 << (i & 7))) != 0;
            }
        }
        return out;
    }

    /** Запись 2: version, sound, lang, difficultySetting, animationSpeed. */
    public static byte[] encodeSettings(boolean sound, int lang, int difficulty, int speed) {
        return new byte[] {
            VERSION, (byte) (sound ? 1 : 0), (byte) lang, (byte) difficulty, (byte) speed
        };
    }

    public static byte[] encodeSettings(boolean sound, int lang, int difficulty) {
        return encodeSettings(sound, lang, difficulty, 2);
    }

    /** Возвращает {version, sound, lang, difficulty, animationSpeed}. */
    public static int[] decodeSettings(byte[] data) {
        if (data == null || data.length < 3 || (data[0] & 255) != VERSION) {
            return new int[] { VERSION, 0, 0, 2, 2 };
        }
        int sound = data[1] == 1 ? 1 : 0;
        int lang = data[2] == 1 ? 1 : 0;
        int difficulty = data.length >= 4 ? data[3] & 255 : 2;
        int speed = data.length >= 5 ? data[4] & 255 : 2;
        return new int[] { VERSION, sound, lang, difficulty, speed };
    }
}
