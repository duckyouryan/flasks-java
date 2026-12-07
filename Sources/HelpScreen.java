package flasks;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Экран помощи с построчной прокруткой и полосой прокрутки. */
public class HelpScreen extends Screen {
    private static final int PARA_GAP = 7;
    private final Screen back;
    private final String[] paragraphs;
    private String[] rows;
    private int[] yOff;
    private int rowCount;
    private int contentH;
    private int lineH;
    private int builtW = -1;
    private int top;

    public HelpScreen(App app, Screen back) {
        super(app);
        this.back = back;
        this.paragraphs = Strings.help(app.save().lang());
    }

    private void build(int w) {
        Font f = Draw.small();
        lineH = f.getHeight() + 3;
        int textW = w - 12 - 12 - 8;
        String[] tmp = new String[8];
        rows = new String[paragraphs.length * 9];
        yOff = new int[paragraphs.length * 9 + 1];
        rowCount = 0;
        int y = 0;
        for (int p = 0; p < paragraphs.length; p++) {
            int n = Draw.wrap(f, paragraphs[p], textW, tmp, 8);
            for (int i = 0; i < n; i++) {
                rows[rowCount] = tmp[i];
                yOff[rowCount] = y;
                rowCount++;
                y += lineH;
            }
            if (p < paragraphs.length - 1) {
                y += PARA_GAP;
            }
        }
        yOff[rowCount] = y;
        contentH = y;
        builtW = w;
    }

    private int maxTop(int viewH) {
        if (contentH <= viewH) return 0;
        int t = 0;
        while (t < rowCount && contentH - yOff[t] > viewH) t++;
        return t;
    }

    public void paint(Graphics g, int w, int h) {
        int lang = app.save().lang();
        if (builtW != w) build(w);
        Draw.title(g, w, Strings.get(Strings.HELP_TITLE, lang));
        int viewTop = Draw.titleHeight() + 8;
        int viewBottom = h - Draw.barHeight() - 6;
        int viewH = viewBottom - viewTop;
        int mt = maxTop(viewH);
        if (top > mt) top = mt;
        Font f = Draw.small();
        int base = yOff[top];
        for (int i = top; i < rowCount; i++) {
            int y = viewTop + yOff[i] - base;
            if (y + lineH > viewBottom) break;
            Draw.textIn(g, f, Draw.TEXT_SOFT, rows[i], 12, y, w - 32, lineH, Draw.ALIGN_LEFT);
        }
        if (contentH > viewH) {
            int trackX = w - 6;
            Draw.fillRound(g, trackX, viewTop, 3, viewH, 1, Draw.LINE);
            int thumbH = viewH * viewH / contentH;
            if (thumbH < 14) thumbH = 14;
            int range = contentH - viewH;
            int thumbY = viewTop + (viewH - thumbH) * yOff[top] / range;
            if (yOff[top] > range) thumbY = viewTop + viewH - thumbH;
            Draw.fillRound(g, trackX, thumbY, 3, thumbH, 1, Draw.ACCENT);
        }
        Draw.bar(g, w, h, null, Strings.get(Strings.BACK, lang));
    }

    public void key(int code) {
        if (code == GameConfig.KEY_DOWN || code == '8') top++;
        else if (code == GameConfig.KEY_UP || code == '2') top = Math.max(0, top - 1);
        else if (code == GameConfig.KEY_LEFT_SOFT || code == GameConfig.KEY_FIRE
                || code == '5') app.setScreen(back);
        else if (code == GameConfig.KEY_RIGHT_SOFT) app.setScreen(back);
    }

    public void keyRepeated(int code) {
        if (code == GameConfig.KEY_DOWN || code == '8' || code == GameConfig.KEY_UP
                || code == '2') {
            key(code);
        }
    }
}
