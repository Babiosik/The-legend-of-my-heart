import javax.microedition.lcdui.Image;

/**
 * Pixel art (8x8, drawn at 2x = 16x16) and image cache.
 * Everything is generated in code, so the JAR needs no image assets.
 */
public final class Gfx {
    public static int SCALE = 2;
    public static int TS = 16;

    private static final String PAL_CH = "kwrRgGbByonNsaApPclmtdei";
    private static final int[] PAL = {
        0x141414, 0xF4F4F0, 0xD03838, 0x781C1C, 0x48A848, 0x1E601E,
        0x3868D8, 0x1C2C78, 0xF0D040, 0xE08030, 0x8C5A2A, 0x50321A,
        0xF0C090, 0x949494, 0x545454, 0x9848B8, 0x502060, 0x70D8E8,
        0x98D868, 0x4C6C3C, 0xD8B880, 0x34502A, 0xC8C8C8, 0x2090A0
    };

    // ---------- tiles ----------
    // ground arts (opaque)
    static final String[] GRASS = {
        "gggggggg", "gglggggg", "ggggggGg", "gggggggg",
        "gGgggggg", "gggggglg", "gggGgggg", "gggggggg"};
    static final String[] FLOOR = {
        "AAAAAAAk", "AAAAAAAk", "AAaAAAAk", "AAAAAAAk",
        "AAAAAAAk", "AAAAAaAk", "AAAAAAAk", "kkkkkkkk"};
    static final String[] MARSH = {
        "mmmmmmmm", "mmdmmmmm", "mmmmmmmm", "mmmmmdmm",
        "mmmmmmmm", "mdmmmmmm", "mmmmmmdm", "mmmmmmmm"};

    static final String TILE_CH = ".,~_m#H^D=KTfRCOXAGc";
    static final String[][] TILE_ART = {
        null, // '.' ground
        {"tttttttt", "ttnttttt", "tttttttt", "ttttttnt",
         "tttttttt", "tntttttt", "tttttntt", "tttttttt"},           // ',' path
        {"bbbbbbbb", "bccbbbbb", "bbbbbbbb", "bbbbbccb",
         "bbbbbbbb", "bbcbbbbb", "bbbbbbbb", "bbbbbbcc"},           // '~' water
        null, // '_' floor
        null, // 'm' marsh
        {"aaaAaaaA", "aaaAaaaA", "AAAAAAAA", "aAaaaAaa",
         "aAaaaAaa", "AAAAAAAA", "aaaAaaaA", "AAAAAAAA"},           // '#' wall
        {"tttttttt", "tnttttnt", "tnttttnt", "tttttttt",
         "NNNNNNNN", "tttttttt", "tnttttnt", "tttttttt"},           // 'H' house wall
        {"rrRrrrRr", "rrRrrrRr", "RRRRRRRR", "rRrrrRrr",
         "rRrrrRrr", "RRRRRRRR", "rrRrrrRr", "rrRrrrRr"},           // '^' roof
        {"tNNNNNNt", "NnnnnnnN", "NnnnnnnN", "NnnnnnnN",
         "NnnnnynN", "NnnnnnnN", "NnnnnnnN", "NnnnnnnN"},           // 'D' door
        {"NNNNNNNN", "nnnnnnnn", "nnnnnnnn", "NNNNNNNN",
         "nnnnnnnn", "nnnnnnnn", "NNNNNNNN", "nnnnnnnn"},           // '=' bridge
        {"kkkkkkkk", "kkkkkkkk", "kkkkkkkk", "kkkkkkkk",
         "kkkkkkkk", "kkkkkkkk", "kkkkkkkk", "kkkkkkkk"},           // 'K' void
        {"..GGGG..", ".GGlGGG.", "GGGGGlGG", "GlGGGGGG",
         "GGGGGGGG", ".GGGGGG.", "...nN...", "...nN..."},           // 'T' tree (overlay)
        {"........", ".y....r.", "........", "...r....",
         "......y.", ".r......", "....y...", "........"},           // 'f' flowers (overlay)
        {"........", "..AAAA..", ".AaaaAA.", "AaeaaaAA",
         "AaaaaaaA", "AaaaaaaA", ".AAAAAA.", "........"},           // 'R' rock (overlay)
        {"........", ".NNNNNN.", "NnnnnnnN", "NNNyNNNN",
         "NnnynnnN", "NnnnnnnN", "NNNNNNNN", "........"},           // 'C' chest (overlay)
        {"AaaaaaaA", "aaAkkAaa", "aAkkkkAa", "aAkkkkAa",
         "Akkkkkka", "Akkkkkka", "akkkkkkA", "Akkkkkka"},           // 'O' cave / door
        {"kaaaaaak", "kAAAAAAk", "kkaaaakk", "kkAAAAkk",
         "kkkaakkk", "kkkAAkkk", "kkkkkkkk", "kkkkkkkk"},           // 'X' stairs out
        {"...cc...", "..cwcc..", "..cccc..", "...cc...",
         "..wwww..", ".aeeeea.", ".aeeeea.", "aaaaaaaa"},           // 'A' altar (overlay)
        {"AAAAAAAA", "akakakak", "akakakak", "akakakak",
         "AAAAAAAA", "akakakak", "akakakak", "AAAAAAAA"},           // 'G' gate (closed)
        {"........", ".NNNNNN.", "NkkkkkkN", "NNNNNNNN",
         "NnnnnnnN", "NnnnnnnN", "NNNNNNNN", "........"}            // 'c' opened chest (overlay)
    };

    // ---------- sprites ----------
    public static final int SP_YAREMA = 0, SP_MYRO = 1, SP_SEVER = 2, SP_VILLAGER = 3,
        SP_ELDER = 4, SP_MERCHANT = 5, SP_WOMAN = 6, SP_GUARD = 7;

    static final String[][] SPRITES = {
        {"..aaaa..", "..assa..", "..ssss..", ".bbbbbba",
         "sbbybbba", "..bbbb.a", "..b..b..", "..N..N.."},   // 0 Yarema
        {"..GGGG..", ".GGssGG.", "..ssss..", ".gggggn.",
         "sggggg.n", "..gggg.n", "..n..n..", "..N..N.."},   // 1 Myroslava
        {"...PP...", "..PPPP..", "..ssss..", ".ppppp.y",
         "sppppppy", ".ppppp.y", ".ppppp.y", ".pp..pp."},   // 2 Severyn
        {"..NNNN..", "..ssss..", "..ssss..", ".oooooo.",
         "soooooos", "..oooo..", "..n..n..", "..N..N.."},   // 3 villager
        {"..wwww..", "..ssss..", "..wwww..", ".awwwwa.",
         "saaaaaas", "..aaaa..", "..aaaa..", "..N..N.."},   // 4 elder
        {"..rrrr..", "..ssss..", "..ssss..", ".yyyyyy.",
         "syyyyyys", "..yyyy..", "..n..n..", "..N..N.."},   // 5 merchant
        {"..nnnn..", ".nssssn.", ".nssssn.", "..rrrr..",
         ".srrrrs.", ".rrrrrr.", ".rrrrrr.", "..N..N.."},   // 6 woman
        {"..aaaa.e", "..ssss.e", "..ssss.e", ".aRRRRae",
         "saRRRRas", "..aaaa.e", "..a..a.e", "..N..N.."},   // 7 guard
        {"........", "........", "...ll...", "..llll..",
         ".lkllkl.", ".llllll.", "llllllll", ".gggggg."},   // 8 slime
        {"a......a", "aa....aa", "aaaaaaaa", "akaaaaka",
         "aaaaaaaa", ".aawwaa.", "..aaaa..", "..a..a.."},   // 9 wolf
        {"........", "p......p", "pp.PP.pp", "pppPPppp",
         ".pprrpp.", "..p..p..", "........", "........"},   // 10 bat
        {"..wwww..", ".wkwwkw.", "..wwww..", "...ww...",
         ".wwwwww.", "w.wwww.w", "..w..w..", ".ww..ww."},   // 11 skeleton
        {"..mmmm..", ".mymmym.", ".mmmmmm.", "mmmmmmmm",
         "m.mmmm.m", "..mmmm..", ".mm..mm.", "........"},   // 12 bog creature
        {"o..oo..o", "oooooooo", ".okooko.", ".oooooo.",
         "..oRRo..", ".oooooo.", "o.o..o.o", ".o....o."},   // 13 stone imp
        {"..PPPP..", ".PPPPPP.", ".PrPPrP.", ".PPPPPP.",
         "PPPPPPPP", "PPPPPPPP", "P.PP.PP.", "..P..P.P"},   // 14 shade
        {"..AAAA..", ".AcAAcA.", ".AAAAAA.", "AAaAAaAA",
         "AaAAAAaA", "Aa.AA.aA", "..AAAA..", ".AA..AA."},   // 15 golem
        {"...kk...", "..kkkk..", ".kkkkkk.", "..rmmr..",
         ".PkkkkP.", "PkkkkkkP", "..kkkk..", ".kk..kk."},   // 16 witch
        {"...BB...", "..BBBB..", "..ssss..", "..wwww..",
         ".BBBBBBc", "BBBBBBBc", ".BBBBB.c", ".BB..BB."}    // 17 Velimyr
    };

    private static Image[][] tileCache = new Image[3][TILE_CH.length()];
    private static Image[] spr = new Image[SPRITES.length];
    private static Image[] sprM = new Image[SPRITES.length];
    private static Image[] sprW = new Image[SPRITES.length * 2];
    private static Image[] portrait = new Image[3];

    /** Changes the pixel scale (2 = 16px tiles, 3 = 24px tiles) and drops caches. */
    public static void setScale(int s) {
        if (s == SCALE) return;
        SCALE = s;
        TS = 8 * s;
        tileCache = new Image[3][TILE_CH.length()];
        spr = new Image[SPRITES.length];
        sprM = new Image[SPRITES.length];
        sprW = new Image[SPRITES.length * 2];
    }

    static int col(char c) {
        int i = PAL_CH.indexOf(c);
        return i < 0 ? 0 : PAL[i];
    }

    private static void paint(int[] px, String[] art, int scale, boolean mirror) {
        paint(px, art, scale, mirror, 0);
    }

    private static void paint(int[] px, String[] art, int scale, boolean mirror, int solid) {
        int size = 8 * scale;
        for (int y = 0; y < 8; y++) {
            String row = art[y];
            for (int x = 0; x < 8; x++) {
                char c = row.charAt(mirror ? 7 - x : x);
                if (c == '.') continue;
                int v = 0xFF000000 | (solid != 0 ? solid : col(c));
                for (int yy = 0; yy < scale; yy++) {
                    int base = (y * scale + yy) * size + x * scale;
                    for (int xx = 0; xx < scale; xx++) px[base + xx] = v;
                }
            }
        }
    }

    static Image sprite(String[] art, int scale, boolean mirror) {
        int size = 8 * scale;
        int[] px = new int[size * size];
        paint(px, art, scale, mirror);
        return Image.createRGBImage(px, size, size, true);
    }

    /** ground: 0 grass, 1 dungeon floor, 2 marsh */
    public static Image tile(char ch, int ground) {
        int i = TILE_CH.indexOf(ch);
        if (i < 0) i = 0;
        Image im = tileCache[ground][i];
        if (im != null) return im;
        int[] px = new int[TS * TS];
        int sc = SCALE;
        String[] g = ground == 1 ? FLOOR : (ground == 2 ? MARSH : GRASS);
        String[] art = TILE_ART[i];
        // ground first (for transparent or ground tiles)
        if (art == null || hasDot(art)) paint(px, g, sc, false);
        if (art != null) paint(px, art, sc, false);
        im = Image.createRGBImage(px, TS, TS, false);
        tileCache[ground][i] = im;
        return im;
    }

    private static boolean hasDot(String[] art) {
        for (int i = 0; i < art.length; i++) if (art[i].indexOf('.') >= 0) return true;
        return false;
    }

    public static Image sprite(int id, boolean mirror) {
        if (mirror) {
            if (sprM[id] == null) sprM[id] = sprite(SPRITES[id], SCALE, true);
            return sprM[id];
        }
        if (spr[id] == null) spr[id] = sprite(SPRITES[id], SCALE, false);
        return spr[id];
    }

    /** White silhouette, used for the hit flash. */
    public static Image flash(int id, boolean mirror) {
        int k = id * 2 + (mirror ? 1 : 0);
        if (sprW[k] == null) {
            int size = 8 * SCALE;
            int[] px = new int[size * size];
            paint(px, SPRITES[id], SCALE, mirror, 0xFFFFFF);
            sprW[k] = Image.createRGBImage(px, size, size, true);
        }
        return sprW[k];
    }

    public static Image portrait(int hero) {
        if (portrait[hero] == null) portrait[hero] = sprite(SPRITES[hero], 5, false);
        return portrait[hero];
    }
}
