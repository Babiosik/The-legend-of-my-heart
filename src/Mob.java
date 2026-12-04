/** An enemy on the current map. Logical tile (x,y); while moving it slides from (fx,fy). */
public final class Mob {
    public int type, x, y, hp, maxHp, atk, def;
    public boolean boss, hurt;
    public int fx, fy, moveT, moveDur;   // movement animation
    public int atkCd, windup, flash;     // combat timers (ticks)

    public Mob(int type, int x, int y, int scalePct) {
        this.type = type;
        this.x = fx = x;
        this.y = fy = y;
        int[] e = World.EN[type];
        boss = type >= World.BOSS_FIRST;
        maxHp = e[0] * scalePct / 100;
        atk = e[1] * scalePct / 100;
        def = e[2] * scalePct / 100;
        hp = maxHp;
        moveDur = e[7];
        atkCd = 10;
    }

    public int behaviour() { return World.EN[type][6]; }
    public int sprite() { return World.EN[type][5]; }
    public int attackTicks() { return World.EN[type][8]; }
    public String name() { return World.EN_NAMES[type]; }
}
