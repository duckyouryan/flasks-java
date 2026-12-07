package flasks;

import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.midlet.MIDlet;
import flasks.core.Difficulty;
import flasks.core.LevelGenerator;
import flasks.core.Progress;

/** Owns the render loop, current screen and asynchronous level generation. */
public class App extends GameCanvas implements Runnable {
    private final MIDlet midlet;
    private final Save save;
    private volatile Screen screen;
    private Thread thread;
    private volatile boolean running;
    private volatile boolean paused;
    private volatile int generationToken;
    private int fps;
    private int frames;
    private long fpsStart;

    public App(MIDlet midlet) {
        super(false);
        setFullScreenMode(true);
        this.midlet = midlet;
        this.save = new Save();
        this.screen = new MenuScreen(this);
        this.fpsStart = System.currentTimeMillis();
    }

    public synchronized void start() {
        Display.getDisplay(midlet).setCurrent(this);
        if (running) return;
        if (thread != null && thread != Thread.currentThread()) {
            try { thread.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
        }
        running = true;
        thread = new Thread(this, "flasks-loop");
        thread.start();
    }

    public void pauseApp() {
        paused = true;
        Screen current = screen;
        if (current != null) current.setPaused(true);
    }

    public void stop() {
        running = false;
        generationToken++;
        Thread t = thread;
        if (t != null && t != Thread.currentThread()) {
            try { t.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    public void exit() { stop(); midlet.notifyDestroyed(); }

    public void run() {
        while (running) {
            long now = now();
            Screen current = screen;
            if (!paused && current != null) current.tick(now);
            render(now, current);
            frames++;
            if (now - fpsStart >= 1000) {
                fps = (int) (frames * 1000L / (now - fpsStart));
                frames = 0;
                fpsStart = now;
            }
            long spent = System.currentTimeMillis() - now;
            long sleep = 1000 / GameConfig.TARGET_FPS - spent;
            if (sleep < 1) sleep = 1;
            try { Thread.sleep(sleep); } catch (InterruptedException e) { Thread.currentThread().interrupt(); running = false; }
        }
        running = false;
    }

    public long now() { return System.currentTimeMillis(); }

    private void render(long now, Screen current) {
        Graphics g = getGraphics();
        if (g == null) return;
        int w = getWidth();
        int h = getHeight();
        g.setColor(Draw.BG);
        g.fillRect(0, 0, w, h);
        if (current != null) current.paint(g, w, h);
        if (GameConfig.DEBUG_FPS) {
            g.setFont(Draw.small());
            g.setColor(Draw.ACCENT);
            g.drawString(String.valueOf(fps), w - 3, 2, Graphics.TOP | Graphics.RIGHT);
        }
        flushGraphics();
    }

    protected void keyPressed(int keyCode) { Screen current = screen; if (current != null) current.key(keyCode); }
    protected void keyRepeated(int keyCode) { Screen current = screen; if (current != null) current.keyRepeated(keyCode); }

    protected void showNotify() {
        setFullScreenMode(true);
        paused = false;
        Screen current = screen;
        if (current != null) current.setPaused(false);
    }

    protected void hideNotify() {
        paused = true;
        Screen current = screen;
        if (current != null) current.setPaused(true);
    }

    public synchronized void setScreen(Screen next) {
        if (screen != null) screen.hide();
        screen = next;
        if (screen != null) screen.show();
    }

    public Screen screen() { return screen; }
    public Save save() { return save; }
    public int fps() { return fps; }

    public void startLevel() {
        final Progress p = save.progress();
        if (p.hasCurrent) {
            setScreen(new GameScreen(this, Progress.toLevel(p)));
            return;
        }
        final int token = ++generationToken;
        setScreen(new LoadingScreen(this));
        Thread worker = new Thread(new Runnable() {
            public void run() {
                try {
                    int difficulty = Difficulty.sample(save.difficultyLevel());
                    int ordinal = p.nextOrdinal;
                    long seed = LevelGenerator.seed(ordinal, difficulty);
                    LevelGenerator.Level level = LevelGenerator.generate(seed, difficulty, save.difficultyLevel());
                    if (!running || token != generationToken) return;
                    if (level != null) {
                        level.ordinal = ordinal;
                        save.rememberCurrent(level, ordinal);
                        if (!running || token != generationToken) return;
                        setScreen(new GameScreen(App.this, level));
                    } else {
                        setScreen(new MenuScreen(App.this));
                    }
                } catch (RuntimeException e) {
                    if (running && token == generationToken) setScreen(new MenuScreen(App.this));
                }
            }
        }, "flasks-generate");
        worker.start();
    }

    public void openNextLevel() {
        save.clearCurrent();
        startLevel();
    }
}
