package javax.microedition.midlet;
public abstract class MIDlet {
    protected abstract void startApp() throws MIDletStateChangeException;
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean u) throws MIDletStateChangeException;
    public final void notifyDestroyed() { System.out.println("[notifyDestroyed]"); }
    public void harnessStart() throws Exception { startApp(); }
}
