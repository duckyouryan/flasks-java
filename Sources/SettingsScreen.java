package flasks;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Настройки: звук, язык, сброс прогресса. */
public class SettingsScreen extends Screen {
    private static final int[] ITEMS = {
        Strings.SOUND, Strings.LANGUAGE, Strings.SPEED, Strings.DIFFICULTY, Strings.RESET
    };
    private final Screen back;
    private int sel;
    private Popup confirm;

    public SettingsScreen(App app, Screen back) {
        super(app);
        this.back = back;
    }

    public void paint(Graphics g, int w, int h) {
        int lang = app.save().lang();
        Draw.title(g, w, Strings.get(Strings.SETTINGS, lang));
        Font f = Draw.medium();
        int rowH = f.getHeight() + 18;
        if (rowH < 38) rowH = 38;
        int gap = 8;
        int x = 12;
        int rw = w - 24;
        int y = Draw.titleHeight() + 14;
        for (int i = 0; i < ITEMS.length; i++) {
            boolean on = i == sel && confirm == null;
            Draw.button(g, x, y, rw, rowH, on);
            int labelColor = on ? 0xFFFFFF : (i == 4 ? Draw.RED : Draw.TEXT_SOFT);
            Draw.textIn(g, on ? Draw.bold() : f, labelColor, Strings.get(ITEMS[i], lang),
                    x + 14, y, rw - 28, rowH, Draw.ALIGN_LEFT);
            if (i < 4) drawValue(g, f, x, y, rw, rowH, valueOf(i, lang), on);
            y += rowH + gap;
        }
        if (confirm != null) {
            Draw.popup(g, w, h, confirm, app.now());
            Draw.bar(g, w, h, confirm.left, confirm.right);
        } else {
            Draw.bar(g, w, h, Strings.get(Strings.OK, lang), Strings.get(Strings.BACK, lang));
        }
    }

    private String valueOf(int i, int lang) {
        if (i == 0) {
            return app.save().sound() ? Strings.get(Strings.ON, lang) : Strings.get(Strings.OFF, lang);
        }
        if (i == 2) return Strings.speed(app.save().animationSpeed());
        if (i == 3) return String.valueOf(app.save().difficultyLevel());
        return lang == 1 ? Strings.get(Strings.EN, lang) : Strings.get(Strings.RU, lang);
    }

    private void drawValue(Graphics g, Font f, int x, int y, int rw, int rowH, String val, boolean on) {
        int right = x + rw - 14;
        int cy = y + rowH / 2;
        int valueRight = right - 13;
        Draw.textIn(g, on ? Draw.bold() : f, on ? 0xFFFFFF : Draw.ACCENT, val,
                valueRight - 60, y, 60, rowH, Draw.ALIGN_RIGHT);
        if (on) {
            int vw = (on ? Draw.bold() : f).stringWidth(val);
            Draw.arrowLeft(g, valueRight - vw - 9, cy, 0xFFFFFF);
            Draw.arrowRight(g, valueRight + 9, cy, 0xFFFFFF);
        }
    }

    public void key(int code) {
        int lang = app.save().lang();
        if (confirm != null) {
            if (code == GameConfig.KEY_LEFT_SOFT || code == GameConfig.KEY_FIRE || code == '5') {
                app.save().resetProgress();
                confirm = null;
            } else if (code == GameConfig.KEY_RIGHT_SOFT) {
                confirm = null;
            }
            return;
        }
        if (code == GameConfig.KEY_DOWN || code == '8') {
            sel = (sel + 1) % ITEMS.length;
        } else if (code == GameConfig.KEY_UP || code == '2') {
            sel = (sel + ITEMS.length - 1) % ITEMS.length;
        } else if (code == GameConfig.KEY_LEFT || code == GameConfig.KEY_RIGHT) {
            toggle(code == GameConfig.KEY_RIGHT);
        } else if (code == GameConfig.KEY_LEFT_SOFT || code == GameConfig.KEY_FIRE || code == '5') {
            if (sel == 4) {
                confirm = new Popup(Popup.CONFIRM, Strings.get(Strings.RESET_TITLE, lang),
                        Strings.get(Strings.RESET_TEXT, lang), Strings.get(Strings.YES, lang),
                        Strings.get(Strings.NO, lang), -1, app.now());
            } else {
                toggle(true);
            }
        } else if (code == GameConfig.KEY_RIGHT_SOFT) {
            app.setScreen(back);
        }
    }

    public void keyRepeated(int code) {
        if (confirm == null) key(code);
    }

    private void toggle(boolean forward) {
        if (sel == 0) {
            app.save().setSound(!app.save().sound());
        } else if (sel == 1) {
            app.save().setLang(forward ? 1 : 0);
        } else if (sel == 2) {
            int next = app.save().animationSpeed() + (forward ? 1 : GameConfig.SPEED_COUNT - 1);
            if (next < GameConfig.SPEED_VERY_FAST) next = GameConfig.SPEED_VERY_SLOW;
            if (next > GameConfig.SPEED_VERY_SLOW) next = GameConfig.SPEED_VERY_FAST;
            app.save().setAnimationSpeed(next);
        } else if (sel == 3) {
            int next = app.save().difficultyLevel() + (forward ? 1 : 3);
            if (next < 1) next = 4;
            if (next > 4) next = 1;
            app.save().setDifficultyLevel(next);
        }
    }
}
