package flasks;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Примитивы интерфейса: шрифты, текст по центру, скруглённые формы, колбы, бары, поп-апы. */
public class Draw {
    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    public static final int BG = 0x1E2230;
    public static final int TEXT = 0xE8ECF4;
    public static final int TEXT_SOFT = 0xA9B2C4;
    public static final int TEXT_DIM = 0x6B7389;
    public static final int ACCENT = 0x5BC0EB;
    public static final int RED = 0xE8564F;
    public static final int GREEN = 0x6CC070;
    public static final int BAR_BG = 0x151925;
    public static final int LINE = 0x2E364A;
    public static final int BTN = 0x272E42;
    public static final int BTN_SEL = 0x2C5A86;
    public static final int BTN_SEL_BORDER = 0x5BC0EB;
    public static final int PANEL = 0x252C40;
    public static final int PANEL_BORDER = 0x4B5775;
    public static final int SHADOW = 0x0D1018;

    private static final int WALL = 0x5C6784;
    private static final int WALL_SELECTED = 0xFFFFFF;
    private static final int INTERIOR = 0x272E43;
    private static final int LOCKED = 0x161A27;
    private static final int GLOSS_EMPTY = 0x3A4260;
    private static final int CHECK_OUTLINE = 0x10141C;

    private static final Font SMALL = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);
    private static final Font MEDIUM = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_MEDIUM);
    private static final Font BOLD = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
    private static final Font LARGE = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_LARGE);

    private static final int[][] INSETS = new int[40][];

    private Draw() {
    }

    public static Font small() {
        return SMALL;
    }

    public static Font medium() {
        return MEDIUM;
    }

    public static Font bold() {
        return BOLD;
    }

    public static Font large() {
        return LARGE;
    }

    // ---------------------------------------------------------------- текст

    public static int capHeight(Font f) {
        int c = f.getBaselinePosition() * 3 / 4;
        return c < 1 ? 1 : c;
    }

    /** Строка по центру прямоугольника по вертикали (по высоте заглавных) и выровненная по горизонтали. */
    public static void textIn(Graphics g, Font f, String s, int x, int y, int w, int h, int align) {
        if (s == null || s.length() == 0) return;
        g.setFont(f);
        int base = y + (h + capHeight(f)) / 2;
        if (align == ALIGN_CENTER) {
            g.drawString(s, x + w / 2, base, Graphics.HCENTER | Graphics.BASELINE);
        } else if (align == ALIGN_RIGHT) {
            g.drawString(s, x + w, base, Graphics.RIGHT | Graphics.BASELINE);
        } else {
            g.drawString(s, x, base, Graphics.LEFT | Graphics.BASELINE);
        }
    }

    public static void textIn(Graphics g, Font f, int color, String s, int x, int y, int w, int h, int align) {
        g.setColor(color);
        textIn(g, f, s, x, y, w, h, align);
    }

    /** Выбирает из шрифтов самый крупный, в который строка помещается в maxW. */
    public static Font fit(String s, int maxW, Font a, Font b) {
        if (s == null || a.stringWidth(s) <= maxW) return a;
        return b;
    }

    /** Перенос по словам по реальной ширине шрифта; возвращает число строк. */
    public static int wrap(Font f, String text, int maxW, String[] out, int maxLines) {
        int lines = 0;
        int len = text == null ? 0 : text.length();
        int pos = 0;
        while (pos < len && lines < maxLines) {
            int i = pos;
            int lastSpace = -1;
            while (i < len) {
                char c = text.charAt(i);
                if (c == '\n') break;
                if (f.substringWidth(text, pos, i - pos + 1) > maxW) break;
                if (c == ' ') lastSpace = i;
                i++;
            }
            int cut;
            if (i >= len) cut = len;
            else if (text.charAt(i) == '\n') cut = i;
            else if (lastSpace > pos) cut = lastSpace;
            else cut = i > pos ? i : pos + 1;
            out[lines++] = text.substring(pos, cut).trim();
            pos = cut;
            if (pos < len && (text.charAt(pos) == ' ' || text.charAt(pos) == '\n')) pos++;
        }
        return lines;
    }

    // -------------------------------------------------------------- формы

    private static int isqrt(int n) {
        int x = 0;
        while ((x + 1) * (x + 1) <= n) x++;
        return x;
    }

    /** inset[i] — сколько пикселей срезано слева и справа в i-й строке скругления сверху. */
    private static int[] insets(int r) {
        if (r < 0) r = 0;
        if (r >= INSETS.length) r = INSETS.length - 1;
        if (INSETS[r] == null) {
            int[] t = new int[r];
            for (int i = 0; i < r; i++) {
                int dy2 = 2 * r - 2 * i - 1;
                int dx2 = isqrt(4 * r * r - dy2 * dy2);
                t[i] = r - (dx2 + 1) / 2;
            }
            INSETS[r] = t;
        }
        return INSETS[r];
    }

    public static void fillRound(Graphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        if (r * 2 > h) r = h / 2;
        if (r * 2 > w) r = w / 2;
        g.setColor(color);
        int[] in = insets(r);
        for (int i = 0; i < r; i++) {
            int ins = in[i];
            g.fillRect(x + ins, y + i, w - 2 * ins, 1);
            g.fillRect(x + ins, y + h - 1 - i, w - 2 * ins, 1);
        }
        if (h - 2 * r > 0) g.fillRect(x, y + r, w, h - 2 * r);
    }

    public static void roundBox(Graphics g, int x, int y, int w, int h, int r, int border, int fill) {
        fillRound(g, x, y, w, h, r, border);
        fillRound(g, x + 1, y + 1, w - 2, h - 2, r > 0 ? r - 1 : 0, fill);
    }

    private static void thickLine(Graphics g, int x0, int y0, int x1, int y1, int t, int color) {
        g.setColor(color);
        int dx = x1 > x0 ? x1 - x0 : x0 - x1;
        int dy = y1 > y0 ? y1 - y0 : y0 - y1;
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int h = t / 2;
        while (true) {
            g.fillRect(x0 - h, y0 - h, t, t);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x0 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    private static int mix(int c, int to, int num, int den) {
        int r = ((c >> 16) & 255);
        int gr = ((c >> 8) & 255);
        int b = (c & 255);
        int tr = ((to >> 16) & 255);
        int tg = ((to >> 8) & 255);
        int tb = (to & 255);
        r += (tr - r) * num / den;
        gr += (tg - gr) * num / den;
        b += (tb - b) * num / den;
        return (r << 16) | (gr << 8) | b;
    }

    // ---------------------------------------------------------------- колбы

    /** Геометрия колбы, вычисляется один раз на раскладку. */
    public static final class Geo {
        public final int seg;
        public final int wall;
        public final int head;
        public final int ih;
        public final int oh;
        public final int ow;
        public final int iw;
        public final int ro;
        public final int ri;
        public final int glossStart;

        public Geo(int seg) {
            this.seg = seg;
            wall = 2;
            head = 3;
            ih = 4 * seg;
            oh = head + ih + wall;
            int w = (oh * 10 + 13) / 26;
            w &= ~1;
            if (w < 12) w = 12;
            int maxW = 2 * (seg + wall);
            if (w > maxW) w = maxW;
            ow = w;
            iw = ow - 2 * wall;
            ro = ow / 2;
            ri = iw / 2;
            int[] in = insets(ri);
            int gs = 0;
            while (gs < in.length && in[gs] > 2) gs++;
            glossStart = gs + 2;
        }
    }

    private static void band(Graphics g, int left, int bottom, int width, int radius,
                             int h0, int h1, int color) {
        if (h1 <= h0 || width <= 0) return;
        g.setColor(color);
        int[] in = insets(radius);
        int h = h0;
        while (h < h1 && h < radius) {
            int ins = in[h];
            g.fillRect(left + ins, bottom - 1 - h, width - 2 * ins, 1);
            h++;
        }
        if (h < h1) g.fillRect(left, bottom - h1, width, h1 - h);
    }

    /**
     * Колба. full — число целых сегментов, cap — доступных ячеек (для резерва),
     * partSegs/partColor/partFrac (0..1000) — переливаемый блок поверх целых сегментов.
     */
    public static void tube(Graphics g, Geo q, int x, int y, int[] colors, int full, int cap,
                            int partSegs, int partColor, int partFrac, int wallColor) {
        int bottom = y + q.oh;
        band(g, x, bottom, q.ow, q.ro, 0, q.oh, wallColor);
        int ix = x + q.wall;
        int ib = bottom - q.wall;
        band(g, ix, ib, q.iw, q.ri, 0, q.head + q.ih, INTERIOR);
        g.setColor(wallColor);
        g.fillRect(x - 1, y, q.wall + 1, 2);
        g.fillRect(x + q.ow - q.wall, y, q.wall + 1, 2);

        if (cap < 4) band(g, ix, ib, q.iw, q.ri, cap * q.seg, q.ih, LOCKED);

        int glossTop = cap < 4 ? ib - cap * q.seg + 2 : y + 3;
        int glossBottom = ib - q.glossStart;
        if (glossBottom > glossTop) {
            g.setColor(GLOSS_EMPTY);
            g.fillRect(ix + 2, glossTop, 2, glossBottom - glossTop);
        }

        int base = full * q.seg;
        int limit = base + (partSegs > 0 ? partSegs * q.seg * partFrac / 1000 : 0);
        int total = full + partSegs;
        for (int s = 0; s < total; s++) {
            int lo = s * q.seg;
            int hi = lo + q.seg;
            if (hi > limit) hi = limit;
            if (hi <= lo) break;
            int c = Palette.get(s < full ? colors[s] : partColor);
            if (s > 0) {
                band(g, ix, ib, q.iw, q.ri, lo, lo + 1, mix(c, 0x000000, 2, 5));
                band(g, ix, ib, q.iw, q.ri, lo + 1, hi, c);
            } else {
                band(g, ix, ib, q.iw, q.ri, lo, hi, c);
            }
            int a = s == 0 ? q.glossStart : lo + 2;
            int b = hi - 2;
            if (b > a) {
                g.setColor(mix(c, 0xFFFFFF, 1, 4));
                g.fillRect(ix + 2, ib - b, 2, b - a);
            }
        }
        if (limit > 0) {
            int s = (limit - 1) / q.seg;
            int c = Palette.get(s < full ? colors[s] : partColor);
            band(g, ix, ib, q.iw, q.ri, limit - 1, limit, mix(c, 0xFFFFFF, 3, 8));
        }
    }

    public static int wallColor(boolean selected, boolean blinkRed) {
        if (selected) return WALL_SELECTED;
        if (blinkRed) return RED;
        return WALL;
    }

    /** Жирная галочка завершённой колбы, с тёмной обводкой для читаемости на любом цвете. */
    public static void check(Graphics g, Geo q, int x, int y) {
        int cx = x + q.ow / 2;
        int cy = y + q.head + q.ih / 2;
        int a = q.iw * 3 / 8;
        int t = q.iw / 4;
        if (t < 3) t = 3;
        int x0 = cx - a;
        int y0 = cy;
        int x1 = cx - a / 3;
        int y1 = cy + a * 2 / 3;
        int x2 = cx + a;
        int y2 = cy - a * 2 / 3;
        thickLine(g, x0, y0, x1, y1, t + 2, CHECK_OUTLINE);
        thickLine(g, x1, y1, x2, y2, t + 2, CHECK_OUTLINE);
        thickLine(g, x0, y0, x1, y1, t, 0xFFFFFF);
        thickLine(g, x1, y1, x2, y2, t, 0xFFFFFF);
    }

    // ------------------------------------------------------------------ иконки

    /** Иконка отмены 14x11 с центром в (cx, cy). */
    public static void undoIcon(Graphics g, int cx, int cy, int color) {
        int ox = cx - 7;
        int oy = cy - 4;
        g.setColor(color);
        g.fillTriangle(ox, oy + 3, ox + 5, oy - 1, ox + 5, oy + 7);
        thickLine(g, ox + 4, oy + 3, ox + 10, oy + 3, 2, color);
        thickLine(g, ox + 10, oy + 3, ox + 12, oy + 4, 2, color);
        thickLine(g, ox + 12, oy + 4, ox + 13, oy + 6, 2, color);
        thickLine(g, ox + 13, oy + 6, ox + 12, oy + 8, 2, color);
        thickLine(g, ox + 12, oy + 8, ox + 10, oy + 9, 2, color);
        thickLine(g, ox + 10, oy + 9, ox + 4, oy + 9, 2, color);
    }

    public static void bigCheck(Graphics g, int cx, int cy, int r, int color) {
        fillRound(g, cx - r, cy - r, 2 * r, 2 * r, r, color);
        int a = r * 5 / 12;
        int t = r / 4 < 3 ? 3 : r / 4;
        thickLine(g, cx - a, cy, cx - a / 3, cy + a * 2 / 3, t, BG);
        thickLine(g, cx - a / 3, cy + a * 2 / 3, cx + a, cy - a * 2 / 3, t, BG);
    }

    public static void arrowLeft(Graphics g, int cx, int cy, int color) {
        g.setColor(color);
        g.fillTriangle(cx - 3, cy, cx + 2, cy - 4, cx + 2, cy + 4);
    }

    public static void arrowRight(Graphics g, int cx, int cy, int color) {
        g.setColor(color);
        g.fillTriangle(cx + 3, cy, cx - 2, cy - 4, cx - 2, cy + 4);
    }

    // ------------------------------------------------------------- бары и панели

    public static int barHeight() {
        int h = MEDIUM.getHeight() + 12;
        return h < 30 ? 30 : h;
    }

    public static int titleHeight() {
        int h = BOLD.getHeight() + 14;
        return h < 30 ? 30 : h;
    }

    /** Заголовок экрана по центру полосы с разделителем снизу. */
    public static void title(Graphics g, int w, String s) {
        int th = titleHeight();
        textIn(g, BOLD, TEXT, s, 8, 0, w - 16, th - 1, ALIGN_CENTER);
        g.setColor(LINE);
        g.fillRect(0, th - 1, w, 1);
    }

    public static void barBase(Graphics g, int w, int h) {
        int bh = barHeight();
        g.setColor(BAR_BG);
        g.fillRect(0, h - bh, w, bh);
        g.setColor(LINE);
        g.fillRect(0, h - bh, w, 1);
    }

    /** Подпись софт-клавиши по центру своей половины бара. */
    public static void barLabel(Graphics g, int w, int h, String s, boolean left, int color) {
        if (s == null) return;
        int bh = barHeight();
        int half = w / 2;
        Font f = fit(s, half - 12, MEDIUM, SMALL);
        textIn(g, f, color, s, left ? 0 : half, h - bh + 1, half, bh - 1, ALIGN_CENTER);
    }

    public static void bar(Graphics g, int w, int h, String left, String right) {
        barBase(g, w, h);
        barLabel(g, w, h, left, true, TEXT);
        barLabel(g, w, h, right, false, TEXT);
    }

    /** Кнопка меню: пункт списка на всю ширину. */
    public static void button(Graphics g, int x, int y, int w, int h, boolean selected) {
        if (selected) roundBox(g, x, y, w, h, 7, BTN_SEL_BORDER, BTN_SEL);
        else fillRound(g, x, y, w, h, 7, BTN);
    }

    public static void panel(Graphics g, int x, int y, int w, int h) {
        fillRound(g, x + 3, y + 3, w, h, 9, SHADOW);
        roundBox(g, x, y, w, h, 9, PANEL_BORDER, PANEL);
    }

    public static void progress(Graphics g, int x, int y, int w, int h, int permille) {
        fillRound(g, x, y, w, h, h / 2, 0x141824);
        int fw = w * permille / 1000;
        if (fw > 0) fillRound(g, x, y, fw < h ? h : fw, h, h / 2, ACCENT);
    }

    // -------------------------------------------------------------- поп-ап

    /** Общий поп-ап по центру области над баром. Подписи кнопок рисует bar(). */
    public static void popup(Graphics g, int w, int h, Popup p, long now) {
        int pad = 12;
        int pw = w - 28;
        int px = 14;
        int tw = pw - 2 * pad;
        Font tf = fit(p.title, tw, BOLD, MEDIUM);
        Font bf = SMALL;
        int lineH = bf.getHeight() + 3;

        if (p.lines == null) {
            p.lines = new String[6];
            p.lineCount = wrap(bf, p.text, tw, p.lines, 6);
        }
        int iconR = 0;
        if (p.type == Popup.WIN) iconR = 18;

        int ph = pad;
        if (iconR > 0) ph += 2 * iconR + 8;
        int titleH = tf.getHeight() + 2;
        ph += titleH + 7 + 1 + 8;
        ph += p.lineCount * lineH;
        int bigH = 0;
        if (p.type == Popup.TIMER) {
            bigH = LARGE.getHeight() + 2;
            ph += 6 + bigH + 8 + 8;
        }
        ph += pad - 3;

        int areaH = h - barHeight();
        int py = (areaH - ph) / 2;
        if (py < 4) py = 4;
        panel(g, px, py, pw, ph);

        int y = py + pad;
        int cx = px + pw / 2;
        if (iconR > 0) {
            bigCheck(g, cx, y + iconR, iconR, GREEN);
            y += 2 * iconR + 8;
        }
        int titleColor = p.type == Popup.DEAD ? RED : (p.type == Popup.WIN ? GREEN : TEXT);
        textIn(g, tf, titleColor, p.title, px + pad, y, tw, titleH, ALIGN_CENTER);
        y += titleH + 7;
        g.setColor(LINE);
        g.fillRect(px + pad, y, tw, 1);
        y += 1 + 8;
        for (int i = 0; i < p.lineCount; i++) {
            textIn(g, bf, TEXT_SOFT, p.lines[i], px + pad, y, tw, lineH, ALIGN_CENTER);
            y += lineH;
        }
        if (p.type == Popup.TIMER) {
            y += 6;
            long left = p.remaining(now);
            int secs = (int) ((left + 999) / 1000);
            textIn(g, LARGE, ACCENT, p.secondsText(secs), px + pad, y, tw, bigH, ALIGN_CENTER);
            y += bigH + 8;
            int permille = p.duration > 0 ? (int) (left * 1000 / p.duration) : 0;
            if (permille > 1000) permille = 1000;
            progress(g, px + pad, y, tw, 8, permille);
        }
    }

    /** Модальный список (пауза): панель с заголовком и пунктами. */
    public static void menuPanel(Graphics g, int w, int h, String title, String[] items, int sel) {
        int pad = 10;
        int pw = w - 28;
        int px = 14;
        int itemH = MEDIUM.getHeight() + 10;
        if (itemH < 28) itemH = 28;
        int gap = 4;
        int titleH = BOLD.getHeight() + 2;
        int ph = pad + titleH + 7 + 1 + 8 + items.length * itemH + (items.length - 1) * gap + pad;
        int areaH = h - barHeight();
        int py = (areaH - ph) / 2;
        if (py < 4) py = 4;
        panel(g, px, py, pw, ph);
        int y = py + pad;
        textIn(g, BOLD, TEXT, title, px + pad, y, pw - 2 * pad, titleH, ALIGN_CENTER);
        y += titleH + 7;
        g.setColor(LINE);
        g.fillRect(px + pad, y, pw - 2 * pad, 1);
        y += 1 + 8;
        for (int i = 0; i < items.length; i++) {
            button(g, px + pad - 2, y, pw - 2 * pad + 4, itemH, i == sel);
            textIn(g, MEDIUM, i == sel ? 0xFFFFFF : TEXT_SOFT, items[i], px + pad - 2, y,
                    pw - 2 * pad + 4, itemH, ALIGN_CENTER);
            y += itemH + gap;
        }
    }
}
