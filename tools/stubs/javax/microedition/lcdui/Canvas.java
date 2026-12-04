package javax.microedition.lcdui;
public abstract class Canvas extends Displayable {
    public static final int UP=1, DOWN=6, LEFT=2, RIGHT=5, FIRE=8;
    public static final int KEY_NUM0=48,KEY_NUM1=49,KEY_NUM2=50,KEY_NUM3=51,KEY_NUM4=52,KEY_NUM5=53,KEY_NUM6=54,KEY_NUM7=55,KEY_NUM8=56,KEY_NUM9=57,KEY_STAR=42,KEY_POUND=35;
    public static int W = 240, H = 320;
    public int getWidth() { return W; }
    public int getHeight() { return H; }
    public void setFullScreenMode(boolean b) {}
    public void repaint() {}
    public void serviceRepaints() {}
    public int getGameAction(int k) {
        switch (k) { case -1: case 50: return UP; case -2: case 56: return DOWN; case -3: case 52: return LEFT; case -4: case 54: return RIGHT; case -5: case 53: return FIRE; }
        return 0;
    }
    protected void keyPressed(int k) {}
    protected void keyRepeated(int k) {}
    protected void keyReleased(int k) {}
    protected abstract void paint(Graphics g);
    public void harnessKey(int k) { keyPressed(k); }
    public void harnessRelease(int k) { keyReleased(k); }
    protected void sizeChanged(int w, int h) {}
    public void harnessPaint(Graphics g) { paint(g); }
}
