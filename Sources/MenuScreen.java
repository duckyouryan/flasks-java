package flasks;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Главное меню. */
public class MenuScreen extends Screen {
    private static final int[] ITEMS = {
        Strings.PLAY, Strings.SETTINGS, Strings.HELP, Strings.EXIT
    };
    private static final int[][] LOGO = {
        { 1, 2 }, { 6, 3, 4 }, { 5, 7, 5, 3 }
    };
    private final Draw.Geo logo = new Draw.Geo(9);
    private int sel;

    public MenuScreen(App app) {
        super(app);
    }

    public void paint(Graphics g, int w, int h) {
        int lang = app.save().lang();
        int areaH = h - Draw.barHeight();
        Font tf = Draw.large();
        int titleH = tf.getHeight();
        int count = ITEMS.length;
        int bh = 36;
        int gap = 8;
        int gapLogo = 12;
        int gapTitle = 22;
        boolean showLogo = true;
        int total = total(showLogo, titleH, count, bh, gap, gapLogo, gapTitle);
        while (total > areaH - 8 && bh > 28) {
            bh -= 2;
            total = total(showLogo, titleH, count, bh, gap, gapLogo, gapTitle);
        }
        if (total > areaH - 8) {
            showLogo = false;
            total = total(showLogo, titleH, count, bh, gap, gapLogo, gapTitle);
        }
        int y = (areaH - total) / 2;

        if (showLogo) {
            int tw = logo.ow;
            int space = 10;
            int rowW = 3 * tw + 2 * space;
            int x = (w - rowW) / 2;
            for (int i = 0; i < 3; i++) {
                Draw.tube(g, logo, x + i * (tw + space), y, LOGO[i], LOGO[i].length, 4,
                        0, 0, 0, Draw.wallColor(false, false));
            }
            y += logo.oh + gapLogo;
        }
        Draw.textIn(g, tf, Draw.TEXT, Strings.get(Strings.TITLE, lang), 0, y, w, titleH,
                Draw.ALIGN_CENTER);
        y += titleH + gapTitle;

        int bw = w - 44;
        int bx = 22;
        for (int i = 0; i < count; i++) {
            boolean on = i == sel;
            Draw.button(g, bx, y, bw, bh, on);
            Draw.textIn(g, on ? Draw.bold() : Draw.medium(), on ? 0xFFFFFF : Draw.TEXT_SOFT,
                    Strings.get(ITEMS[i], lang), bx, y, bw, bh, Draw.ALIGN_CENTER);
            y += bh + gap;
        }
        Draw.bar(g, w, h, Strings.get(Strings.OK, lang), Strings.get(Strings.EXIT, lang));
    }

    private int total(boolean logoOn, int titleH, int count, int bh, int gap, int gapLogo, int gapTitle) {
        int t = titleH + gapTitle + count * bh + (count - 1) * gap;
        if (logoOn) t += logo.oh + gapLogo;
        return t;
    }

    public void key(int code) {
        if (code == GameConfig.KEY_DOWN || code == '8') {
            sel = (sel + 1) % ITEMS.length;
        } else if (code == GameConfig.KEY_UP || code == '2') {
            sel = (sel + ITEMS.length - 1) % ITEMS.length;
        } else if (code == GameConfig.KEY_FIRE || code == '5'
                || code == GameConfig.KEY_LEFT_SOFT) {
            activate();
        } else if (code == GameConfig.KEY_RIGHT_SOFT) {
            app.exit();
        }
    }

    public void keyRepeated(int code) {
        key(code);
    }

    private void activate() {
        switch (sel) {
            case 0:
                app.startLevel();
                break;
            case 1:
                app.setScreen(new SettingsScreen(app, this));
                break;
            case 2:
                app.setScreen(new HelpScreen(app, this));
                break;
            default:
                app.exit();
                break;
        }
    }
}
