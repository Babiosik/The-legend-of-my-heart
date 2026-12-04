package javax.microedition.lcdui;
import java.awt.*;
public class Graphics {
    public static final int HCENTER=1, VCENTER=2, LEFT=4, RIGHT=8, TOP=16, BOTTOM=32, BASELINE=64;
    Graphics2D g; Font font = Font.getDefaultFont();
    public Graphics(Graphics2D g) { this.g = g; g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF); }
    void chk(int a) { if (a != (TOP|LEFT)) throw new RuntimeException("anchor " + a); }
    public void setColor(int c) { g.setColor(new Color(c & 0xFFFFFF)); }
    public void setColor(int r, int gg, int b) { g.setColor(new Color(r, gg, b)); }
    public void fillRect(int x,int y,int w,int h){ if(w>0&&h>0) g.fillRect(x,y,w,h); }
    public void drawRect(int x,int y,int w,int h){ g.drawRect(x,y,w,h); }
    public void drawLine(int a,int b,int c,int d){ g.drawLine(a,b,c,d); }
    public void fillArc(int x,int y,int w,int h,int s,int e){ g.fillArc(x,y,w,h,s,e); }
    public void fillTriangle(int a,int b,int c,int d,int e,int f){ g.fillPolygon(new int[]{a,c,e}, new int[]{b,d,f}, 3); }
    public void setFont(Font f){ font = f; g.setFont(f.awt); }
    public Font getFont(){ return font; }
    public void drawString(String s,int x,int y,int a){ chk(a); g.setFont(font.awt); g.drawString(s, x, y + font.fm.getAscent()); }
    public void drawImage(Image i,int x,int y,int a){ chk(a); g.drawImage(i.bi, x, y, null); }
    public void setClip(int x,int y,int w,int h){ g.setClip(x,y,w,h); }
}
