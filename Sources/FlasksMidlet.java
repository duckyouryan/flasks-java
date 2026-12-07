package flasks;

import javax.microedition.midlet.MIDlet;

/** Точка входа MIDlet. */
public class FlasksMidlet extends MIDlet {
    private App app;

    protected void startApp() {
        if (app == null) app = new App(this);
        app.start();
    }

    protected void pauseApp() {
        if (app != null) app.pauseApp();
    }

    protected void destroyApp(boolean unconditional) {
        if (app != null) app.stop();
        notifyDestroyed();
    }
}
