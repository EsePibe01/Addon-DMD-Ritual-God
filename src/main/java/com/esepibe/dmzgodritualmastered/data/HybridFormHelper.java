package com.esepibe.dmzgodritualmastered.data;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.util.GodRitualHelper;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class HybridFormHelper {
    public static final String FLICKER_GOD_STAGE_PREFIX = "dmz_flicker_god_s";
    public static final String FLICKER_STEP_PREFIX = "dmz_flicker_step_";
    public static final String FLICKER_SSJ_STAGE_PREFIX = "dmz_flicker_ssj_s";
    public static final int FLICKER_INTERMEDIATE_STEPS = 8;
    public static final int FLICKER_PROGRESS_STAGES = 4;

    public static final String MASTERED_DIVINE_OUTLINE = "dmz_mastered_divine_outline";
    public static final String DIVINE_OUTLINE_FADE_PREFIX = "dmz_mastered_divine_fade_";
    public static final int DIVINE_OUTLINE_FADE_STEPS = 24;
    public static final String EYE_FADE_PLAIN_PREFIX = "dmz_mastered_eyes_plain_";
    public static final String EYE_FADE_DIVINE_PREFIX = "dmz_mastered_eyes_divine_";
    public static final int EYE_FADE_STEPS = 12;

    private static final Gson GSON = new Gson();
    private static final Map<String, FormConfig.FormData> CACHE = new ConcurrentHashMap<>();

    private HybridFormHelper() {}

    public static int progressToStage(double progress) {
        double clamped = Math.max(0.0, Math.min(0.9999, progress));
        return (int) Math.floor(clamped * FLICKER_PROGRESS_STAGES);
    }

    public static String flickerGodFormName(String baseGodForm, int stage) {
        int s = Math.max(0, Math.min(FLICKER_PROGRESS_STAGES - 1, stage));
        return s == 0 ? baseGodForm : (FLICKER_GOD_STAGE_PREFIX + s);
    }

    public static String flickerStepFormName(int stepIndex, int stage) {
        int clampedStep = Math.max(1, Math.min(FLICKER_INTERMEDIATE_STEPS, stepIndex));
        int clampedStage = Math.max(0, Math.min(FLICKER_PROGRESS_STAGES - 1, stage));
        return FLICKER_STEP_PREFIX + clampedStep + "_s" + clampedStage;
    }

    public static String flickerSsjFormName(int stage) {
        int clampedStage = Math.max(0, Math.min(FLICKER_PROGRESS_STAGES - 1, stage));
        return FLICKER_SSJ_STAGE_PREFIX + clampedStage;
    }

    public static boolean isCustomVisualForm(@Nullable String name) {
        if (name == null) return false;
        return name.startsWith(FLICKER_GOD_STAGE_PREFIX)
                || name.startsWith(FLICKER_STEP_PREFIX)
                || name.startsWith(FLICKER_SSJ_STAGE_PREFIX)
                || MASTERED_DIVINE_OUTLINE.equals(name)
                || name.startsWith(DIVINE_OUTLINE_FADE_PREFIX)
                || name.startsWith(EYE_FADE_PLAIN_PREFIX)
                || name.startsWith(EYE_FADE_DIVINE_PREFIX);
    }

    public static boolean isDivineOutlineFadeForm(@Nullable String name) {
        return name != null && name.startsWith(DIVINE_OUTLINE_FADE_PREFIX);
    }

    public static String divineOutlineFadeFormName(int stepIndex) {
        int clamped = Math.max(0, Math.min(DIVINE_OUTLINE_FADE_STEPS - 1, stepIndex));
        return DIVINE_OUTLINE_FADE_PREFIX + clamped;
    }

    public static boolean isFlickerForm(@Nullable String name) {
        if (name == null) return false;
        return name.startsWith(FLICKER_GOD_STAGE_PREFIX)
                || name.startsWith(FLICKER_STEP_PREFIX)
                || name.startsWith(FLICKER_SSJ_STAGE_PREFIX);
    }

    public static boolean isEyeFadeForm(@Nullable String name) {
        if (name == null) return false;
        return name.startsWith(EYE_FADE_PLAIN_PREFIX) || name.startsWith(EYE_FADE_DIVINE_PREFIX);
    }

    public static String eyeFadeFormName(int stepIndex, boolean withDivineOutline) {
        int clamped = Math.max(0, Math.min(EYE_FADE_STEPS - 1, stepIndex));
        return (withDivineOutline ? EYE_FADE_DIVINE_PREFIX : EYE_FADE_PLAIN_PREFIX) + clamped;
    }

    public static String settledFormName(boolean withDivineOutline) {
        return withDivineOutline ? MASTERED_DIVINE_OUTLINE : AddonConfig.TARGET_FORM_NAME.get();
    }

    @Nullable
    public static FormConfig.FormData getCustomVisualForm(String name) {
        if (!isCustomVisualForm(name)) return null;
        return CACHE.computeIfAbsent(name, HybridFormHelper::buildVisualForm);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    @Nullable
    private static FormConfig.FormData buildVisualForm(String name) {
        GeneralServerConfig.GodRitualConfig ritualCfg = GodRitualHelper.config();
        if (ritualCfg == null) return null;

        FormConfig godGroup = ConfigManager.getFormGroup(GodRitualHelper.RACE, ritualCfg.getGroupName());
        FormConfig ssjGroup = ConfigManager.getFormGroup(GodRitualHelper.RACE, AddonConfig.TARGET_FORM_GROUP.get());
        if (godGroup == null || ssjGroup == null) return null;

        FormConfig.FormData godForm = godGroup.getForm(ritualCfg.getFormName());
        FormConfig.FormData ssjForm = ssjGroup.getForm(AddonConfig.TARGET_FORM_NAME.get());
        if (godForm == null || ssjForm == null) return null;

        try {
            JsonObject godJson = GSON.toJsonTree(godForm).getAsJsonObject();
            JsonObject ssjJson = GSON.toJsonTree(ssjForm).getAsJsonObject();

            FormConfig.FormData baseSsjForm = ssjGroup.getForm("supersaiyan");
            JsonObject baseSsjJson = baseSsjForm != null ? GSON.toJsonTree(baseSsjForm).getAsJsonObject() : null;
            String godEye1 = readHex(godJson, "eye1Color", "#E8174F");
            String godEye2 = readHex(godJson, "eye2Color", godEye1);
            String ssjEye1 = resolveSsjEyeColor(ssjJson, baseSsjJson, "eye1Color", "#00FFFF");
            String ssjEye2 = resolveSsjEyeColor(ssjJson, baseSsjJson, "eye2Color", ssjEye1);

            if (name.startsWith(FLICKER_GOD_STAGE_PREFIX)) {
                int stage = Integer.parseInt(name.substring(FLICKER_GOD_STAGE_PREFIX.length()));
                double stageNorm = (double) stage / (double) (FLICKER_PROGRESS_STAGES - 1);
                double eyeBlend = 0.42 * stageNorm;

                JsonObject result = godJson.deepCopy();
                result.addProperty("name", name);
                result.addProperty("eye1Color", lerpHex(godEye1, ssjEye1, eyeBlend));
                result.addProperty("eye2Color", lerpHex(godEye2, ssjEye2, eyeBlend));
                blendAllAuraProperties(godJson, ssjJson, result, 0.14 * stageNorm, 1.0);
                return GSON.fromJson(result, FormConfig.FormData.class);
            }

            if (name.startsWith(FLICKER_STEP_PREFIX)) {
                String rest = name.substring(FLICKER_STEP_PREFIX.length());
                int sep = rest.indexOf("_s");
                int step = Integer.parseInt(rest.substring(0, sep));
                int stage = Integer.parseInt(rest.substring(sep + 2));

                // Curva sinusoidal suave (ease-in / ease-out) a lo largo de 8 pasos intermedios
                double linear = (double) step / (double) (FLICKER_INTERMEDIATE_STEPS + 1);
                double t = 0.5 - 0.5 * Math.cos(Math.PI * linear);

                double stageNorm = (double) stage / (double) (FLICKER_PROGRESS_STAGES - 1);
                double eyeBlend = Math.min(0.85, (0.12 + 0.68 * stageNorm) * (0.40 + 0.60 * t));

                JsonObject result = ssjJson.deepCopy();
                result.addProperty("name", name);

                // Pasos 1..4 usan el aura 3D del Dios contrayendose suavemente hacia el nucleo ambar;
                // Pasos 5..8 hacen el relevo al aura 3D del SSJ expandiendose desde ese mismo nucleo ambar
                int half = FLICKER_INTERMEDIATE_STEPS / 2;
                if (step <= half) {
                    copyAuraGeometryFrom(godJson, result);
                }

                // Factor de envolvente (1.0 en los extremos -> 0.52 en el punto exacto de relevo t=0.5)
                // evita que la geometria 3D cambie de golpe a escala completa
                double distFromCenter = Math.abs(t - 0.5) * 2.0; // 1.0 en extremos, 0.0 en el centro
                double auraEnvelope = 0.52 + 0.48 * Math.pow(distFromCenter, 0.85);
                blendAllAuraProperties(godJson, ssjJson, result, t, auraEnvelope);

                String godHair = readHex(godJson, "hairColor", "#D61F45");
                String baseSsjHair = readHex(ssjJson, "hairColor", "#FFE89E");
                String vividSsjHair = lerpHex(baseSsjHair, "#FFD633", 0.55);
                result.addProperty("hairColor", lerpHex(godHair, vividSsjHair, t));

                result.addProperty("eye1Color", lerpHex(godEye1, ssjEye1, eyeBlend));
                result.addProperty("eye2Color", lerpHex(godEye2, ssjEye2, eyeBlend));
                applyFadingGodOutline(godJson, result, t, stageNorm);
                return GSON.fromJson(result, FormConfig.FormData.class);
            }

            if (name.startsWith(FLICKER_SSJ_STAGE_PREFIX)) {
                int stage = Integer.parseInt(name.substring(FLICKER_SSJ_STAGE_PREFIX.length()));
                double stageNorm = (double) stage / (double) (FLICKER_PROGRESS_STAGES - 1);
                double eyeBlend = 0.20 + 0.65 * stageNorm;

                JsonObject result = ssjJson.deepCopy();
                result.addProperty("name", name);
                String baseSsjHair = readHex(ssjJson, "hairColor", "#FFE89E");
                result.addProperty("hairColor", lerpHex(baseSsjHair, "#FFD633", 0.55));
                result.addProperty("eye1Color", lerpHex(godEye1, ssjEye1, eyeBlend));
                result.addProperty("eye2Color", lerpHex(godEye2, ssjEye2, eyeBlend));
                blendAllAuraProperties(godJson, ssjJson, result, 0.84 + 0.16 * stageNorm, 1.0);

                // Mantiene un resplandor dorado-ambar residual tenue en los valles de SSJ para que la aura no se corte en seco
                double valleyGlow = 1.0 - 0.65 * stageNorm;
                JsonObject ember = new JsonObject();
                ember.addProperty("enabled", true);
                ember.addProperty("primaryColor", "#FFD65A");
                ember.addProperty("secondaryColor", "#FF9A44");
                ember.addProperty("outlineThickness", 0.42 * valleyGlow);
                ember.addProperty("fireIntensity", 0.22 * valleyGlow);
                ember.addProperty("colorMode", "gradient");
                ember.addProperty("bodyGlow", 0.10 * valleyGlow);
                result.add("outlineShader", ember);

                return GSON.fromJson(result, FormConfig.FormData.class);
            }

            if (MASTERED_DIVINE_OUTLINE.equals(name)) {
                JsonObject result = ssjJson.deepCopy();
                result.addProperty("name", MASTERED_DIVINE_OUTLINE);
                result.addProperty("eye1Color", ssjEye1);
                result.addProperty("eye2Color", ssjEye2);
                tintDivineAura3D(ssjJson, result, 1.0);
                applyDivineOutline(result, 1.0);
                return GSON.fromJson(result, FormConfig.FormData.class);
            }

            if (name.startsWith(DIVINE_OUTLINE_FADE_PREFIX)) {
                int step = Integer.parseInt(name.substring(DIVINE_OUTLINE_FADE_PREFIX.length()));
                double t = (double) (step + 1) / (double) (DIVINE_OUTLINE_FADE_STEPS + 1);
                double remain = Math.pow(Math.max(0.0, 1.0 - t), 1.25);

                JsonObject result = ssjJson.deepCopy();
                result.addProperty("name", name);
                result.addProperty("eye1Color", ssjEye1);
                result.addProperty("eye2Color", ssjEye2);
                tintDivineAura3D(ssjJson, result, remain);

                if (remain > 0.02) {
                    String primary = AddonConfig.DIVINE_OUTLINE_PRIMARY_COLOR.get();
                    String secondary = AddonConfig.DIVINE_OUTLINE_SECONDARY_COLOR.get();
                    // El matiz rojizo se enfria hacia dorado tenue mientras todo el contorno se adelgaza y apaga
                    String cooledSecondary = lerpHex(secondary, primary, Math.min(1.0, t * 0.75));

                    JsonObject outline = new JsonObject();
                    outline.addProperty("enabled", true);
                    outline.addProperty("primaryColor", primary);
                    outline.addProperty("secondaryColor", cooledSecondary);
                    outline.addProperty("outlineThickness", 2.0 * remain);
                    outline.addProperty("fireIntensity", 0.88 * Math.pow(remain, 1.15));
                    outline.addProperty("colorMode", "gradient");
                    outline.addProperty("bodyGlow", 0.34 * Math.pow(remain, 1.2));
                    result.add("outlineShader", outline);
                } else {
                    disableOutline(result);
                }
                return GSON.fromJson(result, FormConfig.FormData.class);
            }

            if (name.startsWith(EYE_FADE_PLAIN_PREFIX) || name.startsWith(EYE_FADE_DIVINE_PREFIX)) {
                boolean divine = name.startsWith(EYE_FADE_DIVINE_PREFIX);
                String prefix = divine ? EYE_FADE_DIVINE_PREFIX : EYE_FADE_PLAIN_PREFIX;
                int step = Integer.parseInt(name.substring(prefix.length()));
                double t = (double) step / (double) EYE_FADE_STEPS;

                double eyeT = 0.72 + 0.28 * t;

                JsonObject result = ssjJson.deepCopy();
                result.addProperty("name", name);
                result.addProperty("eye1Color", lerpHex(godEye1, ssjEye1, eyeT));
                result.addProperty("eye2Color", lerpHex(godEye2, ssjEye2, eyeT));

                if (divine) {
                    double ignite = 0.18 + 0.82 * Math.pow(t, 0.85);
                    tintDivineAura3D(ssjJson, result, ignite);
                    applyDivineOutline(result, ignite);
                } else {
                    double remain = Math.pow(Math.max(0.0, 1.0 - t), 1.35);
                    blendAllAuraProperties(godJson, ssjJson, result, 0.88 + 0.12 * t, 1.0);
                    if (remain > 0.04) {
                        JsonObject ember = new JsonObject();
                        ember.addProperty("enabled", true);
                        ember.addProperty("primaryColor", lerpHex("#FF3B47", "#FFD25A", t));
                        ember.addProperty("secondaryColor", lerpHex("#FF7A1F", "#FFE999", t));
                        ember.addProperty("outlineThickness", 1.75 * remain);
                        ember.addProperty("fireIntensity", 0.72 * remain);
                        ember.addProperty("colorMode", "gradient");
                        ember.addProperty("bodyGlow", 0.28 * remain);
                        result.add("outlineShader", ember);
                    } else {
                        disableOutline(result);
                    }
                }
                return GSON.fromJson(result, FormConfig.FormData.class);
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private static void copyAuraGeometryFrom(JsonObject source, JsonObject target) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            String key = entry.getKey();
            String lower = key.toLowerCase(Locale.ROOT);
            if ((lower.contains("aura") || lower.contains("lightning")) && !lower.contains("color")) {
                JsonElement val = entry.getValue();
                if (val != null && !val.isJsonNull()) {
                    target.add(key, val.deepCopy());
                }
            }
        }
    }

    private static void blendAllAuraProperties(
            JsonObject godJson,
            JsonObject ssjJson,
            JsonObject target,
            double t,
            double envelope
    ) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        double env = Math.max(0.25, Math.min(1.0, envelope));
        blendColorField(godJson, ssjJson, target, "auraColor", clamped, "#FF3344", "#FFE89E");

        for (Map.Entry<String, JsonElement> entry : target.entrySet()) {
            String key = entry.getKey();
            if ("auraColor".equals(key)) continue;
            String lower = key.toLowerCase(Locale.ROOT);
            if (!lower.contains("aura")) continue;

            JsonElement cur = entry.getValue();
            if (cur == null || !cur.isJsonPrimitive()) continue;

            if (cur.getAsJsonPrimitive().isString()) {
                String curStr = cur.getAsString().trim();
                if (curStr.startsWith("#")) {
                    blendColorField(godJson, ssjJson, target, key, clamped, "#FF3344", "#FFE89E");
                }
            } else if (cur.getAsJsonPrimitive().isNumber()) {
                double fromVal = readDouble(godJson, key, cur.getAsDouble());
                double toVal = readDouble(ssjJson, key, cur.getAsDouble());
                double blended = fromVal + (toVal - fromVal) * clamped;
                if (lower.contains("scale") || lower.contains("alpha") || lower.contains("opacity")
                        || lower.contains("intensity") || lower.contains("size") || lower.contains("radius")) {
                    blended *= env;
                }
                target.addProperty(key, blended);
            }
        }
    }

    private static void tintDivineAura3D(JsonObject ssjJson, JsonObject target, double strength) {
        double blend = 0.24 * Math.max(0.0, Math.min(1.0, strength));
        String baseAura = readHex(ssjJson, "auraColor", "#FFE89E");
        String divineTint = AddonConfig.DIVINE_OUTLINE_SECONDARY_COLOR.get();
        if (divineTint == null || !divineTint.startsWith("#")) {
            divineTint = "#E8533A";
        }
        target.addProperty("auraColor", lerpHex(baseAura, divineTint, blend));
    }

    private static String resolveSsjEyeColor(
            JsonObject masteredJson,
            @Nullable JsonObject baseSsjJson,
            String key,
            String fallback
    ) {
        String c = readHex(masteredJson, key, "");
        if (!c.isEmpty()) return c;
        if (baseSsjJson != null) {
            String baseC = readHex(baseSsjJson, key, "");
            if (!baseC.isEmpty()) return baseC;
        }
        return fallback;
    }

    private static void applyFadingGodOutline(JsonObject godJson, JsonObject target, double t, double stageNorm) {
        JsonObject godOutline = godJson.has("outlineShader") && godJson.get("outlineShader").isJsonObject()
                ? godJson.getAsJsonObject("outlineShader")
                : null;

        String godPrimary = readHex(godOutline, "primaryColor", "#FF2442");
        String godSecondary = readHex(godOutline, "secondaryColor", "#FF7A1F");
        double godThickness = readDouble(godOutline, "outlineThickness", 2.0);
        double godFire = readDouble(godOutline, "fireIntensity", 0.90);
        double godGlow = readDouble(godOutline, "bodyGlow", 0.35);
        String colorMode = readHex(godOutline, "colorMode", "gradient");

        double valleyFloor = 0.20 * (1.0 - 0.65 * stageNorm);
        double remain = valleyFloor + (1.0 - valleyFloor) * Math.max(0.0, 1.0 - t);

        JsonObject outline = new JsonObject();
        outline.addProperty("enabled", true);
        outline.addProperty("primaryColor", lerpHex(godPrimary, "#FFD65A", t));
        outline.addProperty("secondaryColor", lerpHex(godSecondary, "#FF9A44", t));
        outline.addProperty("outlineThickness", Math.max(0.14, godThickness * remain));
        outline.addProperty("fireIntensity", Math.max(0.08, godFire * Math.pow(remain, 1.1)));
        outline.addProperty("colorMode", colorMode);
        outline.addProperty("bodyGlow", Math.max(0.04, godGlow * Math.pow(remain, 1.15)));
        target.add("outlineShader", outline);
    }

    private static void disableOutline(JsonObject target) {
        JsonObject outline = new JsonObject();
        outline.addProperty("enabled", false);
        target.add("outlineShader", outline);
    }

    private static void applyDivineOutline(JsonObject target, double strength) {
        double s = Math.max(0.05, Math.min(1.0, strength));
        JsonObject outline = new JsonObject();
        outline.addProperty("enabled", true);
        outline.addProperty("primaryColor", AddonConfig.DIVINE_OUTLINE_PRIMARY_COLOR.get());
        outline.addProperty("secondaryColor", AddonConfig.DIVINE_OUTLINE_SECONDARY_COLOR.get());
        outline.addProperty("outlineThickness", 2.0 * s);
        outline.addProperty("fireIntensity", 0.88 * s);
        outline.addProperty("colorMode", "gradient");
        outline.addProperty("bodyGlow", 0.34 * s);
        target.add("outlineShader", outline);
    }

    private static void blendColorField(
            JsonObject fromObj,
            JsonObject toObj,
            JsonObject targetObj,
            String key,
            double t,
            String defaultFrom,
            String defaultTo
    ) {
        String cFrom = readHex(fromObj, key, defaultFrom);
        String cTo = readHex(toObj, key, defaultTo);
        if (cFrom.isEmpty() && cTo.isEmpty()) return;
        if (cFrom.isEmpty()) cFrom = cTo;
        if (cTo.isEmpty()) {
            targetObj.addProperty(key, t > 0.7 ? "" : cFrom);
            return;
        }
        targetObj.addProperty(key, lerpHex(cFrom, cTo, t));
    }

    private static String readHex(@Nullable JsonObject obj, String key, String fallback) {
        if (obj != null && obj.has(key)) {
            JsonElement el = obj.get(key);
            if (el != null && !el.isJsonNull()) {
                String s = el.getAsString().trim();
                if (!s.isEmpty()) return s;
            }
        }
        return fallback;
    }

    private static double readDouble(@Nullable JsonObject obj, String key, double fallback) {
        if (obj != null && obj.has(key)) {
            JsonElement el = obj.get(key);
            if (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
                return el.getAsDouble();
            }
        }
        return fallback;
    }

    private static String lerpHex(String hexA, String hexB, double t) {
        int rgbA = parseHex(hexA);
        int rgbB = parseHex(hexB);
        double clamped = Math.max(0.0, Math.min(1.0, t));

        int rA = (rgbA >> 16) & 0xFF;
        int gA = (rgbA >> 8) & 0xFF;
        int bA = rgbA & 0xFF;

        int rB = (rgbB >> 16) & 0xFF;
        int gB = (rgbB >> 8) & 0xFF;
        int bB = rgbB & 0xFF;

        int r = (int) Math.round(rA + (rB - rA) * clamped);
        int g = (int) Math.round(gA + (gB - gA) * clamped);
        int b = (int) Math.round(bA + (bB - bA) * clamped);

        return String.format(Locale.ROOT, "#%02X%02X%02X", r, g, b);
    }

    private static int parseHex(String hex) {
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        if (clean.length() > 6) {
            clean = clean.substring(clean.length() - 6);
        }
        return Integer.parseInt(clean, 16);
    }
}
