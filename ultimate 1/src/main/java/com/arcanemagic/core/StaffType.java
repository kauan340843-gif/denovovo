package com.arcanemagic.core;

import java.util.List;

public enum StaffType {
    ARCANO("cajado_arcano", 0xA64DFF, Spell.IMPACTO, Spell.RUPTURA, Spell.LUNAR, Spell.DOMINIO, Spell.TEMPESTADE),
    RUPTURA("cajado_ruptura", 0xFF4D88, Spell.RUPTURA),
    LUNAR("cajado_lunar", 0x9DA8FF, Spell.LUNAR),
    DOMINIO("cajado_dominio", 0xD24DFF, Spell.DOMINIO),
    CRISTAL("cajado_cristal", 0x66CCFF, Spell.TEMPESTADE),
    ABISSO("cajado_abismo", 0x5B2A9E, Spell.NOVA),
    TEMPESTADE("cajado_trovao", 0x7FB2FF, Spell.CADEIA),
    AURORA("cajado_aurora", 0xFFC4F2, Spell.VEU);

    public final String id;
    public final int color;
    public final List<Spell> spells;

    StaffType(String id, int color, Spell... spells) {
        this.id = id; this.color = color; this.spells = List.of(spells);
    }

    /** Magia selecionada; um valor inválido (ex.: de outro cajado) cai na primeira magia deste. */
    public Spell resolve(String selectedId) {
        for (Spell s : spells) if (s.id.equals(selectedId)) return s;
        return spells.get(0);
    }

    public Spell next(Spell current) {
        return spells.get((spells.indexOf(current) + 1) % spells.size());
    }
}
