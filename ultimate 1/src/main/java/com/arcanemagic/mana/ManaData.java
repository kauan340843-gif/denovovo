package com.arcanemagic.mana;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

public final class ManaData {
    public static final Codec<ManaData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("mana").forGetter(d -> d.mana),
            Codec.INT.fieldOf("bonus").forGetter(d -> d.bonus),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("cooldowns").forGetter(d -> d.cooldowns),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("pouch", List.of()).forGetter(d -> d.pouch)
    ).apply(i, ManaData::new));

    public float mana = 100;
    public int bonus;
    public final Map<String, Long> cooldowns = new HashMap<>();
    public final List<ItemStack> pouch = new ArrayList<>();

    public ManaData() {}

    private ManaData(float mana, int bonus, Map<String, Long> cooldowns, List<ItemStack> pouch) {
        this.mana = mana; this.bonus = bonus;
        this.cooldowns.putAll(cooldowns); this.pouch.addAll(pouch);
    }
}
