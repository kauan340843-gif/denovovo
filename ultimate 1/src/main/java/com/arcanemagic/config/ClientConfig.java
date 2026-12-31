package com.arcanemagic.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    public enum Quality { BAIXA, MEDIA, ALTA }
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Quality> QUALITY;
    public static final ModConfigSpec.IntValue EFFECT_DISTANCE;
    public static final ModConfigSpec.BooleanValue SCREEN_SHAKE, SKY_DARKENING;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        QUALITY = b.comment("Detalhe de geometria, partículas e detritos").defineEnum("qualidade", Quality.MEDIA);
        EFFECT_DISTANCE = b.defineInRange("distanciaDosEfeitos", 192, 32, 512);
        SCREEN_SHAKE = b.define("tremorDeTela", true);
        SKY_DARKENING = b.define("escurecerCeu", true);
        SPEC = b.build();
    }

    private ClientConfig() {}
}
