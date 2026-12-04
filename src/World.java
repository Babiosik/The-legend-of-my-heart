/**
 * World data: maps, links, NPCs, chests, enemies.
 *
 * Tiles:  . grass   , path   ~ water   _ floor   m marsh   # stone wall
 *         H house   ^ roof   D door    = bridge  K void    T tree
 *         f flowers R rock   C chest   O entrance X exit stairs
 *         A altar   G seal gate
 */
public final class World {
    public static final int HUB = 0, T0 = 1, F0 = 2, D0 = 3, T1 = 4, F1 = 5, D1 = 6,
        T2 = 7, F2 = 8, D2 = 9;

    public static final String[] NAMES = {
        "Перехрестя", "Сторожа", "Кам'яний шлях", "Старі копальні",
        "Вербівка", "Сивий ліс", "Гниле болото",
        "Білоград", "Вітряні пагорби", "Вежа Велимира"
    };

    /** 0 grass, 1 dungeon floor, 2 marsh */
    public static final int[] GROUND = {0, 0, 0, 1, 0, 0, 2, 0, 0, 1};

    /** neighbours by side: N, E, S, W (-1 = none) */
    public static final int[][] NEIGH = {
        {-1, F2, F1, F0},   // HUB
        {-1, F0, -1, -1},   // T0
        {-1, HUB, -1, T0},  // F0
        {-1, -1, -1, -1},   // D0
        {F1, -1, -1, -1},   // T1
        {HUB, -1, T1, -1},  // F1
        {-1, -1, -1, -1},   // D1
        {-1, -1, -1, F2},   // T2
        {-1, T2, -1, HUB},  // F2
        {-1, -1, -1, -1}    // D2
    };

    /** entry point when arriving from side N,E,S,W: x,y pairs */
    public static final int[][] ENTRY = {
        {0, 0, 19, 9, 10, 19, 0, 9},  // HUB
        {0, 0, 14, 9, 0, 0, 0, 0},    // T0
        {0, 0, 19, 9, 0, 0, 0, 9},    // F0
        {0, 0, 0, 0, 0, 0, 0, 0},
        {7, 0, 0, 0, 0, 0, 0, 0},     // T1
        {10, 0, 0, 0, 8, 19, 0, 0},   // F1
        {0, 0, 0, 0, 0, 0, 0, 0},
        {0, 0, 0, 0, 0, 0, 0, 9},     // T2
        {0, 0, 19, 9, 0, 0, 0, 9},    // F2
        {0, 0, 0, 0, 0, 0, 0, 0}
    };

    /** warps: map, x, y, destMap, destX, destY */
    public static final int[][] WARPS = {
        {F0, 10, 1, D0, 1, 2},
        {D0, 1, 1, F0, 10, 2},
        {F1, 1, 5, D1, 1, 2},
        {D1, 1, 1, F1, 1, 6},
        {T2, 7, 1, D2, 8, 17},
        {D2, 8, 18, T2, 7, 3}
    };

    // hero start: map, x, y
    public static final int[][] START = {{T0, 7, 10}, {T1, 7, 11}, {T2, 7, 12}};

    // ---------- NPCs: map, x, y, sprite ----------
    public static final int N_OSTAP = 0, N_MERCH0 = 1, N_INN0 = 2, N_GUARD = 3,
        N_HORPYNA = 4, N_MERCH1 = 5, N_INN1 = 6, N_GIRL = 7,
        N_LYUBOMYR = 8, N_MERCH2 = 9, N_INN2 = 10, N_STUDENT = 11,
        N_PILGRIM = 12, N_TRAVELER = 13;

    public static final int[][] NPCS = {
        {T0, 8, 4, Gfx.SP_ELDER},
        {T0, 3, 4, Gfx.SP_MERCHANT},
        {T0, 11, 4, Gfx.SP_VILLAGER},
        {T0, 13, 8, Gfx.SP_GUARD},
        {T1, 3, 9, Gfx.SP_ELDER},
        {T1, 3, 4, Gfx.SP_MERCHANT},
        {T1, 11, 4, Gfx.SP_WOMAN},
        {T1, 11, 9, Gfx.SP_WOMAN},
        {T2, 5, 15, Gfx.SP_ELDER},
        {T2, 2, 5, Gfx.SP_MERCHANT},
        {T2, 12, 5, Gfx.SP_VILLAGER},
        {T2, 9, 15, Gfx.SP_VILLAGER},
        {HUB, 8, 10, Gfx.SP_VILLAGER},
        {HUB, 15, 7, Gfx.SP_GUARD}
    };

    public static final String[] NPC_NAMES = {
        "Воєвода Остап", "Купець", "Корчмар", "Вартовий",
        "Баба Горпина", "Торговка", "Корчмарка", "Дівчинка",
        "Магістр Любомир", "Купець", "Корчмар", "Студент",
        "Прочанин", "Мандрівник"
    };

    // ---------- chests: map, x, y, kind, value ----------
    // kind: 0 gold, 1 HP potions, 2 MP potions, 3 quest item (value = hero), 4 armor up
    public static final int[][] CHESTS = {
        {F0, 17, 1, 1, 2},
        {D0, 3, 9, 3, 0},
        {D0, 11, 17, 2, 2},
        {F1, 18, 11, 1, 2},
        {D1, 3, 9, 3, 1},
        {D1, 18, 17, 4, 0},
        {F2, 17, 1, 3, 2},
        {D2, 8, 3, 1, 3},
        {D2, 2, 15, 2, 3}
    };

    // ---------- enemies ----------
    public static final String[] EN_NAMES = {
        "Слиз", "Вовк", "Кажан", "Скелет", "Болотяник", "Камінник", "Тінь",
        "Кам'яний Страж", "Болотяна Мати", "Велимир"
    };
    // hp atk def xp gold sprite behaviour(0 chase,1 erratic,2 slow,3 caster) moveTicks attackTicks
    // (1 tick = 50 ms)
    public static final int[][] EN = {
        {10, 4, 0, 3, 2, 8, 0, 10, 24},
        {14, 6, 1, 5, 3, 9, 0, 5, 18},
        {8, 5, 0, 4, 2, 10, 1, 4, 16},
        {18, 8, 3, 7, 5, 11, 0, 7, 20},
        {20, 8, 2, 7, 4, 12, 0, 8, 22},
        {22, 10, 4, 9, 6, 13, 0, 6, 18},
        {24, 12, 3, 10, 7, 14, 1, 5, 16},
        {140, 13, 7, 60, 80, 15, 2, 11, 26},
        {120, 14, 4, 60, 80, 16, 3, 8, 22},
        {200, 17, 7, 100, 0, 17, 3, 7, 18}
    };
    public static final int BOSS_FIRST = 7;

    /** spawns: map, x, y, type */
    public static final int[][] SPAWNS = {
        {HUB, 4, 13, 0}, {HUB, 15, 3, 0}, {HUB, 3, 16, 1},
        {F0, 3, 4, 0}, {F0, 15, 6, 0}, {F0, 6, 12, 1}, {F0, 16, 14, 1}, {F0, 12, 3, 0}, {F0, 3, 15, 1},
        {D0, 9, 2, 2}, {D0, 16, 4, 3}, {D0, 5, 6, 3}, {D0, 8, 8, 2}, {D0, 16, 8, 5},
        {D0, 3, 11, 3}, {D0, 10, 11, 2}, {D0, 8, 13, 5}, {D0, 14, 15, 3}, {D0, 16, 18, 7},
        {F1, 5, 3, 1}, {F1, 17, 5, 0}, {F1, 7, 9, 2}, {F1, 14, 10, 1}, {F1, 4, 14, 0},
        {F1, 16, 15, 1}, {F1, 11, 17, 2},
        {D1, 8, 2, 4}, {D1, 16, 3, 0}, {D1, 5, 6, 4}, {D1, 14, 8, 2}, {D1, 6, 12, 4},
        {D1, 14, 13, 0}, {D1, 6, 16, 2}, {D1, 12, 16, 4}, {D1, 16, 18, 8},
        {F2, 5, 3, 1}, {F2, 14, 4, 5}, {F2, 10, 7, 2}, {F2, 16, 11, 1}, {F2, 4, 12, 5},
        {F2, 12, 14, 2}, {F2, 7, 15, 1}, {F2, 16, 2, 5},
        {D2, 3, 5, 6}, {D2, 15, 5, 3}, {D2, 7, 7, 6}, {D2, 2, 9, 5}, {D2, 12, 9, 6},
        {D2, 11, 11, 3}, {D2, 3, 13, 6}, {D2, 9, 13, 5}, {D2, 15, 15, 6}, {D2, 5, 17, 3},
        {D2, 8, 2, 9}
    };

    // ---------- maps ----------
    public static final String[][] MAPS = {
        { // 0 HUB 20x20
            "TTTTTTTTTTTTTTTTTTTT",
            "TT..f.......TTT..fTT",
            "T......TT..........T",
            "T..TT.............TT",
            "T.......#####......T",
            "T..f...##___##..f..T",
            "T......#__A__#.....T",
            "T......#_____#.....T",
            "T......##_,_##.....T",
            ",,,,,,,,,,,,,,,,,,,,",
            "T.........,........T",
            "T...f.....,.....R..T",
            "T..R......,........T",
            "T.........,....f...T",
            "TT........,.......TT",
            "T....TT...,...TT...T",
            "T....TT...,...TT...T",
            "TT........,.......TT",
            "TTT.......,......TTT",
            "TTTTTTTTTT,TTTTTTTTT"
        },
        { // 1 T0 Storozha 15x18
            "###############",
            "#TT....,....TT#",
            "#.^^^..,..^^^.#",
            "#.HDH..,..HDH.#",
            "#......,......#",
            "#.f....,....f.#",
            "#......,......#",
            "#.^^^..,......#",
            "#.HDH..,......#",
            "#......,,,,,,,,",
            "#......,......#",
            "#..f...,...f..#",
            "#......,......#",
            "#.^^^^^,......#",
            "#.HHDHH,....TT#",
            "#......,....TT#",
            "#TT....,.....T#",
            "###############"
        },
        { // 2 F0 Stone road 20x18
            "TTTTTTTRRRRRRTTTTTTT",
            "TT...TTRRRORRRRT.CTT",
            "T.....TT..,...TT...T",
            "T..f......,.......TT",
            "T.........,....R...T",
            "TT..R.....,........T",
            "T.........,...f....T",
            "T...TT....,........T",
            "T...TT....,.....TT.T",
            ",,,,,,,,,,,,,,,,,,,,",
            "T.......~~~~.......T",
            "T......~~~~~~..f...T",
            "T..f...~~~~~~......T",
            "TT......~~~~...R...T",
            "T..R..............TT",
            "T.....TT.....f.....T",
            "TT..TTTTT.....TTT.TT",
            "TTTTTTTTTTTTTTTTTTTT"
        },
        { // 3 D0 Old mines 20x20
            "####################",
            "#X____#_____#______#",
            "#_____#_____#______#",
            "#__R__#__#__#__##__#",
            "#_____#__#_____#___#",
            "###_###__#####_#___#",
            "#______________#___#",
            "#_####_####____##_##",
            "#_#__#____#________#",
            "#_#C_#____#__R_____#",
            "#_##_####_####_#####",
            "#______#_____#_____#",
            "####_###_###_#__#__#",
            "#____#_____#____#__#",
            "#_##_#_###_######__#",
            "#_#__#___#________##",
            "#_#_####_#####_____#",
            "#___#______C#______#",
            "#####____#_________#",
            "####################"
        },
        { // 4 T1 Verbivka 15x18
            "TTTTTTT,TTTTTTT",
            "T......,......T",
            "T.^^^..,..^^^.T",
            "T.HDH..,..HDH.T",
            "T......,......T",
            "T.f..,,,,,..f.T",
            "T....,...,....T",
            "T.^^^,...,^^^.T",
            "T.HDH,...,HDH.T",
            "T....,...,....T",
            "T....,,,,,....T",
            "T..f...,...f..T",
            "T~~....,....~~T",
            "T~~~...,...~~~T",
            "T~~~~..,..~~~~T",
            "T~~~~~===~~~~~T",
            "T~~~~~~~~~~~~~T",
            "TTTTTTTTTTTTTTT"
        },
        { // 5 F1 Grey forest 20x20
            "TTTTTTTTTT,TTTTTTTTT",
            "TTT...TT..,..TT...TT",
            "TT.....T..,.....f..T",
            "T..f.......,.......T",
            "T.TT......,...TT...T",
            "TOTT......,...TT...T",
            "T.........,........T",
            "T..TTT....,...f....T",
            "T..TTT....,.....TT.T",
            "T.........,......TTT",
            "TT...f....,.......TT",
            "T.........,,,,....CT",
            "T...TT.......,.....T",
            "T...TT.......,..TT.T",
            "T..f.........,.....T",
            "TT......,,,,,,.....T",
            "T.......,....TT....T",
            "T..TT...,..f.TT...TT",
            "TTTTT...,......TTTTT",
            "TTTTTTTT,TTTTTTTTTTT"
        },
        { // 6 D1 Rotten swamp 20x20
            "TTTTTTTTTTTTTTTTTTTT",
            "TXmmm~~~mmmmTT~~mmmT",
            "Tmmmm~~mmmmmmT~mmmmT",
            "Tm~mmmmmm~~mmmmmm~mT",
            "Tm~~mmTmm~~~mmTmmmmT",
            "Tmm~mmTmmm~~mmTTmm~T",
            "TTmmmmmmmmm~mmmmmm~T",
            "T~~mmTTmm~~~~mmTmmmT",
            "T~mmmmTmm~~~~mmmmTmT",
            "TmmCmmmmmm~~mmTmmmmT",
            "Tmmmm~~mmmmmmmTTmm~T",
            "T~mmm~~~mmTTmmmmm~~T",
            "T~~mmmm~mmmmmm~mmmmT",
            "TmmmTmmmmm~~~mmmTmmT",
            "TmmTTmm~mmm~~mmmTmmT",
            "Tm~~mmm~~mmmmm~~mmmT",
            "Tmm~~mmmm~~mmmmm~mmT",
            "TTmmmmTTmmm~~mmmmmCT",
            "TTTmmmmmmmmmm~~mmmmT",
            "TTTTTTTTTTTTTTTTTTTT"
        },
        { // 7 T2 Bilohrad 15x18
            "###############",
            "#######O#######",
            "#######G#######",
            "#^^^...,...^^^#",
            "#HDH...,...HDH#",
            "#......,......#",
            "#..f..,,,..f..#",
            "#^^^..,.,..^^^#",
            "#HDH..,.,..HDH#",
            ",,,,,,,.,,,,,,#",
            "#.....,.,.....#",
            "#..f..,,,..f..#",
            "#......,......#",
            "#.^^^^^,^^^^^.#",
            "#.HHHDH,HDHHH.#",
            "#......,......#",
            "#TT....,....TT#",
            "###############"
        },
        { // 8 F2 Windy hills 20x18
            "RRRRRRRRRRRRRRRRRRRR",
            "RR....RR.....RR..CRR",
            "R......R.........R.R",
            "R..f.......RR......R",
            "R......RR..........R",
            "RR.....RR....f....RR",
            "R...........RRR....R",
            "R..RR..........R...R",
            "R..RR....f.........R",
            ",,,,,,,,,,,,,,,,,,,,",
            "R.......RR.........R",
            "R..f....RR....RR...R",
            "R...........RRRR...R",
            "RR...R.............R",
            "R....R....f....R..RR",
            "R.........RR.......R",
            "RRR.....RRRR.....RRR",
            "RRRRRRRRRRRRRRRRRRRR"
        },
        { // 9 D2 Velimyr's tower 18x20
            "##################",
            "#######____#######",
            "######______######",
            "######__C___######",
            "#######_##_#######",
            "#____#__##__#____#",
            "#_##_#__##__#_##_#",
            "#_#__________#___#",
            "#_#_######_#_#_#_#",
            "#___#____#___#_#_#",
            "###_#_##_#_###_#_#",
            "#___#_#__#_____#_#",
            "#_###_#_####_###_#",
            "#_____#______#___#",
            "#####_####_#_#_###",
            "#_C__________#___#",
            "#_###_####_#_###_#",
            "#________#_______#",
            "########X#########",
            "##################"
        }
    };

    public static int w(int map) { return MAPS[map][0].length(); }
    public static int h(int map) { return MAPS[map].length; }

    /** tiles a hero can stand on (G handled separately) */
    public static boolean walkable(char t) {
        return ".,_m=fXO".indexOf(t) >= 0;
    }

    /** tiles a projectile flies over */
    public static boolean see(char t) {
        return walkable(t) || t == '~' || t == 'G';
    }
}
