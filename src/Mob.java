/** An enemy on the current map. */
public final class Mob {
    public int type, x, y, hp, maxHp, atk, def;
    public boolean boss, hurt;

    public Mob(int type, int x, int y, int scalePct) {
        this.type = type;
        this.x = x;
        this.y = y;
        int[] e = World.EN[type];
        boss = type >= World.BOSS_FIRST;
        maxHp = e[0] * scalePct / 100;
        atk = e[1] * scalePct / 100;
        def = e[2] * scalePct / 100;
        hp = maxHp;
    }

    public int behaviour() { return World.EN[type][6]; }
    public int sprite() { return World.EN[type][5]; }
    public String name() { return World.EN_NAMES[type]; }
}
