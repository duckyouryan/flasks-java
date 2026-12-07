import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

import flasks.core.Board;
import flasks.core.Difficulty;
import flasks.core.InputQueue;
import flasks.core.LevelGenerator;
import flasks.core.Progress;
import flasks.core.LevelsCodec;
import flasks.core.MoveLog;
import flasks.core.SaveCodec;
import flasks.core.Solver;
import flasks.core.Speed;

/** Хост-тесты чистой логики (task.md, раздел 13). */
public class HostTests {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("quick")) {
            testGeneratorQuick();
            testSolver();
            testProgress();
            testSpeed();
            testDifficulty();
        } else {
            testPourRules();
            testUndoSequence();
            testWin();
            testDeadlock();
            testSaveBitset();
            testLevelCodec();
            testInputQueue();
            testGenerator();
            testSolver();
            testProgress();
            testSpeed();
            testDifficulty();
        }
        System.out.println("Хост-тесты: прошло " + passed + ", упало " + failed);
        if (failed > 0) System.exit(1);
    }

    private static void check(boolean ok, String name) {
        if (ok) {
            passed++;
            System.out.println("OK   " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }

    private static void eq(int a, int b, String name) {
        check(a == b, name + " (" + a + " == " + b + ")");
    }

    private static Board board(int[][] data) {
        Board b = new Board();
        b.init(data.length, data);
        return b;
    }

    private static int[][] colors(Board b) {
        int[][] out = new int[Board.MAX_TUBES][Board.CAP];
        for (int t = 0; t < Board.MAX_TUBES; t++) {
            for (int i = 0; i < Board.CAP; i++) {
                out[t][i] = b.colorAt(t, i);
            }
        }
        return out;
    }

    private static boolean same(int[][] a, int[][] b) {
        for (int t = 0; t < a.length; t++) {
            for (int i = 0; i < a[t].length; i++) {
                if (a[t][i] != b[t][i]) return false;
            }
        }
        return true;
    }

    private static void testPourRules() {
        try {
            new Board().init(9, new int[9][4]);
            check(false, "board rejects more than eight regular tubes");
        } catch (IllegalArgumentException e) {
            check(true, "board rejects more than eight regular tubes");
        }
        try {
            int[][] invalid = new int[][] { { 1, 0, 2, 0 } };
            new Board().init(1, invalid);
            check(false, "board rejects holes in a tube");
        } catch (IllegalArgumentException e) {
            check(true, "board rejects holes in a tube");
        }
        int[][] data = new int[4][4];
        data[0] = new int[] { 1, 1, 2, 2 };
        data[1] = new int[] { 2, 2, 1, 1 };
        data[2] = new int[] { 0, 0, 0, 0 };
        data[3] = new int[] { 3, 3, 3, 3 };
        Board b = board(data);
        check(!b.canPour(0, 1), "разные верхние цвета");
        check(!b.canPour(0, 0), "источник == приёмник");
        check(!b.canPour(0, 3), "приёмник завершён");
        check(!b.canPour(3, 2), "источник завершён");
        check(!b.canPour(2, 0), "пустой источник");
        check(!b.canPour(0, 4), "резерв cap=0 закрыт");
        eq(b.pour(0, 2), 2, "перелив в пустую: размер блока");
        eq(b.count(0), 2, "источник после перелива");
        eq(b.count(2), 2, "приёмник после перелива");
        check(b.topColor(2) == 2, "цвет в приёмнике");

        b.setReserveCap(2);
        check(b.canPour(0, 4), "резерв cap=2 открыт");
        eq(b.pour(0, 4), 2, "перелив в резерв: весь верхний блок");

        int[][] p = new int[4][4];
        p[0] = new int[] { 1, 2, 2, 2 };
        p[1] = new int[] { 2, 2, 2, 0 };
        p[2] = new int[] { 0, 0, 0, 0 };
        p[3] = new int[] { 0, 0, 0, 0 };
        Board partial = board(p);
        eq(partial.pour(0, 1), 1, "перелив ограничен свободным местом");
        eq(partial.count(0), 3, "источник после частичного перелива");
        eq(partial.count(1), 4, "приёмник заполнен");

        int[][] f = new int[3][4];
        f[0] = new int[] { 1, 1, 2, 2 };
        f[1] = new int[] { 0, 0, 0, 0 };
        f[2] = new int[] { 0, 0, 0, 0 };
        Board full = board(f);
        eq(full.pour(0, 1), 2, "весь верхний блок в пустую");
    }

    private static void testUndoSequence() {
        int[][] data = new int[5][4];
        data[0] = new int[] { 1, 2, 1, 2 };
        data[1] = new int[] { 2, 1, 2, 1 };
        data[2] = new int[] { 1, 2, 2, 1 };
        data[3] = new int[] { 0, 0, 0, 0 };
        data[4] = new int[] { 0, 0, 0, 0 };
        Board b = board(data);
        Board copy = board(data);
        int[][] initial = colors(b);
        MoveLog log = new MoveLog();
        int[][] moves = { { 0, 3 }, { 1, 4 }, { 2, 3 } };
        int m = 0;
        for (int i = 0; i < moves.length; i++) {
            int s = moves[i][0];
            int d = moves[i][1];
            int amount = b.pour(s, d);
            if (amount > 0) {
                log.push(s, d, amount);
                m++;
            }
        }
        check(m > 0, "серия ходов выполнена");
        check(!same(colors(b), initial), "состояние изменилось после ходов");
        int undone = 0;
        int[] move;
        while ((move = log.pop()) != null) {
            b.undoPour(move[0], move[1], move[2]);
            undone++;
        }
        eq(undone, m, "все ходы отменены");
        check(same(colors(b), initial), "откат вернул исходное состояние");
        check(copy.equalTo(b), "equalTo после полного отката");
    }

    private static void testWin() {
        int[][] won = new int[4][4];
        won[0] = new int[] { 1, 1, 1, 1 };
        won[1] = new int[] { 2, 2, 2, 2 };
        won[2] = new int[] { 0, 0, 0, 0 };
        won[3] = new int[] { 0, 0, 0, 0 };
        Board b = board(won);
        check(b.isWon(), "победа: все непустые колбы завершены");

        int[][] partial = new int[4][4];
        partial[0] = new int[] { 1, 1, 2, 2 };
        partial[1] = new int[] { 2, 2, 1, 1 };
        partial[2] = new int[] { 0, 0, 0, 0 };
        partial[3] = new int[] { 0, 0, 0, 0 };
        Board r = board(partial);
        r.setReserveCap(2);
        r.pour(0, 4);
        check(!r.isWon(), "резерв cap<4 с сегментами блокирует победу");

        int[][] notWon = new int[3][4];
        notWon[0] = new int[] { 1, 2, 1, 2 };
        notWon[1] = new int[] { 2, 1, 2, 1 };
        notWon[2] = new int[] { 0, 0, 0, 0 };
        check(!board(notWon).isWon(), "незавершённая колба — не победа");
    }

    private static void testDeadlock() {
        int[][] data = new int[4][4];
        data[0] = new int[] { 1, 2, 1, 2 };
        data[1] = new int[] { 2, 1, 2, 1 };
        data[2] = new int[] { 1, 2, 1, 2 };
        data[3] = new int[] { 2, 1, 2, 1 };
        Board b = board(data);
        check(!b.hasAnyMove(), "тупик: все колбы полны, верхи разные");
        check(!b.isWon(), "тупик — не победа");
        b.setReserveCap(2);
        check(b.hasAnyMove(), "резерв cap=2 даёт ход");
    }

    private static void testSaveBitset() {
        boolean[] done = new boolean[200];
        for (int i = 0; i < 200; i += 3) done[i] = true;
        byte[] enc = SaveCodec.encodeProgress(done);
        boolean[] dec = SaveCodec.decodeProgress(enc, 200);
        boolean ok = true;
        for (int i = 0; i < 200; i++) {
            if (done[i] != dec[i]) ok = false;
        }
        check(ok, "битсет прогресса: round-trip");
        byte[] shortData = new byte[] { 1, 1 };
        boolean[] ext = SaveCodec.decodeProgress(shortData, 200);
        check(ext[0] && !ext[199], "короткий битсет расширяется нулями");
        int[] s = SaveCodec.decodeSettings(SaveCodec.encodeSettings(true, 1, 2, 4));
        eq(s[1], 1, "настройка звука");
        eq(s[2], 1, "настройка языка");
        eq(s[3], 2, "настройка сложности");
        eq(s[4], 4, "настройка скорости анимации");
        int[] old = SaveCodec.decodeSettings(new byte[] { 1, 1, 0, 3 });
        eq(old[4], 2, "старая запись настроек: скорость по умолчанию");
    }

    private static LevelsCodec.Level sample() {
        LevelsCodec.Level lv = new LevelsCodec.Level();
        lv.difficulty = 4;
        lv.flaskCount = 4;
        lv.colorCount = 3;
        lv.capacity = 2;
        lv.fill = new int[] { 2, 2, 2, 0 };
        lv.tubes = new int[4][2];
        lv.tubes[0] = new int[] { 1, 2 };
        lv.tubes[1] = new int[] { 2, 3 };
        lv.tubes[2] = new int[] { 3, 1 };
        lv.tubes[3] = new int[] { 0, 0 };
        return lv;
    }

    private static LevelsCodec.Level readOne(byte[] data) throws Exception {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        LevelsCodec.readHeader(in);
        return LevelsCodec.readLevel(in, LevelsCodec.readRecordSize(in));
    }

    private static void testLevelCodec() {
        eq(LevelsCodec.bitsPerColor(1), 1, "ширина 1 цвета");
        eq(LevelsCodec.bitsPerColor(2), 1, "ширина 2 цветов");
        eq(LevelsCodec.bitsPerColor(3), 2, "ширина 3 цветов");
        eq(LevelsCodec.bitsPerColor(5), 3, "ширина 5 цветов");
        eq(LevelsCodec.bitsPerColor(9), 4, "ширина 9 цветов");

        LevelsCodec.Level set = sample();
        byte[] enc = LevelsCodec.encode(set);
        eq(enc.length, 9 + 4 + 10, "размер файла с одной записью v1");
        check(enc[0] == 'W' && enc[1] == 'S' && enc[2] == 'L' && enc[3] == 'V', "magic WSLV");
        eq(enc[4], 1, "версия формата");
        try {
            LevelsCodec.Level dec = readOne(enc);
            eq(dec.difficulty, 4, "сложность записи");
            eq(dec.flaskCount, 4, "число колб");
            eq(dec.colorCount, 3, "число цветов");
            eq(dec.capacity, 2, "вместимость");
            check(sameTube(dec.tubes[0], set.tubes[0]), "round-trip колбы 1");
            check(sameTube(dec.tubes[2], set.tubes[2]), "round-trip колбы 3");
        } catch (Exception e) {
            check(false, "round-trip записи: " + e);
        }

        // Две записи: пропуск первой без декодирования.
        int one = enc.length - 9;
        byte[] two = new byte[9 + 2 * one];
        System.arraycopy(enc, 0, two, 0, 9);
        two[8] = 2;
        System.arraycopy(enc, 9, two, 9, one);
        System.arraycopy(enc, 9, two, 9 + one, one);
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(two));
            LevelsCodec.Header h = LevelsCodec.readHeader(in);
            eq((int) h.count, 2, "число записей в заголовке");
            LevelsCodec.skipFully(in, LevelsCodec.readRecordSize(in));
            LevelsCodec.Level second = LevelsCodec.readLevel(in, LevelsCodec.readRecordSize(in));
            eq(second.difficulty, 4, "чтение второй записи после пропуска");
        } catch (Exception e) {
            check(false, "пропуск записи: " + e.getMessage());
        }

        LevelsCodec.Level threeBit = new LevelsCodec.Level();
        threeBit.difficulty = 8;
        threeBit.flaskCount = 3;
        threeBit.colorCount = 5;
        threeBit.capacity = 4;
        threeBit.fill = new int[] { 4, 4, 2 };
        threeBit.tubes = new int[][] {
            { 1, 5, 2, 4 }, { 3, 1, 5, 2 }, { 4, 3, 0, 0 }
        };
        try {
            LevelsCodec.Level decoded = readOne(LevelsCodec.encode(threeBit));
            boolean ok = true;
            for (int t = 0; t < threeBit.flaskCount; t++) {
                for (int i = 0; i < threeBit.fill[t]; i++) {
                    if (decoded.tubes[t][i] != threeBit.tubes[t][i]) ok = false;
                }
            }
            check(ok, "3-bit colors crossing byte boundaries round-trip");
        } catch (Exception e) {
            check(false, "3-bit colors round-trip: " + e);
        }

        byte[] badPad = enc.clone();
        badPad[badPad.length - 1] = (byte) 0x8F;
        expectFailure(badPad, "ненулевые padding-биты отклоняются");
        byte[] badMagic = enc.clone();
        badMagic[0] = 'X';
        expectFailure(badMagic, "неверный magic отклоняется");
        byte[] badVersion = enc.clone();
        badVersion[4] = 2;
        expectFailure(badVersion, "неизвестная версия отклоняется");
        byte[] badColor = enc.clone();
        badColor[9 + 4 + 4 + 2] = (byte) 0xC0;
        expectFailure(badColor, "индекс цвета вне диапазона отклоняется");
    }

    private static void expectFailure(byte[] data, String name) {
        try {
            readOne(data);
            check(false, name);
        } catch (IOException e) {
            check(true, name);
        } catch (Exception e) {
            check(false, name + " (неожиданное исключение)");
        }
    }

    private static boolean sameTube(int[] a, int[] b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) return false;
        }
        return true;
    }

    private static void testInputQueue() {
        InputQueue q = new InputQueue();
        eq(q.size(), 0, "очередь пуста");
        q.push(1);
        q.push(2);
        q.push(3);
        eq(q.size(), 3, "размер очереди");
        eq(q.pop(), 1, "FIFO 1");
        eq(q.pop(), 2, "FIFO 2");
        eq(q.pop(), 3, "FIFO 3");
        for (int i = 1; i <= 20; i++) q.push(i);
        eq(q.size(), InputQueue.MAX, "переполнение отбрасывает новые");
        eq(q.pop(), 1, "первый после переполнения");
        q.clear();
        eq(q.size(), 0, "clear");
    }

    private static void testGeneratorQuick() {
        runGeneratorTests(new int[] { 1, 4, 7, 10 });
    }

    private static void testGenerator() {
        int[] all = new int[10];
        for (int i = 0; i < 10; i++) all[i] = i + 1;
        runGeneratorTests(all);
    }

    private static void runGeneratorTests(int[] difficulties) {
        check(LevelGenerator.mix(0) == 0xE220A8397B1DCDAFL, "SplitMix64 reference");
        final LevelGenerator.Level[] generated = new LevelGenerator.Level[11];
        Thread[] workers = new Thread[difficulties.length];
        for (int i = 0; i < difficulties.length; i++) {
            final int d = difficulties[i];
            workers[i] = new Thread(new Runnable() {
                public void run() {
                    generated[d] = LevelGenerator.generate(LevelGenerator.seed(0, d), d);
                }
            }, "gen-d" + d);
            workers[i].start();
        }
        for (int i = 0; i < workers.length; i++) {
            try {
                workers[i].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        for (int i = 0; i < difficulties.length; i++) {
            int d = difficulties[i];
            LevelGenerator.Level a = generated[d];
            check(a != null, "generated difficulty " + d);
            if (a == null) continue;
            LevelGenerator.Level b = LevelGenerator.generate(LevelGenerator.seed(0, d), d);
            check(b != null && same(a.tubes, b.tubes), "deterministic difficulty " + d);
            int empty = 0;
            for (int t = 0; t < a.regular; t++) {
                boolean used = false;
                for (int j = 0; j < Board.CAP; j++) if (a.tubes[t][j] != 0) used = true;
                if (!used) empty++;
            }
            check(a.regular >= (d <= 5 ? 5 : 4) && a.regular <= Board.REGULAR_TUBES, "minimum/maximum tube count for difficulty " + d);
            eq(empty, d <= 5 ? 2 : 1, "empty tube count for difficulty " + d);
            Board gb = new Board();
            gb.init(a.regular, a.tubes);
            eq(gb.reserveIndex(), a.regular, "reserve follows regular tube count for difficulty " + d);
        }
    }

    private static void testSolver() {
        int[][] data = new int[3][4];
        data[0] = new int[] { 1, 1, 1, 0 };
        data[1] = new int[] { 1, 0, 0, 0 };
        Board b = board(data);
        eq(Solver.solve(b, 20000), 1, "solver finds first winning move");
    }

    private static void testProgress() {
        Progress p = Progress.create();
        p.nextOrdinal = 42;
        LevelGenerator.Level level = LevelGenerator.generate(LevelGenerator.seed(41, 7), 7, 3);
        check(level != null, "progress fixture generated");
        if (level == null) return;
        p.setCurrent(level, 41);
        int[][] state = new int[Board.MAX_TUBES][Board.CAP];
        for (int t = 0; t < level.regular; t++) System.arraycopy(level.tubes[t], 0, state[t], 0, Board.CAP);
        state[level.regular][0] = 2;
        state[level.regular][1] = 2;
        int[][] moves = new int[][] { { 0, 1, 2 }, { 2, 3, 1 } };
        p.setCurrentState(2, 1, 1, state, moves, moves.length);
        Progress decoded = Progress.decode(Progress.encode(p));
        eq(decoded.nextOrdinal, 42, "next ordinal roundtrip");
        check(decoded.hasCurrent && decoded.currentOrdinal == 41, "current ordinal roundtrip");
        eq(decoded.currentReserveCap, 2, "reserve capacity roundtrip");
        eq(decoded.currentUndoCharges, 1, "undo charges roundtrip");
        eq(decoded.currentTimerUndoGrants, 1, "timer grants roundtrip");
        eq(decoded.moveCount, 2, "move log count roundtrip");
        check(decoded.moves[1][0] == 2 && decoded.moves[1][2] == 1, "move log data roundtrip");
        check(same(decoded.initialTubes, p.initialTubes), "initial board roundtrip");
        check(same(decoded.currentTubes, p.currentTubes), "current board and reserve roundtrip");
        LevelGenerator.Level restored = Progress.toLevel(decoded);
        Board restoredBoard = new Board();
        restoredBoard.init(restored.regular, restored.tubes);
        restoredBoard.setReserveState(restored.reserveCap, restored.reserveColors);
        check(restoredBoard.cap(restored.regular) == 2 && restoredBoard.count(restored.regular) == 2,
                "restored level retains reserve contents and capacity");
        eq(restored.moves.length, 2, "restored level retains undo journal");
        check(!Progress.decode(new byte[] { 3, 0, 0 }).hasCurrent, "truncated progress rejected");
        byte[] old = new byte[2 + 80 + 1 + 2 + 8 + 1 + 1 + 8 * Board.CAP + 1];
        old[0] = 2;
        int op = 2 + 80;
        old[op++] = 1;
        old[op++] = 0;
        old[op++] = 6;
        old[op + 7] = 77; op += 8;
        old[op++] = 8;
        old[op++] = 0;
        old[op++] = 1; old[op++] = 2; old[op++] = 1; old[op++] = 2;
        op += (8 - 1) * Board.CAP;
        old[op] = 0;
        Progress migrated = Progress.decode(old);
        check(migrated.hasCurrent && migrated.currentOrdinal == 1 && migrated.currentDifficulty == 6,
                "v2 non-tutorial current level migrates");
        check(migrated.initialTubes[0][0] == 1 && migrated.initialTubes[0][3] == 2,
                "v2 current board retained during migration");
    }

    private static void testSpeed() {
        eq(Speed.scale(Speed.VERY_FAST), 250, "скорость ×0.25");
        eq(Speed.scale(Speed.FAST), 500, "скорость ×0.5");
        eq(Speed.scale(Speed.STANDARD), 1000, "скорость ×1");
        eq(Speed.scale(Speed.SLOW), 2000, "скорость ×2");
        eq(Speed.scale(Speed.VERY_SLOW), 4000, "скорость ×4");
        eq(Speed.scale(-1), 1000, "некорректная скорость → ×1");
        eq(Speed.scale(99), 1000, "некорректная скорость → ×1");
    }

    private static void testDifficulty() {
        for (int setting = 1; setting <= 4; setting++) {
            for (int d = 1; d <= 10; d++) {
                LevelGenerator.Level level = LevelGenerator.generate(LevelGenerator.seed(setting * 100 + d, d), d, setting);
                check(level != null, "generator setting " + setting + " internal difficulty " + d);
                if (level != null) {
                    int empty = 0;
                    for (int t = 0; t < level.regular; t++) {
                        boolean occupied = false;
                        for (int j = 0; j < Board.CAP; j++) if (level.tubes[t][j] != 0) occupied = true;
                        if (!occupied) empty++;
                    }
                    eq(empty, d <= 5 ? 2 : 1, "empty count follows internal difficulty " + d);
                    check(level.regular - empty >= setting + 1, "minimum colors follows setting " + setting);
                    check(level.regular >= setting + 1 + empty && level.regular <= 8,
                            "regular tube range follows setting and internal difficulty");
                    check(level.counter == LevelGenerator.seed(setting * 100 + d, d), "seed retained in generated level");
                }
            }
        }
        double sum = 0;
        for (int d = 1; d <= 10; d++) sum += Difficulty.probability(d, 3);
        check(sum > 0.999 && sum < 1.001, "difficulty distribution sums to 1");
        for (int i = 0; i < 20; i++) {
            int d = Difficulty.sample(2);
            check(d >= 1 && d <= 10, "sampled difficulty in range");
        }
    }
}
