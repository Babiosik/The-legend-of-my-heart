import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;
import javax.microedition.lcdui.*;

/** Desktop test harness: validates world data, screenshots, and a bot playthrough. */
public class Harness {
    static Game g;
    static int shot = 0;
    static String out = "tools/out";
    static int errors = 0;
    static int strikes = 0;

    static void err(String s) { System.out.println("ERROR: " + s); errors++; }

    public static void main(String[] a) throws Exception {
        if (a.length > 0) { String[] wh = a[0].split("x"); Canvas.W = Integer.parseInt(wh[0]); Canvas.H = Integer.parseInt(wh[1]); }
        new File(out).mkdirs();
        validate();
        Game.HEADLESS = true;
        LegendMIDlet m = new LegendMIDlet();
        m.harnessStart();
        g = (Game) Display.current;
        snap("title");
        key(53); snap("select0"); key(54); snap("select1"); key(54); snap("select2");
        key(54); // back to 0
        key(53); snap("intro");
        while (g.state == Game.ST_DIALOG) key(53);
        snap("town0");
        // talk to Ostap (8,4): walk to (8,5) then up
        goTo(8, 5); key(50); snap("ostap"); while (g.state == Game.ST_DIALOG) key(53);
        key(35); snap("menu"); key(56); key(53); snap("status"); key(53); key(56); key(53); snap("journal"); key(53); key(-7);
        goTo(3, 5); key(50); snap("shop"); key(-7);
        playthrough();
        rangedDemo(1); rangedDemo(2);
        System.out.println(errors == 0 ? "ALL OK" : ("ERRORS: " + errors));
        if (errors > 0) System.exit(1);
    }

    /** tap: press, one frame, release, one frame */
    static void key(int k) { g.harnessKey(k); g.step(); g.harnessRelease(k); g.step(); }
    static void ticks(int n) { for (int i = 0; i < n; i++) g.step(); }
    static final int[] DIRK = {50, 54, 56, 52};

    /** Move one tile (or strike if an enemy stands there). */
    static void act(int d) {
        int nx = g.px + Game.DX[d], ny = g.py + Game.DY[d];
        if (g.mobAt(nx, ny) != null) {
            key(DIRK[d]);           // turn to face
            g.harnessKey(53); g.step(); g.step();
            if (strikes++ < 3) try { snap("strike"); } catch (Exception e) { }
            g.harnessRelease(53); ticks(5);
        } else {
            key(DIRK[d]);
            int guard = 0;
            while (g.hMoveT > 0 && guard++ < 20) g.step();
        }
    }

    static void snap(String name) throws Exception {
        BufferedImage bi = new BufferedImage(Canvas.W, Canvas.H, BufferedImage.TYPE_INT_RGB);
        g.harnessPaint(new Graphics(bi.createGraphics()));
        ImageIO.write(bi, "png", new File(out, String.format("%02d_%s.png", shot++, name)));
    }

    // ------------------------------------------------------------------ validation
    static boolean walk(int m, int x, int y) {
        if (y < 0 || x < 0 || y >= World.h(m) || x >= World.w(m)) return false;
        char t = World.MAPS[m][y].charAt(x);
        return World.walkable(t) || t == 'G';
    }

    static boolean[][] reach(int m, int sx, int sy) {
        boolean[][] seen = new boolean[World.h(m)][World.w(m)];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sy}); seen[sy][sx] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int d = 0; d < 4; d++) {
                int nx = c[0] + Game.DX[d], ny = c[1] + Game.DY[d];
                if (walk(m, nx, ny) && !seen[ny][nx]) { seen[ny][nx] = true; q.add(new int[]{nx, ny}); }
            }
        }
        return seen;
    }

    static void validate() {
        for (int m = 0; m < World.MAPS.length; m++) {
            int w = World.w(m);
            for (int y = 0; y < World.h(m); y++)
                if (World.MAPS[m][y].length() != w) err("map " + m + " row " + y + " width " + World.MAPS[m][y].length());
        }
        // a start point per map
        int[][] starts = new int[World.MAPS.length][];
        for (int[] w : World.WARPS) starts[w[3]] = new int[]{w[4], w[5]};
        for (int[] s : World.START) starts[s[0]] = new int[]{s[1], s[2]};
        starts[World.HUB] = new int[]{0, 9};
        starts[World.F1] = new int[]{10, 0};
        starts[World.F2] = new int[]{0, 9};
        for (int m = 0; m < World.MAPS.length; m++) {
            int[] s = starts[m];
            if (s == null) { err("no start for map " + m); continue; }
            if (!walk(m, s[0], s[1])) err("start not walkable map " + m);
            boolean[][] r = reach(m, s[0], s[1]);
            for (int d = 0; d < 4; d++) if (World.NEIGH[m][d] >= 0) {
                int nb = World.NEIGH[m][d], opp = (d + 2) & 3;
                int ex = World.ENTRY[nb][opp * 2], ey = World.ENTRY[nb][opp * 2 + 1];
                if (!walk(nb, ex, ey)) err("entry " + nb + " side " + opp + " not walkable");
                int[] myEntry = {World.ENTRY[m][d * 2], World.ENTRY[m][d * 2 + 1]};
                if (!r[myEntry[1]][myEntry[0]]) err("map " + m + " exit side " + d + " unreachable");
            }
            for (int[] sp : World.SPAWNS) if (sp[0] == m && (!walk(m, sp[1], sp[2]) || !r[sp[2]][sp[1]])) err("spawn bad " + Arrays.toString(sp));
            for (int[] n : World.NPCS) if (n[0] == m && !r[n[2]][n[1]]) err("npc bad " + Arrays.toString(n));
            for (int[] w : World.WARPS) if (w[0] == m && !r[w[2]][w[1]]) err("warp unreachable " + Arrays.toString(w));
            for (int[] c : World.CHESTS) if (c[0] == m) {
                if (World.MAPS[m][c[2]].charAt(c[1]) != 'C') err("chest tile " + Arrays.toString(c));
                boolean ok = false;
                for (int d = 0; d < 4; d++) { int x = c[1] + Game.DX[d], y = c[2] + Game.DY[d]; if (walk(m, x, y) && r[y][x]) ok = true; }
                if (!ok) err("chest unreachable " + Arrays.toString(c));
            }
            for (int y = 0; y < World.h(m); y++) for (int x = 0; x < World.w(m); x++) {
                char t = World.MAPS[m][y].charAt(x);
                if (t == 'A' || t == 'C') continue;
                if (walk(m, x, y) && !r[y][x]) System.out.println("note: unreachable floor map " + m + " " + x + "," + y);
            }
        }
    }

    // ------------------------------------------------------------------ bot
    /** BFS path on current map avoiding blocked tiles/NPCs; mobs are attacked when in the way. */
    static void goTo(int tx, int ty) {
        int startMap = g.map;
        for (int guard = 0; guard < 400; guard++) {
            if (g.state == Game.ST_DIALOG) { key(53); continue; }
            if (g.state != Game.ST_PLAY) return;
            if (g.map != startMap) return;
            if (g.px == tx && g.py == ty) return;
            int d = firstStep(tx, ty);
            if (d < 0) { err("no path map " + g.map + " to " + tx + "," + ty + " from " + g.px + "," + g.py); return; }
            act(d);
            if (g.hp < g.maxHp / 3) { g.potH = Math.max(g.potH, 1); key(48); }
        }
        err("goTo timeout " + tx + "," + ty + " map " + g.map);
    }

    static int firstStep(int tx, int ty) {
        int m = g.map, w = World.w(m), h = World.h(m);
        int[][] prev = new int[h][w];
        for (int[] r : prev) Arrays.fill(r, -2);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        prev[ty][tx] = -1; q.add(new int[]{tx, ty});
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int d = 0; d < 4; d++) {
                int nx = c[0] + Game.DX[d], ny = c[1] + Game.DY[d];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || prev[ny][nx] != -2) continue;
                if (nx == g.px && ny == g.py) return (d + 2) & 3;
                char t = World.MAPS[m][ny].charAt(nx);
                if (!g.heroCanEnter(t) || g.npcAt(nx, ny) >= 0) continue;
                if ((t == 'O' || t == 'X') && !(nx == tx && ny == ty)) continue;
                prev[ny][nx] = d; q.add(new int[]{nx, ny});
            }
        }
        return -1;
    }

    static void killBossOn(int map) throws Exception {
        Mob b = g.bossOnMap();
        if (b == null) { err("no boss on map " + map); return; }
        for (int i = 0; i < 300 && g.bossOnMap() != null && g.map == map; i++) {
            if (g.state == Game.ST_DIALOG) { if (i < 60) snap("bossdlg"); key(53); continue; }
            b = g.bossOnMap();
            if (b == null) break;
            if (Math.abs(b.x - g.px) + Math.abs(b.y - g.py) == 1 && b.moveT == 0) {
                int d = b.x > g.px ? 1 : b.x < g.px ? 3 : b.y > g.py ? 2 : 0;
                act(d);
                if (i == 20) snap("bossfight");
            } else {
                int d = firstStep(b.x, b.y);
                if (d < 0) { ticks(2); continue; }
                act(d);
            }
            if (g.hp < g.maxHp / 2) { g.potH = Math.max(g.potH, 1); key(48); }
        }
        if (g.bossOnMap() != null) err("boss not killed on map " + map);
        while (g.state == Game.ST_DIALOG) key(53);
    }

    static void travel(int[] route) {
        // route of map ids; walks to the exit towards the next map
        for (int i = 0; i + 1 < route.length; i++) {
            int from = route[i], to = route[i + 1];
            if (g.map != from) { err("expected map " + from + " got " + g.map); return; }
            boolean done = false;
            for (int d = 0; d < 4 && !done; d++) if (World.NEIGH[from][d] == to) {
                goTo(World.ENTRY[from][d * 2], World.ENTRY[from][d * 2 + 1]);
                act(d);
                done = true;
            }
            for (int[] w : World.WARPS) if (!done && w[0] == from && w[3] == to) { goTo(w[1], w[2]); ticks(6); done = true; }
            if (g.map != to) err("travel failed " + from + "->" + to + " now " + g.map + " at " + g.px + "," + g.py);
        }
    }

    /** Start a hero in the forest with a wolf in line, fire the skill and snapshot the flight. */
    static void rangedDemo(int h) throws Exception {
        g.newGame(h);
        while (g.state == Game.ST_DIALOG) key(53);
        g.loadMap(World.F1, 10, 6);
        g.nMobs = 0;
        g.mobs[g.nMobs++] = new Mob(1, 10, 11, 100);
        g.mobs[g.nMobs++] = new Mob(0, 12, 7, 100);
        g.calm = 0;
        key(56); ticks(5);             // step down, face down
        g.harnessKey(49); g.step(); g.harnessRelease(49);
        ticks(3); snap("skill" + h);
        for (int i = 0; i < 25; i++) { g.step(); if (g.mobs[0] != null && g.mobs[0].windup > 0) { snap("windup" + h); break; } }
    }

    static void playthrough() throws Exception {
        // cheat stats so the bot survives; logic is what we test
        g.baseAtk += 30; g.baseDef += 20; g.maxHp += 300; g.hp = g.maxHp; g.potH = 20;
        travel(new int[]{World.T0, World.F0});
        snap("field0");
        travel(new int[]{World.F0, World.D0});
        snap("mines");
        goTo(4, 9); key(52); while (g.state == Game.ST_DIALOG) key(53);
        if (!g.f(Game.F_QITEM)) err("quest item not taken");
        killBossOn(World.D0);
        if (!g.f(Game.F_SHARD0)) err("shard0 missing");
        travel(new int[]{World.D0, World.F0, World.T0});
        goTo(8, 5); key(50); while (g.state == Game.ST_DIALOG) key(53);
        if (!g.f(Game.F_QDONE) || g.wTier != 1) err("quest not completed");
        travel(new int[]{World.T0, World.F0, World.HUB});
        snap("hub");
        travel(new int[]{World.HUB, World.F1}); snap("forest");
        travel(new int[]{World.F1, World.D1}); snap("swamp");
        killBossOn(World.D1);
        travel(new int[]{World.D1, World.F1, World.T1}); snap("town1");
        travel(new int[]{World.T1, World.F1, World.HUB, World.F2}); snap("hills");
        travel(new int[]{World.F2, World.T2}); snap("town2");
        travel(new int[]{World.T2, World.D2}); snap("tower");
        killBossOn(World.D2);
        if (g.shards() != 3) err("shards " + g.shards());
        travel(new int[]{World.D2, World.T2, World.F2, World.HUB});
        goTo(10, 7); key(50);
        snap("ending");
        while (g.state == Game.ST_DIALOG) key(53);
        if (g.state != Game.ST_END) err("no ending, state " + g.state);
        snap("end");
    }
}
