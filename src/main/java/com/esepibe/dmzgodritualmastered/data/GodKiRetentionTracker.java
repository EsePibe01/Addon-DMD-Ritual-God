package com.esepibe.dmzgodritualmastered.data;

import com.dragonminez.common.stats.StatsData;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import com.esepibe.dmzgodritualmastered.network.AddonNetwork;
import com.esepibe.dmzgodritualmastered.network.SyncAbsorbedGodKiS2C;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class GodKiRetentionTracker {
    private static final String NBT_ROOT = "dmz_absorbed_god_ki";
    private static final String NBT_STATS = "stats";
    private static final String NBT_TICKS_LEFT = "ticks_left";
    private static final String[] TRACKED_STATS = {"STR", "SKP", "RES", "DEF", "STM", "VIT", "PWR", "ENE", "SPEED"};

    public static final class RetainedDivineState {
        public final Map<String, Double> multipliers;
        public final int totalTicks;
        public int remainingTicks;
        public int lastOutlineFadeStep;

        public RetainedDivineState(Map<String, Double> multipliers, int remainingTicks) {
            this(multipliers, remainingTicks, remainingTicks);
        }

        public RetainedDivineState(Map<String, Double> multipliers, int totalTicks, int remainingTicks) {
            this.multipliers = multipliers;
            this.totalTicks = Math.max(20, totalTicks);
            this.remainingTicks = remainingTicks;
            this.lastOutlineFadeStep = -1;
        }
    }

    public static final class FlickerState {
        public final Map<String, Double> cachedRitualMultipliers;
        // 0 = SSJ God, 1..4 = Bajada gradual con outline apagándose, 5 = SSJ rubio (ojos rojos), 6..9 = Subida gradual a God
        public int waveIndex;
        public int stepTicksRemaining;
        public boolean settlingDown;
        public String currentGroup;
        public String currentForm;

        public FlickerState(Map<String, Double> cachedRitualMultipliers, String godGroup, String godForm) {
            this.cachedRitualMultipliers = cachedRitualMultipliers;
            this.waveIndex = 0;
            this.stepTicksRemaining = 0; // Inicia el primer descenso suave apenas entran los ultimos 30s
            this.settlingDown = false;
            this.currentGroup = godGroup;
            this.currentForm = godForm;
        }
    }

    public static final class EyeFadeState {
        public final int totalTicks;
        public final boolean withDivineOutline;
        public int ticksRemaining;
        public int lastStep;

        public EyeFadeState(int totalTicks, boolean withDivineOutline) {
            this.totalTicks = totalTicks;
            this.withDivineOutline = withDivineOutline;
            this.ticksRemaining = totalTicks;
            this.lastStep = 0;
        }
    }

    private static final Map<UUID, RetainedDivineState> ACTIVE_DIVINE = new ConcurrentHashMap<>();
    private static final Map<UUID, FlickerState> FLICKER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, EyeFadeState> EYE_FADE_STATES = new ConcurrentHashMap<>();
    private static final Map<StatsData, UUID> STATS_OWNER_CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private GodKiRetentionTracker() {}

    public static void bindStatsOwner(StatsData data, Player player) {
        if (data != null && player != null) {
            STATS_OWNER_CACHE.put(data, player.getUUID());
        }
    }

    @Nullable
    public static UUID getOwner(StatsData data) {
        return data != null ? STATS_OWNER_CACHE.get(data) : null;
    }

    public static boolean hasAbsorbedGodKi(UUID playerId) {
        return playerId != null && ACTIVE_DIVINE.containsKey(playerId);
    }

    @Nullable
    public static RetainedDivineState getRetainedDivineState(UUID playerId) {
        return playerId != null ? ACTIVE_DIVINE.get(playerId) : null;
    }

    public static boolean isFlickering(UUID playerId) {
        return playerId != null && FLICKER_STATES.containsKey(playerId);
    }

    @Nullable
    public static FlickerState getFlickerState(UUID playerId) {
        return playerId != null ? FLICKER_STATES.get(playerId) : null;
    }

    public static FlickerState getOrCreateFlickerState(
            UUID playerId,
            StatsData data,
            String godGroup,
            String godForm
    ) {
        return FLICKER_STATES.computeIfAbsent(
                playerId,
                id -> new FlickerState(captureRitualMultipliers(data), godGroup, godForm)
        );
    }

    public static void clearFlicker(UUID playerId) {
        if (playerId != null) {
            FLICKER_STATES.remove(playerId);
        }
    }

    public static void startEyeFade(UUID playerId, int totalTicks, boolean withDivineOutline) {
        if (playerId != null && totalTicks > 0) {
            EYE_FADE_STATES.put(playerId, new EyeFadeState(totalTicks, withDivineOutline));
        }
    }

    public static boolean hasEyeFade(UUID playerId) {
        return playerId != null && EYE_FADE_STATES.containsKey(playerId);
    }

    @Nullable
    public static EyeFadeState getEyeFadeState(UUID playerId) {
        return playerId != null ? EYE_FADE_STATES.get(playerId) : null;
    }

    public static void clearEyeFade(UUID playerId) {
        if (playerId != null) {
            EYE_FADE_STATES.remove(playerId);
        }
    }

    public static Map<String, Double> captureRitualMultipliers(StatsData data) {
        Map<String, Double> map = new HashMap<>();
        double override = AddonConfig.MULTIPLIER_OVERRIDE.get();
        for (String stat : TRACKED_STATS) {
            double val = override > 0.0 ? override : data.getFormMultiplier(stat);
            if (val > 1.0) {
                map.put(stat, val);
            }
        }
        return map;
    }

    public static void activateServer(ServerPlayer player, Map<String, Double> multipliers, int durationTicks) {
        if (player == null || multipliers == null || multipliers.isEmpty() || durationTicks <= 0) return;
        Map<String, Double> copy = new HashMap<>(multipliers);
        RetainedDivineState state = new RetainedDivineState(copy, durationTicks);
        ACTIVE_DIVINE.put(player.getUUID(), state);
        saveToNbt(player, state);
        applyDivineStatusIcon(player, durationTicks);
        AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), copy));
    }

    public static void applyDivineStatusIcon(ServerPlayer player, int remainingTicks) {
        if (player == null || remainingTicks <= 0) return;
        if (AddonConfig.SHOW_DIVINE_STATUS_ICON.get()) {
            player.removeEffect(AddonEffects.DIVINE_POWER.get());
            player.addEffect(new MobEffectInstance(
                    AddonEffects.DIVINE_POWER.get(),
                    remainingTicks,
                    0,
                    false,
                    false,
                    true
            ));
        } else {
            player.removeEffect(AddonEffects.DIVINE_POWER.get());
        }
    }

    public static void syncNbtTimer(ServerPlayer player, RetainedDivineState state) {
        if (player != null && state != null) {
            saveToNbt(player, state);
        }
    }

    public static void clearServer(ServerPlayer player) {
        if (player == null) return;
        clearFlicker(player.getUUID());
        clearEyeFade(player.getUUID());
        player.removeEffect(AddonEffects.DIVINE_POWER.get());
        if (ACTIVE_DIVINE.remove(player.getUUID()) != null) {
            player.getPersistentData().remove(NBT_ROOT);
            AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), Collections.emptyMap()));
        }
    }

    public static void setClientState(UUID playerId, Map<String, Double> multipliers) {
        if (playerId == null) return;
        if (multipliers == null || multipliers.isEmpty()) {
            ACTIVE_DIVINE.remove(playerId);
        } else {
            ACTIVE_DIVINE.put(playerId, new RetainedDivineState(new HashMap<>(multipliers), 6000));
        }
    }

    @Nullable
    public static RetainedDivineState loadFromNbt(ServerPlayer player) {
        if (player == null) return null;
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(NBT_ROOT)) return null;

        CompoundTag root = persistent.getCompound(NBT_ROOT);
        int ticksLeft = root.contains(NBT_TICKS_LEFT)
                ? root.getInt(NBT_TICKS_LEFT)
                : (int) Math.round(AddonConfig.DIVINE_POWER_DURATION_MINUTES.get() * 1200.0);

        if (ticksLeft <= 0) {
            persistent.remove(NBT_ROOT);
            return null;
        }

        CompoundTag statsTag = root.contains(NBT_STATS) ? root.getCompound(NBT_STATS) : root;
        Map<String, Double> restored = new HashMap<>();
        for (String key : statsTag.getAllKeys()) {
            if (NBT_TICKS_LEFT.equals(key)) continue;
            restored.put(key.toUpperCase(Locale.ROOT), statsTag.getDouble(key));
        }

        if (!restored.isEmpty()) {
            int configuredFullTicks = Math.max(20, (int) Math.round(AddonConfig.DIVINE_POWER_DURATION_MINUTES.get() * 1200.0));
            RetainedDivineState state = new RetainedDivineState(restored, Math.max(configuredFullTicks, ticksLeft), ticksLeft);
            ACTIVE_DIVINE.put(player.getUUID(), state);
            applyDivineStatusIcon(player, ticksLeft);
            AddonNetwork.sendToPlayerAndTracking(player, new SyncAbsorbedGodKiS2C(player.getUUID(), restored));
            return state;
        }
        return null;
    }

    private static void saveToNbt(ServerPlayer player, RetainedDivineState state) {
        CompoundTag root = new CompoundTag();
        root.putInt(NBT_TICKS_LEFT, state.remainingTicks);
        CompoundTag statsTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : state.multipliers.entrySet()) {
            statsTag.putDouble(entry.getKey(), entry.getValue());
        }
        root.put(NBT_STATS, statsTag);
        player.getPersistentData().put(NBT_ROOT, root);
    }

    public static boolean isTargetFormActive(StatsData data) {
        if (data == null || !data.getCharacter().hasActiveForm()) return false;
        String group = data.getCharacter().getActiveFormGroup();
        String form = data.getCharacter().getActiveForm();
        if (!AddonConfig.TARGET_FORM_GROUP.get().equalsIgnoreCase(group)) {
            return false;
        }
        return AddonConfig.TARGET_FORM_NAME.get().equalsIgnoreCase(form)
                || HybridFormHelper.MASTERED_DIVINE_OUTLINE.equalsIgnoreCase(form)
                || HybridFormHelper.isDivineOutlineFadeForm(form)
                || HybridFormHelper.isEyeFadeForm(form);
    }

    public static double getRetainedMultiplier(UUID playerId, String statName, double fallback) {
        if (playerId == null || statName == null) return fallback;
        String key = statName.toUpperCase(Locale.ROOT);

        FlickerState flicker = FLICKER_STATES.get(playerId);
        if (flicker != null) {
            Double cached = flicker.cachedRitualMultipliers.get(key);
            if (cached != null) {
                return Math.max(fallback, cached);
            }
        }

        RetainedDivineState divine = ACTIVE_DIVINE.get(playerId);
        if (divine == null) return fallback;
        Double retained = divine.multipliers.get(key);
        return retained != null ? Math.max(fallback, retained) : fallback;
    }

    public static void clearAll() {
        ACTIVE_DIVINE.clear();
        FLICKER_STATES.clear();
        EYE_FADE_STATES.clear();
        STATS_OWNER_CACHE.clear();
    }
}
