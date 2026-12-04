import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Random;
import java.util.Vector;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.rms.RecordStore;

/**
 * The whole game: state machine, real-time logic and rendering.
 * Everybody still lives on a tile grid, but moves smoothly and acts on timers.
 * All logic runs in the game thread; key events are only queued.
 */
public class Game extends Canvas implements Runnable {
    // states
    static final int ST_TITLE = 0, ST_SELECT = 1, ST_DIALOG = 2, ST_PLAY = 3, ST_MENU = 4,
        ST_SHOP = 5, ST_INFO = 6, ST_END = 7;
    // actions after a dialog
    static final int A_NONE = 0, A_PLAY = 1, A_END = 2, A_RESPAWN = 3, A_TITLE = 4;
    // flags
    static final int F_SHARD0 = 0, F_SHARD1 = 1, F_SHARD2 = 2, F_HEART = 3, F_QGIVEN = 4,
        F_QITEM = 5, F_QDONE = 6, F_VELTALK = 7, F_CHEST = 16;

    static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    static final int TICK_MS = 50;

    static final String[] HERO_NAMES = {"Ярема", "Мирослава", "Северин"};
    static final String[] HERO_ROLES = {"Воїн", "Лучниця", "Маг"};
    static final String[] SKILL_NAMES = {"Вихор", "Постріл", "Вогонь"};
    static final int[] SKILL_COST = {4, 2, 3};
    static final int[] SKILL_CD = {14, 8, 10};
    static final int[] ATK_CD = {7, 8, 9};
    static final int[][] BASE = {{60, 8, 9, 4}, {46, 12, 8, 3}, {36, 20, 5, 2}};
    static final int[][] GROW = {{10, 1, 2, 2}, {7, 2, 2, 1}, {5, 4, 1, 1}};
    static final int[] WPN_BONUS = {0, 4, 8, 13};
    static final int[] ARM_BONUS = {0, 2, 5, 9};
    static final int[] WPN_PRICE = {60, 140, 300};
    static final int[] ARM_PRICE = {50, 120, 260};
    static final String[][] WPN_NAMES = {
        {"Старий меч", "Бойовий меч", "Сталевий меч", "Меч варти"},
        {"Мисливський лук", "Ясеневий лук", "Довгий лук", "Лук вітру"},
        {"Учнівський посох", "Дубовий посох", "Посох зірок", "Посох мудреця"}};
    static final String[] ARM_NAMES = {"Дорожній одяг", "Шкіряна броня", "Кольчуга", "Обладунок героя"};
    static final int POT_H = 40, POT_M = 15, POT_H_PRICE = 15, POT_M_PRICE = 20, INN_PRICE = 10;
    static final int HERO_MOVE = 4;   // ticks per tile

    /** Set by the desktop test harness: no thread, it calls step() itself. */
    public static boolean HEADLESS = false;

    final LegendMIDlet midlet;
    final Random rnd = new Random();
    Font font, bold;
    int fh;
    volatile boolean running;
    Thread thread;

    int state = ST_TITLE, sel;
    boolean hasSave;

    // hero
    int hero, map = -1, px, py, face = 2;
    int hp, maxHp, mp, maxMp, lvl, xp, gold, baseAtk, baseDef, wTier, aTier, potH, potM;
    long flags;
    int turn;                                   // ticks played
    int hfx, hfy, hMoveT;                       // hero movement animation
    int atkCd, skillCd, invuln, swingT, calm;

    // enemies
    Mob[] mobs = new Mob[32];
    int nMobs;

    // projectiles: x, y, dir, stepTicks, timer, range, dmg, halfDef, owner(0 hero,1 mob), color
    static final int MAXP = 16;
    int[][] proj = new int[MAXP][10];
    int nProj;

    // strike / whirlwind effect tiles
    int[] fxX = new int[12], fxY = new int[12];
    int nFx, fxColor, fxT;

    // floating numbers: world pixel x, y, ttl, color
    static final int MAXPOP = 10;
    int[][] pop = new int[MAXPOP][4];
    String[] popTxt = new String[MAXPOP];
    int nPop;

    String msg = "";
    int msgT;

    // input
    boolean[] held = new boolean[12];
    int lastDir = -1, tapDir = -1;
    boolean tapFire, tapSkill;
    private final int[] keyQ = new int[32];
    private int kqHead, kqTail;

    // dialog
    final Vector qSpk = new Vector(), qTxt = new Vector();
    String dSpk;
    String[] dLines;
    int dStart, dAfter;

    // menu / info
    String infoTitle;
    String[] infoLines;
    int infoScroll;
    int frame;

    public Game(LegendMIDlet m) {
        midlet = m;
        setFullScreenMode(true);
        font = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);
        bold = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_SMALL);
        fh = font.getHeight();
        hasSave = saveExists();
        updateScale();
    }

    void updateScale() {
        int s = getWidth() / 80;
        if (s < 2) s = 2;
        if (s > 4) s = 4;
        Gfx.setScale(s);
    }

    protected void sizeChanged(int w, int h) {
        updateScale();
    }

    // ======================================================================
    // loop
    // ======================================================================
    public void start() {
        if (HEADLESS || thread != null) return;
        running = true;
        thread = new Thread(this);
        thread.start();
    }

    public void stop() {
        running = false;
        thread = null;
    }

    public void run() {
        while (running) {
            long t0 = System.currentTimeMillis();
            step();
            repaint();
            serviceRepaints();
            long d = TICK_MS - (System.currentTimeMillis() - t0);
            if (d < 5) d = 5;
            try { Thread.sleep(d); } catch (InterruptedException e) { }
        }
    }

    /** One frame: process queued keys, then advance the world. */
    public void step() {
        frame++;
        int k;
        while ((k = popKey()) != Integer.MIN_VALUE) {
            if (k >= 0) press(k);
            else release(-k - 1);
        }
        if (state == ST_PLAY) tick();
    }

    private synchronized void pushKey(int v) {
        int n = (kqTail + 1) % keyQ.length;
        if (n == kqHead) return;
        keyQ[kqTail] = v;
        kqTail = n;
    }

    private synchronized int popKey() {
        if (kqHead == kqTail) return Integer.MIN_VALUE;
        int v = keyQ[kqHead];
        kqHead = (kqHead + 1) % keyQ.length;
        return v;
    }

    // ======================================================================
    // helpers
    // ======================================================================
    int rnd(int n) { return (rnd.nextInt() >>> 1) % n; }
    boolean f(int i) { return (flags & (1L << i)) != 0; }
    void setF(int i) { flags |= (1L << i); }
    int shards() { return (f(F_SHARD0) ? 1 : 0) + (f(F_SHARD1) ? 1 : 0) + (f(F_SHARD2) ? 1 : 0); }
    int atk() { return baseAtk + WPN_BONUS[wTier]; }
    int def() { return baseDef + ARM_BONUS[aTier]; }
    static int need(int l) { return 10 + l * l * 8; }
    boolean gateOpen() { return f(F_SHARD0) && f(F_SHARD1); }

    void setMsg(String s) { msg = s; msgT = 50; }

    char tile(int x, int y) {
        if (map < 0 || y < 0 || x < 0 || y >= World.h(map) || x >= World.w(map)) return 'K';
        return World.MAPS[map][y].charAt(x);
    }

    int npcAt(int x, int y) {
        for (int i = 0; i < World.NPCS.length; i++) {
            int[] n = World.NPCS[i];
            if (n[0] == map && n[1] == x && n[2] == y) return i;
        }
        return -1;
    }

    int chestAt(int x, int y) {
        for (int i = 0; i < World.CHESTS.length; i++) {
            int[] c = World.CHESTS[i];
            if (c[0] == map && c[1] == x && c[2] == y) return i;
        }
        return -1;
    }

    Mob mobAt(int x, int y) {
        for (int i = 0; i < nMobs; i++) if (mobs[i].x == x && mobs[i].y == y) return mobs[i];
        return null;
    }

    Mob bossOnMap() {
        for (int i = 0; i < nMobs; i++) if (mobs[i].boss) return mobs[i];
        return null;
    }

    boolean heroCanEnter(char t) {
        if (t == 'G') return gateOpen();
        return World.walkable(t);
    }

    boolean mobCanEnter(int x, int y) {
        char t = tile(x, y);
        if (t == 'O' || t == 'X' || t == 'G' || !World.walkable(t)) return false;
        if (x == px && y == py) return false;
        if (mobAt(x, y) != null || npcAt(x, y) >= 0) return false;
        return true;
    }

    void addFx(int x, int y) {
        if (nFx < fxX.length) { fxX[nFx] = x; fxY[nFx] = y; nFx++; }
    }

    void popup(int tx, int ty, String s, int color) {
        if (nPop >= MAXPOP) return;
        int[] p = pop[nPop];
        p[0] = tx * Gfx.TS + Gfx.TS / 2;
        p[1] = ty * Gfx.TS;
        p[2] = 14;
        p[3] = color;
        popTxt[nPop] = s;
        nPop++;
    }

    void clearInput() {
        for (int i = 0; i < held.length; i++) held[i] = false;
        tapDir = -1;
        tapFire = tapSkill = false;
    }

    // ======================================================================
    // dialog
    // ======================================================================
    public void say(String spk, String txt) {
        qSpk.addElement(spk == null ? "" : spk);
        qTxt.addElement(txt);
    }

    public void runDialog(int after) {
        dAfter = after;
        clearInput();
        state = ST_DIALOG;
        nextDialog();
    }

    void nextDialog() {
        if (qTxt.size() == 0) {
            state = ST_PLAY;
            int a = dAfter;
            dAfter = A_NONE;
            afterDialog(a);
            return;
        }
        dSpk = (String) qSpk.elementAt(0);
        String t = (String) qTxt.elementAt(0);
        qSpk.removeElementAt(0);
        qTxt.removeElementAt(0);
        dLines = wrap(t, getWidth() - 16);
        dStart = 0;
    }

    int dialogLines() {
        int n = (getHeight() / 4) / fh;
        return n < 3 ? 3 : n;
    }

    void afterDialog(int a) {
        clearInput();
        if (a == A_END) {
            state = ST_END;
            saveGame();
        } else if (a == A_RESPAWN) {
            int[] s = World.START[hero];
            hp = maxHp;
            mp = maxMp;
            gold /= 2;
            loadMap(s[0], s[1], s[2]);
            setMsg("Ти прокинувся вдома. Половину золота втрачено.");
            state = ST_PLAY;
        } else if (a == A_TITLE) {
            state = ST_TITLE;
        } else {
            state = ST_PLAY;
        }
    }

    String[] wrap(String s, int width) {
        Vector out = new Vector();
        int i = 0, n = s.length();
        String line = "";
        while (i < n) {
            int j = s.indexOf(' ', i);
            if (j < 0) j = n;
            String word = s.substring(i, j);
            String test = line.length() == 0 ? word : line + " " + word;
            if (font.stringWidth(test) > width && line.length() > 0) {
                out.addElement(line);
                line = word;
            } else {
                line = test;
            }
            i = j + 1;
        }
        if (line.length() > 0) out.addElement(line);
        String[] r = new String[out.size()];
        for (int k = 0; k < r.length; k++) r[k] = (String) out.elementAt(k);
        return r;
    }

    // ======================================================================
    // game setup
    // ======================================================================
    void newGame(int h) {
        hero = h;
        int[] b = BASE[h];
        maxHp = hp = b[0];
        maxMp = mp = b[1];
        baseAtk = b[2];
        baseDef = b[3];
        lvl = 1;
        xp = 0;
        gold = 30;
        wTier = aTier = 0;
        potH = 2;
        potM = 1;
        flags = 0;
        turn = 0;
        int[] s = World.START[h];
        loadMap(s[0], s[1], s[2]);
        Story.intro(this);
        runDialog(A_PLAY);
    }

    void loadMap(int m, int x, int y) {
        map = m;
        px = hfx = x;
        py = hfy = y;
        hMoveT = 0;
        nMobs = nProj = nFx = nPop = 0;
        invuln = 0;
        calm = 20;                       // enemies wait a moment after you arrive
        int s = shards();
        for (int i = 0; i < World.SPAWNS.length; i++) {
            int[] sp = World.SPAWNS[i];
            if (sp[0] != m) continue;
            int type = sp[3];
            int pct = 100 + 40 * s;
            if (type == 7) { if (f(F_SHARD0)) continue; pct = 100 + 30 * s; }
            if (type == 8) { if (f(F_SHARD1)) continue; pct = 100 + 30 * s; }
            if (type == 9) { if (f(F_SHARD2)) continue; pct = 100; }
            if (nMobs < mobs.length) mobs[nMobs++] = new Mob(type, sp[1], sp[2], pct);
        }
        setMsg(World.NAMES[m]);
    }

    // ======================================================================
    // real-time logic
    // ======================================================================
    void tick() {
        turn++;
        if (msgT > 0) msgT--;
        if (atkCd > 0) atkCd--;
        if (skillCd > 0) skillCd--;
        if (invuln > 0) invuln--;
        if (swingT > 0) swingT--;
        if (fxT > 0) { fxT--; if (fxT == 0) nFx = 0; }
        if (calm > 0) calm--;
        if (turn % (hero == 2 ? 20 : 40) == 0 && mp < maxMp) mp++;

        // hero movement
        if (hMoveT > 0) {
            hMoveT--;
            if (hMoveT == 0) {
                hfx = px;
                hfy = py;
                if (arrived()) return;
            }
        }
        if (hMoveT == 0) {
            int dir = -1;
            if (lastDir >= 0 && held[lastDir]) dir = lastDir;
            else for (int d = 0; d < 4; d++) if (held[d]) dir = d;
            if (dir < 0 && tapDir >= 0) dir = tapDir;
            tapDir = -1;
            if (dir >= 0) {
                heroStep(dir);
                if (state != ST_PLAY) return;
            }
        }
        // actions
        if ((tapFire || held[K_FIRE]) && atkCd == 0) attack();
        tapFire = false;
        if (tapSkill && skillCd == 0) useSkill();
        tapSkill = false;

        updateProjectiles();
        if (state != ST_PLAY) return;
        updateMobs();
        if (state != ST_PLAY) return;

        // popups
        for (int i = 0; i < nPop; i++) {
            pop[i][1]--;
            if (--pop[i][2] <= 0) {
                nPop--;
                int[] t = pop[i]; pop[i] = pop[nPop]; pop[nPop] = t;
                popTxt[i] = popTxt[nPop];
                i--;
            }
        }

        if (hp <= 0) {
            hp = 0;
            say(null, "Світ темніє... Ти падаєш без сил.");
            say(null, "Хтось із добрих людей доніс тебе додому.");
            runDialog(A_RESPAWN);
            return;
        }
        if (map == World.D2 && !f(F_VELTALK)) {
            Mob b = bossOnMap();
            if (b != null && Math.abs(b.x - px) + Math.abs(b.y - py) <= 4) {
                setF(F_VELTALK);
                Story.velimyrTalk(this);
            }
        }
    }

    /** Called when the hero finishes a step. Returns true if the map changed. */
    boolean arrived() {
        char t = tile(px, py);
        if (t == 'O' || t == 'X') {
            for (int i = 0; i < World.WARPS.length; i++) {
                int[] w = World.WARPS[i];
                if (w[0] == map && w[1] == px && w[2] == py) {
                    loadMap(w[3], w[4], w[5]);
                    return true;
                }
            }
        }
        return false;
    }

    void heroStep(int dir) {
        face = dir;
        int nx = px + DX[dir], ny = py + DY[dir];
        if (nx < 0 || ny < 0 || nx >= World.w(map) || ny >= World.h(map)) {
            int nb = World.NEIGH[map][dir];
            if (nb >= 0) {
                int opp = (dir + 2) & 3;
                loadMap(nb, World.ENTRY[nb][opp * 2], World.ENTRY[nb][opp * 2 + 1]);
            }
            return;
        }
        if (mobAt(nx, ny) != null) return;      // blocked: use 5 to strike
        int npc = npcAt(nx, ny);
        if (npc >= 0) { Story.talk(this, npc); return; }
        char t = tile(nx, ny);
        if (t == 'C') { clearInput(); openChest(chestAt(nx, ny)); return; }
        if (t == 'A') { Story.altar(this); return; }
        if (t == 'G' && !gateOpen()) { Story.gate(this); return; }
        if (!heroCanEnter(t)) return;
        hfx = px;
        hfy = py;
        px = nx;
        py = ny;
        hMoveT = HERO_MOVE;
    }

    int dmg(int a, int d) {
        int v = a - d / 2 + rnd(3) - 1;
        return v < 1 ? 1 : v;
    }

    void attack() {
        atkCd = ATK_CD[hero];
        swingT = 3;
        int tx = px + DX[face], ty = py + DY[face];
        nFx = 0;
        fxColor = 0xFFFFFF;
        addFx(tx, ty);
        fxT = 3;
        Mob m = mobAt(tx, ty);
        if (m != null) hitMob(m, dmg(atk(), m.def));
    }

    void useSkill() {
        int cost = SKILL_COST[hero];
        if (mp < cost) { setMsg("Замало мани для «" + SKILL_NAMES[hero] + "»"); return; }
        mp -= cost;
        skillCd = SKILL_CD[hero];
        if (hero == 0) {
            nFx = 0;
            fxColor = 0xF0D040;
            fxT = 5;
            swingT = 5;
            for (int dy = -1; dy <= 1; dy++)
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dy == 0) continue;
                    addFx(px + dx, py + dy);
                    Mob m = mobAt(px + dx, py + dy);
                    if (m != null) hitMob(m, dmg(atk() + 3, m.def));
                }
        } else if (hero == 1) {
            shoot(px, py, face, 2, 7, atk() + 3, false, 0, 0xF4F4F0);
        } else {
            shoot(px, py, face, 3, 6, atk() + 7 + lvl * 2, true, 0, 0xE08030);
        }
    }

    void shoot(int x, int y, int dir, int speed, int range, int dmg, boolean halfDef, int owner, int color) {
        if (nProj >= MAXP) return;
        int[] p = proj[nProj++];
        p[0] = x; p[1] = y; p[2] = dir; p[3] = speed; p[4] = speed; p[5] = range;
        p[6] = dmg; p[7] = halfDef ? 1 : 0; p[8] = owner; p[9] = color;
    }

    void updateProjectiles() {
        for (int i = 0; i < nProj; i++) {
            int[] p = proj[i];
            boolean dead = false;
            if (--p[4] <= 0) {
                p[4] = p[3];
                p[0] += DX[p[2]];
                p[1] += DY[p[2]];
                p[5]--;
                if (!World.see(tile(p[0], p[1])) || p[5] < 0) dead = true;
                else if (p[8] == 0) {
                    Mob m = mobAt(p[0], p[1]);
                    if (m != null) {
                        hitMob(m, dmg(p[6], p[7] == 1 ? m.def / 2 : m.def));
                        dead = true;
                    }
                } else if (p[0] == px && p[1] == py) {
                    hurtHero(p[6], null);
                    dead = true;
                }
            }
            if (dead) {
                nProj--;
                int[] t = proj[i]; proj[i] = proj[nProj]; proj[nProj] = t;
                i--;
            }
            if (state != ST_PLAY) return;
        }
    }

    void hitMob(Mob m, int d) {
        m.hp -= d;
        m.hurt = true;
        m.flash = 3;
        popup(m.x, m.y, String.valueOf(d), 0xF4F4F0);
        if (m.hp > 0) return;
        // killed
        for (int i = 0; i < nMobs; i++) {
            if (mobs[i] == m) {
                mobs[i] = mobs[nMobs - 1];
                mobs[--nMobs] = null;
                break;
            }
        }
        int[] e = World.EN[m.type];
        int scale = m.boss ? 100 : 100 + 40 * shards();
        int gx = e[3] * scale / 100, gg = e[4] * scale / 100 + rnd(3);
        xp += gx;
        gold += gg;
        String s = m.name() + " переможений! +" + gx + " досв.";
        if (!m.boss && rnd(12) == 0) { potH++; s = s + " Зілля!"; }
        setMsg(s);
        checkLevel();
        if (m.boss) Story.bossDefeated(this, m.type - World.BOSS_FIRST);
    }

    void hurtHero(int a, Mob from) {
        if (invuln > 0) return;
        int d = dmg(a, def());
        hp -= d;
        invuln = 12;
        popup(px, py, "-" + d, 0xFF5050);
        if (from != null) setMsg(from.name() + " б'є: -" + d);
    }

    void checkLevel() {
        while (xp >= need(lvl)) {
            xp -= need(lvl);
            lvl++;
            int[] g = GROW[hero];
            maxHp += g[0];
            maxMp += g[1];
            baseAtk += g[2];
            baseDef += g[3];
            hp = maxHp;
            mp = maxMp;
            setMsg("Новий рівень: " + lvl + "!");
            popup(px, py, "РІВЕНЬ!", 0xF0D040);
        }
    }

    void updateMobs() {
        for (int i = 0; i < nMobs; i++) {
            Mob m = mobs[i];
            if (m.flash > 0) m.flash--;
            if (m.atkCd > 0) m.atkCd--;
            if (m.moveT > 0) {
                m.moveT--;
                if (m.moveT == 0) { m.fx = m.x; m.fy = m.y; }
                continue;
            }
            if (calm > 0) continue;
            if (map == World.D2 && m.boss && !f(F_VELTALK)) continue;
            int dx = px - m.x, dy = py - m.y;
            int d = Math.abs(dx) + Math.abs(dy);
            // wind-up then strike: you can step away to dodge
            if (m.windup > 0) {
                if (--m.windup == 0) {
                    if (d == 1) hurtHero(m.atk, m);
                    m.atkCd = m.attackTicks();
                }
                continue;
            }
            if (d == 1) {
                if (m.atkCd == 0) m.windup = 6;
                continue;
            }
            int b = m.behaviour();
            if (b == 3 && d <= 6 && (dx == 0 || dy == 0) && m.atkCd == 0 && clearLine(m.x, m.y)) {
                int dir = dx > 0 ? 1 : dx < 0 ? 3 : dy > 0 ? 2 : 0;
                shoot(m.x, m.y, dir, m.type == 9 ? 2 : 3, 7, m.atk - 2, false, 1,
                    m.type == 9 ? 0x70D8E8 : 0x98D868);
                m.atkCd = m.attackTicks() + 6;
                continue;
            }
            int range = m.boss ? 9 : 6;
            if (b == 1 && rnd(2) == 0) randomStep(m);
            else if (d <= range) stepToward(m, dx, dy);
            else if (rnd(25) == 0) randomStep(m);
        }
    }

    boolean clearLine(int x, int y) {
        int sx = px > x ? 1 : (px < x ? -1 : 0), sy = py > y ? 1 : (py < y ? -1 : 0);
        x += sx;
        y += sy;
        while (x != px || y != py) {
            if (!World.see(tile(x, y)) || mobAt(x, y) != null) return false;
            x += sx;
            y += sy;
        }
        return true;
    }

    void stepToward(Mob m, int dx, int dy) {
        int sx = dx > 0 ? 1 : (dx < 0 ? -1 : 0), sy = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        boolean xFirst = Math.abs(dx) >= Math.abs(dy);
        if (xFirst) {
            if (sx != 0 && tryMove(m, sx, 0)) return;
            if (sy != 0 && tryMove(m, 0, sy)) return;
        } else {
            if (sy != 0 && tryMove(m, 0, sy)) return;
            if (sx != 0 && tryMove(m, sx, 0)) return;
        }
        if (rnd(3) == 0) randomStep(m);
    }

    void randomStep(Mob m) {
        int d = rnd(4);
        tryMove(m, DX[d], DY[d]);
    }

    boolean tryMove(Mob m, int dx, int dy) {
        if (!mobCanEnter(m.x + dx, m.y + dy)) return false;
        m.fx = m.x;
        m.fy = m.y;
        m.x += dx;
        m.y += dy;
        m.moveT = m.moveDur;
        return true;
    }

    void openChest(int id) {
        if (id < 0) return;
        if (f(F_CHEST + id)) { setMsg("Скриня порожня"); return; }
        setF(F_CHEST + id);
        int[] c = World.CHESTS[id];
        int v = c[4];
        switch (c[3]) {
            case 0: gold += v; setMsg("Знайдено " + v + " золота"); break;
            case 1: potH += v; setMsg("Знайдено зілля здоров'я: " + v); break;
            case 2: potM += v; setMsg("Знайдено зілля мани: " + v); break;
            case 3:
                if (v == hero) {
                    setF(F_QITEM);
                    Story.questItem(this);
                } else {
                    gold += 60;
                    setMsg("Знайдено 60 золота");
                }
                break;
            case 4:
                if (aTier < 3) { aTier++; setMsg("Нова броня: " + ARM_NAMES[aTier] + "!"); }
                else { gold += 100; setMsg("Знайдено 100 золота"); }
                break;
        }
    }

    void drinkH() {
        if (potH <= 0) { setMsg("Немає зілля здоров'я"); return; }
        if (hp >= maxHp) { setMsg("Здоров'я повне"); return; }
        potH--;
        hp += POT_H;
        if (hp > maxHp) hp = maxHp;
        popup(px, py, "+" + POT_H, 0x60E060);
        setMsg("Ти випив зілля здоров'я");
    }

    void drinkM() {
        if (potM <= 0) { setMsg("Немає зілля мани"); return; }
        if (mp >= maxMp) { setMsg("Мана повна"); return; }
        potM--;
        mp += POT_M;
        if (mp > maxMp) mp = maxMp;
        setMsg("Ти випив зілля мани");
    }

    public void inn() {
        boolean home = map == World.START[hero][0];
        if (gold < INN_PRICE && !home) {
            say("Корчмар", "Ночівля коштує " + INN_PRICE + " золотих. Приходь, коли матимеш гроші.");
            runDialog(A_NONE);
            return;
        }
        if (!home) gold -= INN_PRICE;
        hp = maxHp;
        mp = maxMp;
        saveGame();
        say(null, "Ти добре виспався. Сили відновлено. Гру збережено.");
        runDialog(A_NONE);
    }

    // ======================================================================
    // shop
    // ======================================================================
    public void openShop() {
        clearInput();
        sel = 0;
        state = ST_SHOP;
    }

    String[] shopItems() {
        String[] s = new String[5];
        s[0] = "Зілля здоров'я — " + POT_H_PRICE + "з";
        s[1] = "Зілля мани — " + POT_M_PRICE + "з";
        s[2] = wTier < 3 ? WPN_NAMES[hero][wTier + 1] + " — " + WPN_PRICE[wTier] + "з" : "Зброя: найкраща";
        s[3] = aTier < 3 ? ARM_NAMES[aTier + 1] + " — " + ARM_PRICE[aTier] + "з" : "Броня: найкраща";
        s[4] = "Вийти";
        return s;
    }

    void buy(int i) {
        if (i == 4) { state = ST_PLAY; return; }
        int price;
        if (i == 0) price = POT_H_PRICE;
        else if (i == 1) price = POT_M_PRICE;
        else if (i == 2) { if (wTier >= 3) return; price = WPN_PRICE[wTier]; }
        else { if (aTier >= 3) return; price = ARM_PRICE[aTier]; }
        if (gold < price) { setMsg("Не вистачає золота"); return; }
        gold -= price;
        if (i == 0) potH++;
        else if (i == 1) potM++;
        else if (i == 2) wTier++;
        else aTier++;
        setMsg("Куплено!");
    }

    // ======================================================================
    // info screens
    // ======================================================================
    void showInfo(String title, String[] paragraphs) {
        Vector v = new Vector();
        for (int i = 0; i < paragraphs.length; i++) {
            String[] w = wrap(paragraphs[i], getWidth() - 16);
            for (int k = 0; k < w.length; k++) v.addElement(w[k]);
        }
        infoLines = new String[v.size()];
        for (int k = 0; k < infoLines.length; k++) infoLines[k] = (String) v.elementAt(k);
        infoTitle = title;
        infoScroll = 0;
        state = ST_INFO;
    }

    static final String CONTROLS = "Керування: 2/4/6/8 або джойстик — рух. 5 — удар (можна тримати). "
        + "1 або 3 — вміння. 0 — зілля здоров'я. * — зілля мани. # або софт-клавіша — меню.";

    void showStatus() {
        String[] p = {
            HERO_NAMES[hero] + " — " + HERO_ROLES[hero] + ", рівень " + lvl,
            "Здоров'я: " + hp + "/" + maxHp + "   Мана: " + mp + "/" + maxMp,
            "Атака: " + atk() + "   Захист: " + def(),
            "Досвід: " + xp + "/" + need(lvl),
            "Золото: " + gold,
            "Зброя: " + WPN_NAMES[hero][wTier],
            "Броня: " + ARM_NAMES[aTier],
            "Зілля: здоров'я " + potH + ", мани " + potM,
            "Вміння: «" + SKILL_NAMES[hero] + "», " + SKILL_COST[hero] + " мани",
            "Уламки Серця: " + shards() + "/3",
            " ",
            CONTROLS
        };
        showInfo("Статус", p);
    }

    // ======================================================================
    // save / load
    // ======================================================================
    static final String RS = "LegendOfMyHeart";

    boolean saveExists() {
        try {
            RecordStore rs = RecordStore.openRecordStore(RS, false);
            boolean e = rs.getNumRecords() > 0;
            rs.closeRecordStore();
            return e;
        } catch (Exception e) {
            return false;
        }
    }

    void saveGame() {
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(bo);
            o.writeInt(1);
            int[] v = {hero, map, px, py, hp, maxHp, mp, maxMp, lvl, xp, gold, baseAtk, baseDef,
                wTier, aTier, potH, potM, turn};
            for (int i = 0; i < v.length; i++) o.writeInt(v[i]);
            o.writeLong(flags);
            o.flush();
            byte[] b = bo.toByteArray();
            RecordStore rs = RecordStore.openRecordStore(RS, true);
            if (rs.getNumRecords() == 0) rs.addRecord(b, 0, b.length);
            else rs.setRecord(1, b, 0, b.length);
            rs.closeRecordStore();
            hasSave = true;
        } catch (Exception e) {
            setMsg("Помилка збереження");
        }
    }

    boolean loadGame() {
        try {
            RecordStore rs = RecordStore.openRecordStore(RS, false);
            byte[] b = rs.getRecord(1);
            rs.closeRecordStore();
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
            in.readInt();
            hero = in.readInt();
            int m = in.readInt(), x = in.readInt(), y = in.readInt();
            hp = in.readInt(); maxHp = in.readInt(); mp = in.readInt(); maxMp = in.readInt();
            lvl = in.readInt(); xp = in.readInt(); gold = in.readInt();
            baseAtk = in.readInt(); baseDef = in.readInt();
            wTier = in.readInt(); aTier = in.readInt(); potH = in.readInt(); potM = in.readInt();
            turn = in.readInt();
            flags = in.readLong();
            loadMap(m, x, y);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ======================================================================
    // input
    // ======================================================================
    static final int K_NONE = -1, K_UP = 0, K_RIGHT = 1, K_DOWN = 2, K_LEFT = 3, K_FIRE = 4,
        K_MENU = 5, K_POT_H = 6, K_POT_M = 7, K_BACK = 8, K_SKILL = 9;

    int decode(int k) {
        switch (k) {
            case KEY_NUM2: return K_UP;
            case KEY_NUM8: return K_DOWN;
            case KEY_NUM4: return K_LEFT;
            case KEY_NUM6: return K_RIGHT;
            case KEY_NUM5: return K_FIRE;
            case KEY_NUM1: case KEY_NUM3: case KEY_NUM7: case KEY_NUM9: return K_SKILL;
            case KEY_NUM0: return K_POT_H;
            case KEY_STAR: return K_POT_M;
            case KEY_POUND: return K_MENU;
            case -6: case -21: case 21: case -202: return K_MENU;          // left soft keys
            case -7: case -22: case 22: case -203: case -8: return K_BACK; // right soft / clear
        }
        int ga = 0;
        try { ga = getGameAction(k); } catch (Exception e) { ga = 0; }
        switch (ga) {
            case UP: return K_UP;
            case DOWN: return K_DOWN;
            case LEFT: return K_LEFT;
            case RIGHT: return K_RIGHT;
            case FIRE: return K_FIRE;
        }
        return K_NONE;
    }

    protected void keyPressed(int k) {
        int c = decode(k);
        if (c != K_NONE) pushKey(c);
    }

    protected void keyReleased(int k) {
        int c = decode(k);
        if (c != K_NONE) pushKey(-c - 1);
    }

    protected void keyRepeated(int k) {
        int c = decode(k);
        if (state != ST_PLAY && (c == K_UP || c == K_DOWN)) pushKey(c);
    }

    void release(int c) {
        if (c >= 0 && c < held.length) held[c] = false;
    }

    void press(int c) {
        switch (state) {
            case ST_TITLE: titleKey(c); break;
            case ST_SELECT: selectKey(c); break;
            case ST_DIALOG:
                if (c == K_FIRE || c == K_MENU || c == K_BACK) {
                    dStart += dialogLines();
                    if (dStart >= dLines.length) nextDialog();
                }
                break;
            case ST_PLAY: playKey(c); break;
            case ST_MENU: menuKey(c); break;
            case ST_SHOP:
                if (c == K_UP) sel = (sel + 4) % 5;
                else if (c == K_DOWN) sel = (sel + 1) % 5;
                else if (c == K_FIRE) buy(sel);
                else if (c == K_MENU || c == K_BACK) state = ST_PLAY;
                break;
            case ST_INFO:
                int page = infoPage();
                if (c == K_UP) { if (infoScroll > 0) infoScroll--; }
                else if (c == K_DOWN) { if (infoScroll + page < infoLines.length) infoScroll++; }
                else if (c == K_FIRE || c == K_MENU || c == K_BACK) state = ST_MENU;
                break;
            case ST_END:
                if (c == K_FIRE) { state = ST_TITLE; sel = 0; map = -1; }
                break;
        }
    }

    String[] titleItems() {
        if (hasSave) return new String[] {"Продовжити", "Нова гра", "Вихід"};
        return new String[] {"Нова гра", "Вихід"};
    }

    void titleKey(int c) {
        String[] it = titleItems();
        if (c == K_UP) sel = (sel + it.length - 1) % it.length;
        else if (c == K_DOWN) sel = (sel + 1) % it.length;
        else if (c == K_FIRE) {
            String s = it[sel];
            if (s.equals("Продовжити")) {
                if (loadGame()) { state = ST_PLAY; clearInput(); setMsg("Гру завантажено"); }
                else hasSave = false;
            } else if (s.equals("Нова гра")) {
                state = ST_SELECT;
                sel = 0;
            } else {
                midlet.quit();
            }
        }
    }

    void selectKey(int c) {
        if (c == K_LEFT || c == K_UP) sel = (sel + 2) % 3;
        else if (c == K_RIGHT || c == K_DOWN) sel = (sel + 1) % 3;
        else if (c == K_FIRE) newGame(sel);
        else if (c == K_BACK || c == K_MENU) { state = ST_TITLE; sel = 0; }
    }

    void playKey(int c) {
        if (c >= K_UP && c <= K_LEFT) {
            held[c] = true;
            lastDir = c;
            tapDir = c;
            return;
        }
        switch (c) {
            case K_FIRE: held[K_FIRE] = true; tapFire = true; break;
            case K_SKILL: tapSkill = true; break;
            case K_POT_H: drinkH(); break;
            case K_POT_M: drinkM(); break;
            case K_MENU: case K_BACK: clearInput(); state = ST_MENU; sel = 0; break;
        }
    }

    static final String[] MENU = {"Продовжити", "Статус", "Журнал", "Зілля здоров'я", "Зілля мани",
        "Зберегти гру", "Головне меню"};

    void menuKey(int c) {
        if (c == K_UP) sel = (sel + MENU.length - 1) % MENU.length;
        else if (c == K_DOWN) sel = (sel + 1) % MENU.length;
        else if (c == K_BACK) state = ST_PLAY;
        else if (c == K_FIRE) {
            switch (sel) {
                case 0: state = ST_PLAY; break;
                case 1: showStatus(); break;
                case 2: showInfo("Журнал", Story.journal(this)); break;
                case 3: state = ST_PLAY; drinkH(); break;
                case 4: state = ST_PLAY; drinkM(); break;
                case 5: saveGame(); state = ST_PLAY; setMsg("Гру збережено"); break;
                case 6: state = ST_TITLE; sel = 0; map = -1; break;
            }
        }
    }

    // ======================================================================
    // rendering
    // ======================================================================
    protected void paint(Graphics g) {
        int W = getWidth(), H = getHeight();
        g.setFont(font);
        switch (state) {
            case ST_TITLE: drawTitle(g, W, H); break;
            case ST_SELECT: drawSelect(g, W, H); break;
            case ST_END: drawEnd(g, W, H); break;
            case ST_DIALOG:
                if (map >= 0) drawPlay(g, W, H); else fill(g, 0x101018, 0, 0, W, H);
                drawDialog(g, W, H);
                break;
            case ST_PLAY: drawPlay(g, W, H); break;
            case ST_MENU: drawPlay(g, W, H); drawList(g, W, H, "Меню", MENU, sel); break;
            case ST_SHOP:
                drawPlay(g, W, H);
                drawList(g, W, H, "Крамниця  (у тебе " + gold + "з)", shopItems(), sel);
                break;
            case ST_INFO: drawInfo(g, W, H); break;
        }
    }

    static void fill(Graphics g, int c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    void text(Graphics g, String s, int x, int y, int c) {
        g.setColor(0x000000);
        g.drawString(s, x + 1, y + 1, Graphics.TOP | Graphics.LEFT);
        g.setColor(c);
        g.drawString(s, x, y, Graphics.TOP | Graphics.LEFT);
    }

    void textC(Graphics g, String s, int cx, int y, int c) {
        text(g, s, cx - g.getFont().stringWidth(s) / 2, y, c);
    }

    void heart(Graphics g, int cx, int cy, int r, int c) {
        g.setColor(c);
        g.fillArc(cx - 2 * r, cy - r, 2 * r + 1, 2 * r, 0, 180);
        g.fillArc(cx - 1, cy - r, 2 * r + 1, 2 * r, 0, 180);
        g.fillTriangle(cx - 2 * r, cy, cx + 2 * r, cy, cx, cy + 2 * r + r / 2);
    }

    void drawBackdrop(Graphics g, int W, int H) {
        for (int y = 0; y < H; y += 4) {
            int t = y * 255 / H;
            int r = 20 + t / 6, gg = 12 + t / 10, b = 40 + t / 5;
            g.setColor((r << 16) | (gg << 8) | b);
            g.fillRect(0, y, W, 4);
        }
        int seed = 7;
        g.setColor(0xC8C8E0);
        for (int i = 0; i < 40; i++) {
            seed = seed * 1103515245 + 12345;
            int x = ((seed >>> 8) & 0xFFFF) % W;
            seed = seed * 1103515245 + 12345;
            int y = ((seed >>> 8) & 0xFFFF) % (H / 2);
            g.fillRect(x, y, 1, 1);
        }
    }

    void drawTitle(Graphics g, int W, int H) {
        drawBackdrop(g, W, H);
        int r = W / 14;
        int beat = (frame % 24) < 3 ? 2 : 0;    // heartbeat
        heart(g, W / 2, H / 4 - r, r + 2 + beat, 0x781C1C);
        heart(g, W / 2, H / 4 - r, r + beat, 0xD03838);
        g.setFont(bold);
        textC(g, "ЛЕГЕНДА", W / 2, H / 4 + r * 2, 0xF0D040);
        textC(g, "МОГО СЕРЦЯ", W / 2, H / 4 + r * 2 + fh + 2, 0xF0D040);
        g.setFont(font);
        String[] it = titleItems();
        int y = H / 2 + fh;
        for (int i = 0; i < it.length; i++) {
            int c = i == sel ? 0xF0D040 : 0xC8C8C8;
            String s = i == sel ? "> " + it[i] + " <" : it[i];
            textC(g, s, W / 2, y + i * (fh + 6), c);
        }
        textC(g, "5 — вибір", W / 2, H - fh - 4, 0x949494);
    }

    void drawSelect(Graphics g, int W, int H) {
        drawBackdrop(g, W, H);
        g.setFont(bold);
        textC(g, "Обери героя", W / 2, 6, 0xF0D040);
        g.setFont(font);
        Image p = Gfx.portrait(sel);
        int py0 = 10 + fh + 6;
        g.setColor(0x2A2A40);
        g.fillRect(W / 2 - 26, py0 - 2, 52, 44);
        g.drawImage(p, W / 2 - 20, py0, Graphics.TOP | Graphics.LEFT);
        g.setColor(0xF0D040);
        int ay = py0 + 20;
        g.fillTriangle(12, ay, 22, ay - 8, 22, ay + 8);
        g.fillTriangle(W - 12, ay, W - 22, ay - 8, W - 22, ay + 8);
        int y = py0 + 48;
        g.setFont(bold);
        textC(g, HERO_NAMES[sel] + " — " + HERO_ROLES[sel], W / 2, y, 0xF4F4F0);
        g.setFont(font);
        y += fh + 4;
        String[] lines = wrap(Story.HERO_DESC[sel], W - 16);
        for (int i = 0; i < lines.length && y < H - 2 * fh; i++) {
            text(g, lines[i], 8, y, 0xC8C8C8);
            y += fh;
        }
        textC(g, "<  >  вибір    5 — почати", W / 2, H - fh - 4, 0x949494);
    }

    void drawEnd(Graphics g, int W, int H) {
        drawBackdrop(g, W, H);
        heart(g, W / 2, H / 3 - 10, W / 12, 0xD03838);
        g.setFont(bold);
        textC(g, "КІНЕЦЬ", W / 2, H / 3 + W / 6, 0xF0D040);
        g.setFont(font);
        textC(g, HERO_NAMES[hero] + ", рівень " + lvl, W / 2, H / 2 + fh, 0xF4F4F0);
        textC(g, "Час у грі: " + (turn / 1200) + " хв", W / 2, H / 2 + fh * 2 + 2, 0xC8C8C8);
        textC(g, "Дякуємо за гру!", W / 2, H / 2 + fh * 4, 0xF4F4F0);
        textC(g, "5 — у головне меню", W / 2, H - fh - 4, 0x949494);
    }

    /** sub-tile pixel offset of something sliding from 'from' to 'to' */
    static int slide(int from, int to, int t, int dur, int ts) {
        return (from - to) * ts * t / dur;
    }

    void drawPlay(Graphics g, int W, int H) {
        final int TS = Gfx.TS;
        final int TL = Graphics.TOP | Graphics.LEFT;
        int hudH = fh + 4, msgH = fh + 4;
        int vy = hudH, vh = H - hudH - msgH;
        int mw = World.w(map), mh = World.h(map);
        int ground = World.GROUND[map];

        // hero world pixel position
        int hwx = px * TS + slide(hfx, px, hMoveT, HERO_MOVE, TS);
        int hwy = py * TS + slide(hfy, py, hMoveT, HERO_MOVE, TS);

        int camX = hwx + TS / 2 - W / 2;
        int camY = hwy + TS / 2 - vh / 2;
        if (mw * TS <= W) camX = -(W - mw * TS) / 2;
        else { if (camX < 0) camX = 0; if (camX > mw * TS - W) camX = mw * TS - W; }
        if (mh * TS <= vh) camY = -(vh - mh * TS) / 2;
        else { if (camY < 0) camY = 0; if (camY > mh * TS - vh) camY = mh * TS - vh; }
        int ox = -camX, oy = vy - camY;

        g.setClip(0, vy, W, vh);
        fill(g, 0x000000, 0, vy, W, vh);
        int tx0 = camX < 0 ? 0 : camX / TS, ty0 = camY < 0 ? 0 : camY / TS;
        int tx1 = (camX + W) / TS, ty1 = (camY + vh) / TS;
        if (tx1 >= mw) tx1 = mw - 1;
        if (ty1 >= mh) ty1 = mh - 1;
        for (int ty = ty0; ty <= ty1; ty++) {
            String row = World.MAPS[map][ty];
            for (int tx = tx0; tx <= tx1; tx++) {
                char ch = row.charAt(tx);
                if (ch == 'C' && f(F_CHEST + chestAt(tx, ty))) ch = 'c';
                else if (ch == 'G' && gateOpen()) ch = ',';
                g.drawImage(Gfx.tile(ch, ground), tx * TS + ox, ty * TS + oy, TL);
            }
        }
        // npcs
        for (int i = 0; i < World.NPCS.length; i++) {
            int[] n = World.NPCS[i];
            if (n[0] != map) continue;
            g.drawImage(Gfx.sprite(n[3], n[1] > px), n[1] * TS + ox, n[2] * TS + oy, TL);
        }
        // enemies
        for (int i = 0; i < nMobs; i++) {
            Mob m = mobs[i];
            int sx = m.x * TS + slide(m.fx, m.x, m.moveT, m.moveDur, TS) + ox;
            int sy = m.y * TS + slide(m.fy, m.y, m.moveT, m.moveDur, TS) + oy;
            if (m.moveT > m.moveDur / 2) sy--;          // little hop
            boolean mir = m.x > px;
            g.drawImage(m.flash > 0 ? Gfx.flash(m.sprite(), mir) : Gfx.sprite(m.sprite(), mir), sx, sy, TL);
            if (m.windup > 0) {                          // telegraph the strike
                g.setColor((m.windup & 1) == 0 ? 0xF0D040 : 0xD03838);
                g.drawRect(sx, sy, TS - 1, TS - 1);
            } else if (m.boss) {
                g.setColor(0x781C1C);
                g.drawRect(sx, sy, TS - 1, TS - 1);
            }
            if (m.hurt && !m.boss) {
                fill(g, 0x000000, sx, sy - 3, TS, 3);
                fill(g, 0xD03838, sx + 1, sy - 2, (TS - 2) * m.hp / m.maxHp, 1);
            }
        }
        // hero
        int hx = hwx + ox, hy = hwy + oy;
        if (hMoveT > HERO_MOVE / 2) hy--;
        if (invuln == 0 || (invuln & 2) == 0)
            g.drawImage(Gfx.sprite(hero, face == 3), hx, hy, TL);
        // facing marker
        g.setColor(0xF0D040);
        int cx = hx + TS / 2, cy = hy + TS / 2;
        if (face == 0) g.fillTriangle(cx - 3, hy - 1, cx + 3, hy - 1, cx, hy - 4);
        else if (face == 2) g.fillTriangle(cx - 3, hy + TS, cx + 3, hy + TS, cx, hy + TS + 3);
        else if (face == 1) g.fillTriangle(hx + TS, cy - 3, hx + TS, cy + 3, hx + TS + 3, cy);
        else g.fillTriangle(hx - 1, cy - 3, hx - 1, cy + 3, hx - 4, cy);
        // strike / whirlwind effect
        if (fxT > 0) {
            g.setColor(fxColor);
            int k = TS / 5;
            for (int i = 0; i < nFx; i++) {
                int ex = fxX[i] * TS + ox, ey = fxY[i] * TS + oy;
                g.drawLine(ex + k, ey + k, ex + TS - k, ey + TS - k);
                g.drawLine(ex + k + 1, ey + k, ex + TS - k + 1, ey + TS - k);
                g.drawLine(ex + TS - k, ey + k, ex + k, ey + TS - k);
            }
        }
        // projectiles
        for (int i = 0; i < nProj; i++) {
            int[] p = proj[i];
            // slide from the previous tile towards the current one
            int ppx = p[0] * TS - DX[p[2]] * TS * p[4] / p[3] + TS / 2 + ox;
            int ppy = p[1] * TS - DY[p[2]] * TS * p[4] / p[3] + TS / 2 + oy;
            g.setColor(p[9]);
            if (p[8] == 0 && hero == 1) {                // arrow
                int lx = DX[p[2]] * TS / 3, ly = DY[p[2]] * TS / 3;
                int ax = ly != 0 ? 1 : 0, ay = lx != 0 ? 1 : 0;
                g.drawLine(ppx - lx, ppy - ly, ppx + lx, ppy + ly);
                g.drawLine(ppx - lx + ax, ppy - ly + ay, ppx + lx + ax, ppy + ly + ay);
            } else {                                     // orb
                int r = TS / 5;
                g.fillArc(ppx - r, ppy - r, r * 2, r * 2, 0, 360);
                g.setColor(0xF4F4F0);
                g.fillRect(ppx - 1, ppy - 1, 2, 2);
            }
        }
        // floating numbers
        for (int i = 0; i < nPop; i++) {
            int[] p = pop[i];
            textC(g, popTxt[i], p[0] + ox, p[1] + oy - fh / 2, p[3]);
        }
        // boss bar
        Mob b = bossOnMap();
        if (b != null && Math.abs(b.x - px) + Math.abs(b.y - py) <= 8) {
            int bw = W - 20;
            fill(g, 0x000000, 9, vy + 3, bw + 2, fh + 6);
            fill(g, 0x781C1C, 10, vy + 4, bw, fh + 4);
            fill(g, 0xD03838, 10, vy + 4, bw * b.hp / b.maxHp, fh + 4);
            textC(g, b.name(), W / 2, vy + 6, 0xF4F4F0);
        }
        g.setClip(0, 0, W, H);

        // HUD
        fill(g, 0x101018, 0, 0, W, hudH);
        int bw = W * 3 / 10;
        bar(g, 2, 2, bw, fh, hp, maxHp, 0xD03838, 0x501818);
        bar(g, bw + 6, 2, bw * 2 / 3, fh, mp, maxMp, 0x3868D8, 0x1C2C58);
        String info = "Р" + lvl + " " + gold + "з";
        text(g, info, W - font.stringWidth(info) - 3, 2, 0xF0D040);
        // message line + skill readiness
        fill(g, 0x101018, 0, H - msgH, W, msgH);
        int sw = W / 8, sx0 = W - sw - 3, sy0 = H - msgH + 3;
        fill(g, 0x303048, sx0, sy0, sw, fh - 2);
        if (mp >= SKILL_COST[hero]) fill(g, 0x70D8E8, sx0, sy0, sw - sw * skillCd / SKILL_CD[hero], fh - 2);
        g.setClip(0, H - msgH, sx0 - 2, msgH);
        if (msgT > 0 && msg.length() > 0) text(g, msg, 3, H - msgH + 2, 0xF4F4F0);
        else text(g, World.NAMES[map], 3, H - msgH + 2, 0x949494);
        g.setClip(0, 0, W, H);
    }

    void bar(Graphics g, int x, int y, int w, int h, int v, int max, int c, int bg) {
        fill(g, bg, x, y, w, h);
        int f = max > 0 ? w * (v < 0 ? 0 : v) / max : 0;
        fill(g, c, x, y, f, h);
        String s = v + "/" + max;
        textC(g, s, x + w / 2, y, 0xF4F4F0);
    }

    void panel(Graphics g, int x, int y, int w, int h) {
        fill(g, 0xF4F4F0, x, y, w, h);
        fill(g, 0x1C2C78, x + 1, y + 1, w - 2, h - 2);
        g.setColor(0x3868D8);
        g.drawRect(x + 2, y + 2, w - 5, h - 5);
    }

    void drawDialog(Graphics g, int W, int H) {
        int n = dialogLines();
        boolean hasSpk = dSpk != null && dSpk.length() > 0;
        int bh = (n + (hasSpk ? 1 : 0)) * fh + 14;
        int y = H - bh - 2;
        panel(g, 2, y, W - 4, bh);
        int ty = y + 6;
        if (hasSpk) {
            g.setFont(bold);
            text(g, dSpk, 8, ty, 0xF0D040);
            g.setFont(font);
            ty += fh;
        }
        for (int i = 0; i < n && dStart + i < dLines.length; i++) {
            text(g, dLines[dStart + i], 8, ty + i * fh, 0xF4F4F0);
        }
        g.setColor(0xF0D040);
        int ax = W - 14, ay = H - 12;
        g.fillTriangle(ax, ay, ax + 8, ay, ax + 4, ay + 5);
    }

    void drawList(Graphics g, int W, int H, String title, String[] items, int s) {
        int lh = fh + 4;
        int bh = (items.length + 1) * lh + 12;
        int y = (H - bh) / 2;
        panel(g, 6, y, W - 12, bh);
        g.setFont(bold);
        textC(g, title, W / 2, y + 6, 0xF0D040);
        g.setFont(font);
        for (int i = 0; i < items.length; i++) {
            int iy = y + 6 + (i + 1) * lh;
            if (i == s) fill(g, 0x3868D8, 10, iy - 1, W - 20, lh - 1);
            String t = items[i];
            if (i == 3 && items == MENU) t = t + " (" + potH + ")";
            if (i == 4 && items == MENU) t = t + " (" + potM + ")";
            text(g, t, 16, iy + 1, i == s ? 0xFFFFFF : 0xC8C8C8);
        }
    }

    int infoPage() { return (getHeight() - fh * 3 - 16) / fh; }

    void drawInfo(Graphics g, int W, int H) {
        panel(g, 0, 0, W, H);
        g.setFont(bold);
        textC(g, infoTitle, W / 2, 6, 0xF0D040);
        g.setFont(font);
        int page = infoPage();
        for (int i = 0; i < page && infoScroll + i < infoLines.length; i++) {
            text(g, infoLines[infoScroll + i], 8, 8 + fh + 6 + i * fh, 0xF4F4F0);
        }
        String hint = infoLines.length > page ? "2/8 — гортати   5 — назад" : "5 — назад";
        textC(g, hint, W / 2, H - fh - 6, 0x949494);
    }
}
