package com.esepibe.dmzgodritualmastered.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AddonConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.DoubleValue ABSORB_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue DIVINE_POWER_DURATION_MINUTES;
    public static final ForgeConfigSpec.DoubleValue DIVINE_OUTLINE_FADE_SECONDS;
    public static final ForgeConfigSpec.DoubleValue FLICKER_WINDOW_SECONDS;
    public static final ForgeConfigSpec.DoubleValue EYE_FADE_DURATION_SECONDS;
    public static final ForgeConfigSpec.BooleanValue SUBTLE_PARTICLES;
    public static final ForgeConfigSpec.BooleanValue SHOW_DIVINE_STATUS_ICON;
    public static final ForgeConfigSpec.BooleanValue DETRANSFORM_RISING_SOUND;
    public static final ForgeConfigSpec.DoubleValue MIN_DETRANSFORM_VOLUME;
    public static final ForgeConfigSpec.DoubleValue MAX_DETRANSFORM_VOLUME;
    public static final ForgeConfigSpec.ConfigValue<String> DIVINE_OUTLINE_PRIMARY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> DIVINE_OUTLINE_SECONDARY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> TARGET_FORM_GROUP;
    public static final ForgeConfigSpec.ConfigValue<String> TARGET_FORM_NAME;
    public static final ForgeConfigSpec.DoubleValue MULTIPLIER_OVERRIDE;
    public static final ForgeConfigSpec.BooleanValue SEND_CHAT_MESSAGES;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("god_ritual_retention");

        ABSORB_CHANCE_PERCENT = builder
                .comment("Probabilidad (0.0 a 100.0) de conservar todos los multiplicadores del ritual (incluido RES) en SSJ Mastered.")
                .defineInRange("absorbChancePercent", 15.0, 0.0, 100.0);

        DIVINE_POWER_DURATION_MINUTES = builder
                .comment("Duracion en minutos que se mantiene el poder divino en SSJ Mastered tras terminar el ritual (5.0 = 5 minutos).")
                .defineInRange("divinePowerDurationMinutes", 5.0, 0.05, 1440.0);

        DIVINE_OUTLINE_FADE_SECONDS = builder
                .comment("Segundos finales del poder divino absorbido en los que el outline dorado con rojo se va apagando poco a poco (12.0 = 12 segundos).")
                .defineInRange("divineOutlineFadeSeconds", 12.0, 0.0, 120.0);

        FLICKER_WINDOW_SECONDS = builder
                .comment("Segundos finales del ritual en los que ocurre el cambio repentino entre SSJ God y SSJ hasta llegar a 0 (30.0 = 30 segundos).")
                .defineInRange("flickerWindowSeconds", 30.0, 0.0, 180.0);

        EYE_FADE_DURATION_SECONDS = builder
                .comment("Segundos que tarda el apagado lento del outline (si no absorbe) o su encendido gradual con fuego en el pecho (si absorbe).")
                .defineInRange("eyeFadeDurationSeconds", 2.4, 0.0, 30.0);

        SUBTLE_PARTICLES = builder
                .comment("Emitir efectos de particulas al destransformarse a Super Saiyajin (incluye fuego en el pecho al absorber).")
                .define("subtleParticles", true);

        SHOW_DIVINE_STATUS_ICON = builder
                .comment("Mostrar el icono de estado en pantalla con el temporizador de 5 minutos cuando se absorbe el poder divino.")
                .define("showDivineStatusIcon", true);

        DETRANSFORM_RISING_SOUND = builder
                .comment("Reproducir el sonido de destransformacion empezando muy bajo y subiendo poco a poco de volumen.")
                .define("detransformRisingSound", true);

        MIN_DETRANSFORM_VOLUME = builder
                .comment("Volumen inicial muy bajo del sonido de destransformacion (0.04 = apenas audible).")
                .defineInRange("minDetransformVolume", 0.04, 0.0, 1.0);

        MAX_DETRANSFORM_VOLUME = builder
                .comment("Volumen maximo del sonido de destransformacion al acabarse el tiempo del ritual.")
                .defineInRange("maxDetransformVolume", 0.55, 0.0, 2.0);

        DIVINE_OUTLINE_PRIMARY_COLOR = builder
                .comment("Color primario dorado del outline cuando el SSJ Mastered conserva el poder divino.")
                .define("divineOutlinePrimaryColor", "#FFD83B");

        DIVINE_OUTLINE_SECONDARY_COLOR = builder
                .comment("Color secundario con leve matiz rojizo del outline cuando el SSJ Mastered conserva el poder divino.")
                .define("divineOutlineSecondaryColor", "#E8533A");

        TARGET_FORM_GROUP = builder
                .comment("Grupo de forma al que pasa el jugador al terminar el ritual (por defecto: supersaiyan).")
                .define("targetFormGroup", "supersaiyan");

        TARGET_FORM_NAME = builder
                .comment("Nombre de la forma dentro del grupo (por defecto: supersaiyanmastered).")
                .define("targetFormName", "supersaiyanmastered");

        MULTIPLIER_OVERRIDE = builder
                .comment("Si es mayor a 0.0, fuerza ese multiplicador exacto en lugar de copiar el del ritual (0.0 = copiar multiplicadores del ritual).")
                .defineInRange("multiplierOverride", 0.0, 0.0, 1000.0);

        SEND_CHAT_MESSAGES = builder
                .comment("Mostrar mensajes en barra de accion durante las transiciones del ritual.")
                .define("sendChatMessages", true);

        builder.pop();
        SPEC = builder.build();
    }

    private AddonConfig() {}
}
