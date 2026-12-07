package flasks;

import javax.microedition.lcdui.Graphics;

/** Базовый экран. Один App владеет циклом и диспетчеризует ввод. */
public abstract class Screen {
    protected final App app;

    public Screen(App app) {
        this.app = app;
    }

    public abstract void paint(Graphics g, int w, int h);

    public void key(int code) {
    }

    /** Повтор клавиши: в игровом экране игнорируется, в меню — прокрутка. */
    public void keyRepeated(int code) {
    }

    public void tick(long now) {
    }

    public void show() {
    }

    public void hide() {
    }

    /** hideNotify/showNotify: пауза таймеров. */
    public void setPaused(boolean paused) {
    }
}
