package flasks;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Экран генерации следующего уровня. */
public class LoadingScreen extends Screen {
    private final String text;

    public LoadingScreen(App app) {
        super(app);
        text = Strings.get(Strings.LOADING, app.save().lang());
    }

    public void paint(Graphics g, int w, int h) {
        g.setColor(Draw.BG);
        g.fillRect(0, 0, w, h);
        g.setFont(Draw.bold());
        g.setColor(Draw.TEXT);
        g.drawString(text, w / 2, (h - g.getFont().getHeight()) / 2,
                Graphics.HCENTER | Graphics.TOP);
    }
}
