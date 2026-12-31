package com.arcanemagic.config;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue DESTRUCTION, REQUIRE_OP, PROTECT_BLOCK_ENTITIES;
    public static final ModConfigSpec.IntValue CHUNK_DEPTH, RUPTURE_RADIUS, RUPTURE_DEPTH, LUNAR_RADIUS, LUNAR_DEPTH,
            BLOCKS_PER_TICK, MAX_BLOCKS, MAX_JOBS, BASE_MANA, MANA_PER_ESSENCE, MAX_BONUS_MANA;
    public static final ModConfigSpec.DoubleValue MANA_REGEN, DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("destruicao");
        DESTRUCTION = b.comment("Permite que magias alterem blocos").define("ativada", true);
        REQUIRE_OP = b.comment("Só operadores (nível 2) causam destruição").define("somenteOperadores", false);
        PROTECT_BLOCK_ENTITIES = b.comment("Preserva baús, fornalhas e outros blocos com dados").define("protegerBlocosComDados", true);
        CHUNK_DEPTH = b.comment("Profundidade da Ruptura no chunk; 0 = até o fundo (a bedrock fica)").defineInRange("profundidadeChunk", 0, 0, 384);
        RUPTURE_RADIUS = b.defineInRange("raioCrateraRuptura", 16, 0, 48);
        RUPTURE_DEPTH = b.defineInRange("profundidadeCrateraRuptura", 9, 1, 64);
        LUNAR_RADIUS = b.defineInRange("raioCrateraLunar", 14, 0, 48);
        LUNAR_DEPTH = b.defineInRange("profundidadeCrateraLunar", 10, 1, 64);
        BLOCKS_PER_TICK = b.comment("Velocidade: máximo de blocos removidos por tick").defineInRange("blocosPorTick", 800, 50, 10000);
        MAX_BLOCKS = b.defineInRange("maximoBlocosPorMagia", 100000, 100, 1000000);
        MAX_JOBS = b.defineInRange("destruicoesSimultaneas", 2, 1, 8);
        BLACKLIST = b.comment("IDs de blocos indestrutíveis, ex.: \"minecraft:spawner\"")
                .defineListAllowEmpty("blocosProtegidos", List.of("minecraft:spawner", "minecraft:trial_spawner", "minecraft:vault"),
                        () -> "minecraft:stone", o -> o instanceof String);
        b.pop().push("mana");
        BASE_MANA = b.defineInRange("manaBase", 100, 100, 1000);
        MANA_PER_ESSENCE = b.defineInRange("manaPorEssencia", 20, 1, 100);
        MAX_BONUS_MANA = b.defineInRange("bonusMaximo", 200, 0, 1000);
        MANA_REGEN = b.comment("Mana por segundo").defineInRange("regeneracao", 4.0, 0.0, 100.0);
        b.pop().push("combate");
        DAMAGE_MULTIPLIER = b.defineInRange("multiplicadorDano", 1.0, 0.0, 10.0);
        b.pop();
        SPEC = b.build();
    }

    private ServerConfig() {}
}
