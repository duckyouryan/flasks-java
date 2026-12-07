package flasks.core;

import java.util.Random;

/** Распределение сложности следующего уровня. */
public final class Difficulty {
    public static final int MIN_SETTING = 1;
    public static final int MAX_SETTING = 4;
    public static final double SIGMA = 1.2;
    private static final Random RANDOM = new Random(System.currentTimeMillis());

    private Difficulty() {}

    public static int clamp(int setting) {
        if (setting < MIN_SETTING) return MIN_SETTING;
        if (setting > MAX_SETTING) return MAX_SETTING;
        return setting;
    }

    public static int centre(int setting) {
        int c = 10 / clamp(setting);
        if (c < 1) c = 1;
        if (c > 10) c = 10;
        return c;
    }

    private static double expNeg(double x) {
        if (x <= 0) return 1;
        if (x > 40) return 0;
        double x2 = x * x;
        double den = 1 + x + x2 / 2 + x2 * x / 6
            + x2 * x2 / 24 + x2 * x2 * x / 120;
        return 1 / den;
    }

    public static double weight(int difficulty, int setting) {
        double z = (double) (difficulty - centre(setting)) / SIGMA;
        return expNeg(0.5 * z * z);
    }

    public static double probability(int difficulty, int setting) {
        double sum = 0;
        for (int d = 1; d <= 10; d++) sum += weight(d, setting);
        return weight(difficulty, setting) / sum;
    }

    public static int sample(int setting) {
        int[] cumulative = new int[11];
        int total = 0;
        for (int d = 1; d <= 10; d++) {
            total += (int) (probability(d, setting) * 1000000);
            cumulative[d] = total;
        }
        cumulative[10] = 1000000;
        int pick = RANDOM.nextInt(1000000);
        for (int d = 1; d <= 10; d++) {
            if (pick < cumulative[d]) return d;
        }
        return 10;
    }
}
