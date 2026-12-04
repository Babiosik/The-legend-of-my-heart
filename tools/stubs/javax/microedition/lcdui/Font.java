package javax.microedition.lcdui;
import java.awt.image.BufferedImage;
public class Font {
    public static final int FACE_SYSTEM=0, STYLE_PLAIN=0, STYLE_BOLD=1, SIZE_SMALL=8, SIZE_MEDIUM=0, SIZE_LARGE=16;
    java.awt.Font awt; java.awt.FontMetrics fm;
    static java.awt.Graphics2D mg = new BufferedImage(1,1,BufferedImage.TYPE_INT_RGB).createGraphics();
    Font(int style) { awt = new java.awt.Font("DejaVu Sans", style==1?java.awt.Font.BOLD:java.awt.Font.PLAIN, 11); fm = mg.getFontMetrics(awt); }
    public static Font getFont(int f, int s, int z) { return new Font(s); }
    public static Font getDefaultFont() { return new Font(0); }
    public int stringWidth(String s) { return fm.stringWidth(s); }
    public int charWidth(char c) { return fm.charWidth(c); }
    public int getHeight() { return fm.getHeight(); }
}
