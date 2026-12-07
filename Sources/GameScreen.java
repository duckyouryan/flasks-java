package flasks;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import flasks.core.Board;
import flasks.core.InputQueue;
import flasks.core.LevelGenerator;
import flasks.core.MoveLog;

/** Игровой экран: ввод через очередь, анимации, поп-апы, таймеры. */
public class GameScreen extends Screen {
    private static final int[] PAUSE_ITEMS = {
        Strings.CONTINUE, Strings.RESTART, Strings.PAUSE_HELP,
        Strings.PAUSE_LIST, Strings.PAUSE_EXIT
    };
    private static final String[] KEY_LABELS = {
        "1", "2", "3", "4", "5", "6", "7", "8", "9"
    };

    private static final int LABEL_GAP = 3;

    private final int[][] renderColors = new int[Board.MAX_TUBES][4];
    private String chargesText = "3";
    private int cachedCharges = -1;
    private String levelTitle;
    private String[] pauseLabels;
    private Draw.Geo geo;
    private int layW = -1;
    private int layH = -1;
    private int laySlots = -1;
    private int gridTop;
    private int rowPitch;
    private int labelH;

    private final int difficulty;
    private final int ordinal;
    private final int[][] initialTubes;
    private final Board board = new Board();
    private final MoveLog log = new MoveLog();
    private final InputQueue queue = new InputQueue();

    private int selected = -1;
    private int undoCharges = GameConfig.UNDO_PER_LEVEL;
    private int timerUndoGrants = 0;
    private int pendingTimer = -1;

    private long blinkUntil = -1;
    private int blinkTube = -1;

    private long animStart = -1;
    private int animDuration;
    private int animSrc;
    private int animDst;
    private int animAmount;
    private int[] animColors;

    private Popup popup;
    private long winAt = -1;
    private boolean pauseOpen;
    private int pauseSel;
    private boolean paused;

    public GameScreen(App app, LevelGenerator.Level level) {
        super(app);
        this.difficulty = level.difficulty;
        this.ordinal = level.ordinal;
        this.initialTubes = new int[level.regular][Board.CAP];
        int[][] initial = level.initialTubes == null ? level.tubes : level.initialTubes;
        for (int t = 0; t < level.regular; t++) System.arraycopy(initial[t], 0, this.initialTubes[t], 0, Board.CAP);
        this.undoCharges = level.undoCharges;
        this.timerUndoGrants = level.timerUndoGrants;
        loadLevel(level);
        board.setReserveState(level.reserveCap, level.reserveColors);
        log.restore(level.moves);
        if (board.isWon()) winAt = app.now() + GameConfig.WIN_DELAY_MS;
        else if (!board.hasAnyMove()) showDeadlock();
    }

    private void loadLevel(LevelGenerator.Level level) {
        if (level == null || level.regular < 2 || level.regular > Board.REGULAR_TUBES
                || level.tubes == null || level.tubes.length < level.regular) {
            int[][] dummy = new int[3][4];
            dummy[0] = new int[] { 1, 2, 1, 2 };
            dummy[1] = new int[] { 2, 1, 2, 1 };
            dummy[2] = new int[] { 0, 0, 0, 0 };
            board.init(3, dummy);
            popup = new Popup(Popup.INFO, Strings.get(Strings.ERROR_LEVELS,
                    app.save().lang()), "generate failed", null,
                    Strings.get(Strings.BACK, app.save().lang()), -1, app.now());
            return;
        }
        board.init(level.regular, level.tubes);
        levelTitle = Strings.get(Strings.LEVEL, app.save().lang()) + " " + ordinal;
    }

    private int reserve() {
        return board.reserveIndex();
    }

    public synchronized void tick(long now) {
        if (popup != null) {
            if (popup.type == Popup.TIMER && popup.remaining(now) == 0) {
                int kind = pendingTimer;
                long end = popup.endTime;
                popup = null;
                pendingTimer = -1;
                applyTimer(kind, end);
            }
            return;
        }
        if (winAt > 0 && now >= winAt) {
            winAt = -1;
            showWin();
            return;
        }
        if (animStart >= 0) {
            if (now - animStart >= animDuration) animStart = -1;
            return;
        }
        int code = queue.pop();
        if (code != 0) process(code, now);
    }

    private void applyTimer(int kind, long endTime) {
        if (kind == 0) {
            if (timerUndoGrants < 255) timerUndoGrants++;
            undoCharges++;
            doUndo(app.now());
        } else if (kind == 1) {
            int r = reserve();
            board.setReserveCap(board.cap(r) + 1);
            persistState();
        }
        queue.clear();
    }

    private void process(int code, long now) {
        if (code == GameConfig.IN_UNDO) {
            interruptBlink(-1);
            doUndo(now);
            return;
        }
        if (code == GameConfig.IN_RESERVE) {
            doReserve(now);
            return;
        }
        int tube;
        if (code == GameConfig.KEY_9) tube = reserve();
        else if (code >= GameConfig.KEY_1 && code <= GameConfig.KEY_8) tube = code - GameConfig.KEY_1;
        else return;

        if (tube < 0 || tube >= Board.MAX_TUBES) return;
        if (tube != reserve() && tube >= board.regularCount()) return;
        if (tube == reserve() && board.cap(tube) == 0) return;
        interruptBlink(tube);

        if (selected < 0) {
            if (board.complete(tube)) return;
            selected = tube;
            return;
        }
        if (selected == tube) {
            selected = -1;
            return;
        }
        int src = selected;
        int amount = board.pour(src, tube);
        if (amount > 0) {
            animColors = new int[amount];
            for (int i = 0; i < amount; i++) {
                animColors[i] = board.colorAt(tube, board.count(tube) - amount + i);
            }
            animSrc = src;
            animDst = tube;
            animAmount = amount;
            animDuration = (GameConfig.POUR_BASE_MS + GameConfig.POUR_PER_SEGMENT_MS * amount)
                * GameConfig.speedScale(app.save().animationSpeed()) / 1000;
            if (animDuration < 1) animDuration = 1;
            animStart = now;
            log.push(src, tube, amount);
            selected = -1;
            interruptBlink(src);
            persistState();
            Sound.pour(app.save().sound());
            if (board.isWon()) {
                winAt = now + GameConfig.WIN_DELAY_MS;
                queue.clear();
            } else if (!board.hasAnyMove()) {
                showDeadlock();
            }
        } else {
            blinkTube = src;
            blinkUntil = now + blinkMs();
            Sound.error(app.save().sound());
            queue.clear();
        }
    }

    private void doUndo(long now) {
        if (log.size() == 0) return;
        if (undoCharges <= 0) {
            int n = timerUndoGrants + 1;
            pendingTimer = 0;
            popup = new Popup(Popup.TIMER,
                    Strings.get(Strings.UNDO_TITLE, app.save().lang()),
                    Strings.get(Strings.UNDO_TEXT, app.save().lang()),
                    null, Strings.get(Strings.CANCEL, app.save().lang()),
                    GameConfig.TIMER_BASE_SEC * 1000L * n, now);
            queue.clear();
            return;
        }
        int[] m = log.pop();
        winAt = -1;
        board.undoPour(m[0], m[1], m[2]);
        undoCharges--;
        selected = -1;
        interruptBlink(m[0]);
        interruptBlink(m[1]);
        animStart = -1;
        persistState();
        if (!board.hasAnyMove() && !board.isWon()) showDeadlock();
    }

    private void doReserve(long now) {
        int r = reserve();
        if (board.cap(r) >= GameConfig.RESERVE_MAX_CAP) return;
        int n = board.cap(r) + 1;
        pendingTimer = 1;
        popup = new Popup(Popup.TIMER,
                Strings.get(Strings.RESERVE_TITLE, app.save().lang()),
                Strings.get(Strings.RESERVE_TEXT, app.save().lang()),
                null, Strings.get(Strings.CANCEL, app.save().lang()),
                GameConfig.TIMER_BASE_SEC * 1000L * n, now);
        queue.clear();
    }

    private int blinkMs() {
        int ms = GameConfig.BLINK_MS * GameConfig.speedScale(app.save().animationSpeed()) / 1000;
        return ms < 1 ? 1 : ms;
    }

    private void interruptBlink(int tube) {
        if (tube < 0 || blinkTube == tube) blinkUntil = -1;
    }

    private void showDeadlock() {
        String text = Strings.get(board.cap(reserve()) >= GameConfig.RESERVE_MAX_CAP
                ? Strings.DEAD_TEXT_FULL : Strings.DEAD_TEXT, app.save().lang());
        pendingTimer = -1;
        popup = new Popup(Popup.DEAD, Strings.get(Strings.DEAD_TITLE, app.save().lang()),
                text, Strings.get(Strings.RESTART, app.save().lang()),
                Strings.get(Strings.CLOSE, app.save().lang()), -1, app.now());
        queue.clear();
    }

    private void showWin() {
        app.save().completeCurrentLevel();
        Sound.win(app.save().sound());
        pendingTimer = -1;
        popup = new Popup(Popup.WIN, Strings.get(Strings.WIN, app.save().lang()),
                levelTitle, Strings.get(Strings.NEXT, app.save().lang()),
                Strings.get(Strings.LIST, app.save().lang()), -1, app.now());
        queue.clear();
    }

    private void restart() {
        log.clear();
        queue.clear();
        selected = -1;
        undoCharges = GameConfig.UNDO_PER_LEVEL;
        timerUndoGrants = 0;
        blinkUntil = -1;
        blinkTube = -1;
        animStart = -1;
        winAt = -1;
        popup = null;
        pendingTimer = -1;
        pauseOpen = false;
        board.init(initialTubes.length, initialTubes);
        persistState();
    }

    private void persistState() {
        int[][] snapshot = new int[Board.MAX_TUBES][Board.CAP];
        board.copyTo(snapshot);
        int[][] moves = log.snapshot();
        app.save().persistCurrentState(board.cap(reserve()), undoCharges,
                timerUndoGrants, snapshot, moves, moves.length);
    }

    public synchronized void key(int code) {
        if (pauseOpen) {
            pauseKey(code);
            return;
        }
        if (popup != null) {
            if (popup.type == Popup.WIN) {
                if ((code == GameConfig.KEY_LEFT_SOFT || code == GameConfig.KEY_FIRE
                        || code == '5') && popup.left != null) {
                    app.openNextLevel();
                } else if (code == GameConfig.KEY_RIGHT_SOFT) {
                    app.setScreen(new MenuScreen(app));
                }
            } else if (popup.type == Popup.DEAD) {
                if (code == GameConfig.KEY_LEFT_SOFT) restart();
                else if (code == GameConfig.KEY_RIGHT_SOFT) popup = null;
            } else if (popup.type == Popup.TIMER) {
                if (code == GameConfig.KEY_RIGHT_SOFT) { popup = null; pendingTimer = -1; queue.clear(); }
            } else {
                if (code == GameConfig.KEY_LEFT_SOFT || code == GameConfig.KEY_RIGHT_SOFT
                        || code == GameConfig.KEY_FIRE || code == '5') {
                    app.setScreen(new MenuScreen(app));
                }
            }
            return;
        }
        if (code == GameConfig.KEY_RIGHT_SOFT) {
            queue.clear();
            animStart = -1;
            pauseOpen = true;
            pauseSel = 0;
            return;
        }
        if (code == GameConfig.KEY_STAR || code == GameConfig.KEY_LEFT_SOFT) {
            queue.push(GameConfig.IN_UNDO);
        } else if (code == GameConfig.KEY_POUND) {
            queue.push(GameConfig.IN_RESERVE);
        } else if (code == GameConfig.KEY_0) {
            // Подсказка отложена (task.md 6.9).
        } else if (code >= GameConfig.KEY_1 && code <= GameConfig.KEY_9) {
            queue.push(code);
        }
    }

    public synchronized void keyRepeated(int code) {
        // На игровом экране повторы игнорируются.
    }

    private void pauseKey(int code) {
        if (code == GameConfig.KEY_UP || code == '2') {
            pauseSel = (pauseSel + PAUSE_ITEMS.length - 1) % PAUSE_ITEMS.length;
        } else if (code == GameConfig.KEY_DOWN || code == '8') {
            pauseSel = (pauseSel + 1) % PAUSE_ITEMS.length;
        } else if (code == GameConfig.KEY_LEFT_SOFT || code == GameConfig.KEY_FIRE || code == '5') {
            switch (pauseSel) {
                case 0:
                    pauseOpen = false;
                    break;
                case 1:
                    restart();
                    break;
                case 2:
                    app.setScreen(new HelpScreen(app, this));
                    break;
                case 3:
                    app.setScreen(new MenuScreen(app));
                    break;
                default:
                    app.exit();
                    break;
            }
        } else if (code == GameConfig.KEY_RIGHT_SOFT) {
            pauseOpen = false;
        }
    }

    public synchronized void setPaused(boolean value) {
        paused = value;
        if (popup != null) {
            if (value) popup.pause(app.now());
            else popup.resume(app.now());
        }
    }

    private void layout(int w, int h, int slots) {
        if (w == layW && h == layH && slots == laySlots) return;
        layW = w;
        layH = h;
        laySlots = slots;
        labelH = Draw.small().getHeight();
        int top = Draw.titleHeight();
        int areaH = h - top - Draw.barHeight();
        int rows = (slots + 2) / 3;
        int availFlask = areaH / rows - labelH - LABEL_GAP - 6;
        int seg = (availFlask - 5) / 4;
        if (seg > 22) seg = 22;
        if (seg < 8) seg = 8;
        geo = new Draw.Geo(seg);
        int cell = labelH + LABEL_GAP + geo.oh;
        int gap = (areaH - rows * cell) / (rows + 1);
        if (gap > 24) gap = 24;
        if (gap < 2) gap = 2;
        int block = rows * cell + (rows - 1) * gap;
        gridTop = top + (areaH - block) / 2;
        rowPitch = cell + gap;
    }

    private static int ease(int t) {
        return t * t * (3000 - 2 * t) / 1000000;
    }

    public synchronized void paint(Graphics g, int w, int h) {
        long now = app.now();
        int lang = app.save().lang();
        int k = board.regularCount();
        int slots = k + 1;
        layout(w, h, slots);
        Draw.title(g, w, levelTitle);

        for (int slot = 0; slot < slots; slot++) {
            int tube = slot < k ? slot : reserve();
            if (slot == k && board.cap(tube) == 0) continue;
            int cx = (2 * (slot % 3) + 1) * w / 6;
            int labelY = gridTop + (slot / 3) * rowPitch;
            int x = cx - geo.ow / 2;
            int y = labelY + labelH + LABEL_GAP;

            int[] colors = renderColors[tube];
            for (int i = 0; i < 4; i++) colors[i] = board.colorAt(tube, i);
            int full = board.count(tube);
            int partSegs = 0;
            int partColor = 0;
            int partFrac = 0;
            boolean growing = false;
            if (animStart >= 0 && (tube == animSrc || tube == animDst)) {
                long el = now - animStart;
                int t = el >= animDuration ? 1000 : (el <= 0 ? 0 : (int) (el * 1000 / animDuration));
                int e = ease(t);
                partSegs = animAmount;
                partColor = animColors[0];
                if (tube == animDst) {
                    full -= animAmount;
                    if (full < 0) full = 0;
                    partFrac = e;
                    growing = true;
                } else {
                    partFrac = 1000 - e;
                }
            }

            boolean blink = blinkTube == tube && now < blinkUntil;
            if (blink) {
                int blinkDuration = blinkMs();
                long start = blinkUntil - blinkDuration;
                int phase = (int) ((now - start) * GameConfig.BLINK_PHASES / blinkDuration);
                blink = (phase % 2) == 0;
            }
            boolean on = selected == tube;
            Draw.tube(g, geo, x, y, colors, full, board.cap(tube), partSegs, partColor, partFrac,
                    Draw.wallColor(on, blink));
            Draw.textIn(g, Draw.small(), on ? 0xFFFFFF : Draw.TEXT_DIM,
                    slot == k ? "9" : KEY_LABELS[slot], cx - 14, labelY, 28, labelH,
                    Draw.ALIGN_CENTER);
            if (board.complete(tube) && !growing) Draw.check(g, geo, x, y);
        }

        drawBar(g, w, h, lang);

        if (pauseOpen) {
            if (pauseLabels == null) {
                pauseLabels = new String[PAUSE_ITEMS.length];
                for (int i = 0; i < PAUSE_ITEMS.length; i++) {
                    pauseLabels[i] = Strings.get(PAUSE_ITEMS[i], lang);
                }
            }
            Draw.menuPanel(g, w, h, Strings.get(Strings.PAUSE, lang), pauseLabels, pauseSel);
            Draw.bar(g, w, h, Strings.get(Strings.OK, lang), Strings.get(Strings.BACK, lang));
        } else if (popup != null) {
            Draw.popup(g, w, h, popup, now);
            Draw.bar(g, w, h, popup.left, popup.right);
        }
    }

    private void drawBar(Graphics g, int w, int h, int lang) {
        Draw.barBase(g, w, h);
        int bh = Draw.barHeight();
        int by = h - bh + 1;
        int bi = bh - 1;
        int half = w / 2;
        if (cachedCharges != undoCharges) {
            cachedCharges = undoCharges;
            chargesText = String.valueOf(undoCharges);
        }
        Font bf = Draw.bold();
        int cw = bf.stringWidth(chargesText);
        int iconW = 14;
        int gapI = 7;
        int gx = (half - (iconW + gapI + cw)) / 2;
        boolean empty = log.size() == 0;
        int color = empty ? Draw.TEXT_DIM : (undoCharges == 0 ? Draw.RED : 0xFFFFFF);
        Draw.undoIcon(g, gx + iconW / 2, by + bi / 2, color);
        Draw.textIn(g, bf, color, chargesText, gx + iconW + gapI, by, cw, bi, Draw.ALIGN_LEFT);
        Draw.barLabel(g, w, h, Strings.get(Strings.MENU, lang), false, Draw.TEXT);
    }
}
