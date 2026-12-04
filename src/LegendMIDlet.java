import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

public class LegendMIDlet extends MIDlet {
    private Game game;

    protected void startApp() {
        if (game == null) game = new Game(this);
        Display.getDisplay(this).setCurrent(game);
    }

    protected void pauseApp() {
    }

    protected void destroyApp(boolean unconditional) {
    }

    void quit() {
        destroyApp(true);
        notifyDestroyed();
    }
}
