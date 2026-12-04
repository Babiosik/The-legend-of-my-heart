package javax.microedition.lcdui;
public class Display {
    static Display d = new Display();
    public static Displayable current;
    public static Display getDisplay(Object m) { return d; }
    public void setCurrent(Displayable x) { current = x; }
}
