package javax.microedition.lcdui;
import java.awt.image.BufferedImage;
public class Image {
    public BufferedImage bi;
    Image(BufferedImage b) { bi = b; }
    public static Image createImage(int w, int h) { return new Image(new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB)); }
    public static Image createRGBImage(int[] px, int w, int h, boolean alpha) {
        BufferedImage b = new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        for (int i=0;i<px.length;i++) b.setRGB(i%w, i/w, alpha ? px[i] : (px[i]|0xFF000000));
        return new Image(b);
    }
    public Graphics getGraphics() { return new Graphics(bi.createGraphics()); }
    public int getWidth() { return bi.getWidth(); }
    public int getHeight() { return bi.getHeight(); }
}
