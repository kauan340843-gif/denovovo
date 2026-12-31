package com.arcanemagic.core;

/** Magias e suas linhas do tempo (em ticks). Sem dependências do Minecraft: servidor e cliente usam os mesmos números. */
public enum Spell {
    //        id           mana recarga carga duração impacto cor
    IMPACTO("impacto",       15,   30,   20,    40,     0, 0xA64DFF),
    RUPTURA("ruptura",       90,  900,   60,   280,   170, 0x8A2BE2),
    LUNAR("lunar",          100, 1200,   50,   260,   170, 0x9DA8FF),
    DOMINIO("dominio",       45,  300,   30,   150,   110, 0xC04DFF),
    TEMPESTADE("tempestade", 55,  400,   30,   170,    80, 0x66CCFF),
    NOVA("nova",             30,  200,   20,    50,    10, 0x5B2A9E),
    CADEIA("cadeia",         35,  160,   15,    30,     2, 0x7FB2FF),
    VEU("veu",               40,  500,   25,    60,     5, 0xFFC4F2);

    public final String id;
    public final int mana, cooldown, chargeTicks, duration, impactTick, color;

    Spell(String id, int mana, int cooldown, int chargeTicks, int duration, int impactTick, int color) {
        this.id = id; this.mana = mana; this.cooldown = cooldown; this.chargeTicks = chargeTicks;
        this.duration = duration; this.impactTick = impactTick; this.color = color;
    }

    public static Spell byId(String id, Spell fallback) {
        for (Spell s : values()) if (s.id.equals(id)) return s;
        return fallback;
    }
}
