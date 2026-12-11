package com.esepibe.dmzgodritualmastered.event;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.util.GodRitualHelper;
import com.dragonminez.common.util.TransformationsHelper;
import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import com.esepibe.dmzgodritualmastered.data.HybridFormHelper;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = DmzGodRitualMasteredMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AddonEvents {

    private static final DustParticleOptions CHEST_GOLD_FLAME =
            new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.23f), 0.95f);
    private static final DustParticleOptions CHEST_RED_FLAME =
            new DustParticleOptions(new Vector3f(0.92f, 0.22f, 0.30f), 0.90f);

    private AddonEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player == null) return;

        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, event.player).orElse(null);
        if (data == null) return;

        GodKiRetentionTracker.bindStatsOwner(data, event.player);

        if (!(event.player instanceof ServerPlayer serverPlayer)) return;
        UUID playerId = serverPlayer.getUUID();

        // 1. Post-ritual (en 0s): apagado lento del outline (85%) o fuego en el pecho + encendido del outline divino (15%)
        if (GodKiRetentionTracker.hasEyeFade(playerId)) {
            if (!serverPlayer.isAlive() || !GodKiRetentionTracker.isTargetFormActive(data)) {
                GodKiRetentionTracker.clearEyeFade(playerId);
            } else {
                GodKiRetentionTracker.EyeFadeState fade = GodKiRetentionTracker.getEyeFadeState(playerId);
                if (fade != null) {
                    fade.ticksRemaining--;
                    boolean keepDivineOutline = fade.withDivineOutline && GodKiRetentionTracker.hasAbsorbedGodKi(playerId);

                    if (keepDivineOutline && AddonConfig.SUBTLE_PARTICLES.get() && fade.ticksRemaining % 2 == 0) {
                        spawnChestFireBurst(serverPlayer);
                    }

                    if (fade.ticksRemaining <= 0) {
                        GodKiRetentionTracker.clearEyeFade(playerId);
                        applyFormVisual(
                                serverPlayer,
                                data,
                                AddonConfig.TARGET_FORM_GROUP.get(),
                                HybridFormHelper.settledFormName(keepDivineOutline)
                        );
                    } else {
                        double progress = 1.0 - ((double) fade.ticksRemaining / (double) fade.totalTicks);
                        progress = Math.max(0.0, Math.min(0.9999, progress));
                        int step = (int) Math.floor(progress * HybridFormHelper.EYE_FADE_STEPS);
                        if (step > fade.lastStep) {
                            fade.lastStep = step;
                            applyFormVisual(
                                    serverPlayer,
                                    data,
                                    AddonConfig.TARGET_FORM_GROUP.get(),
                                    HybridFormHelper.eyeFadeFormName(step, keepDivineOutline)
                            );
                        }
                    }
                }
            }
        }

        // 2. Temporizador de 5 minutos (configurable) para el poder divino absorbido + icono en pantalla
        GodKiRetentionTracker.RetainedDivineState divineState = GodKiRetentionTracker.getRetainedDivineState(playerId);
        if (divineState != null) {
            if (!serverPlayer.isAlive() || !GodKiRetentionTracker.isTargetFormActive(data)) {
                GodKiRetentionTracker.clearServer(serverPlayer);
                if (AddonConfig.SEND_CHAT_MESSAGES.get() && serverPlayer.isAlive()) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.faded"), true);
                }
            } else {
                divineState.remainingTicks--;
                if (AddonConfig.SHOW_DIVINE_STATUS_ICON.get()
                        && divineState.remainingTicks > 0
                        && !serverPlayer.hasEffect(AddonEffects.DIVINE_POWER.get())) {
                    GodKiRetentionTracker.applyDivineStatusIcon(serverPlayer, divineState.remainingTicks);
                }
                if (divineState.remainingTicks % 100 == 0) {
                    GodKiRetentionTracker.syncNbtTimer(serverPlayer, divineState);
                }
                if (divineState.remainingTicks <= 0) {
                    GodKiRetentionTracker.clearServer(serverPlayer);
                    applyFormVisual(
                            serverPlayer,
                            data,
                            AddonConfig.TARGET_FORM_GROUP.get(),
                            AddonConfig.TARGET_FORM_NAME.get()
                    );
                    if (AddonConfig.SEND_CHAT_MESSAGES.get()) {
                        serverPlayer.sendSystemMessage(Component.translatable("message.dmzgodritualmastered.faded"), true);
                    }
                } else if (!GodKiRetentionTracker.hasEyeFade(playerId)) {
                    int configuredFadeTicks = (int) Math.round(AddonConfig.DIVINE_OUTLINE_FADE_SECONDS.get() * 20.0);
                    int maxFadeWindow = Math.max(20, (int) Math.round(divineState.totalTicks * 0.50));
                    int fadeWindowTicks = Math.min(configuredFadeTicks, maxFadeWindow);

                    if (fadeWindowTicks > 0 && divineState.remainingTicks <= fadeWindowTicks) {
                        double fadeProgress = 1.0 - ((double) divineState.remainingTicks / (double) fadeWindowTicks);
                        fadeProgress = Math.max(0.0, Math.min(0.9999, fadeProgress));
                        int step = (int) Math.floor(fadeProgress * HybridFormHelper.DIVINE_OUTLINE_FADE_STEPS);
                        if (step > divineState.lastOutlineFadeStep) {
                            divineState.lastOutlineFadeStep = step;
                            applyFormVisual(
                                    serverPlayer,
                                    data,
                                    AddonConfig.TARGET_FORM_GROUP.get(),
                                    HybridFormHelper.divineOutlineFadeFormName(step)
                            );
                        }
                    }
                }
            }
        }

        // 3. Ultimos 30 segundos: cambios repentinos y naturales entre SSJ God y SSJ hasta acabar en 0
        GeneralServerConfig.GodRitualConfig cfg = GodRitualHelper.config();
        if (cfg == null || !serverPlayer.isAlive()) {
            GodKiRetentionTracker.clearFlicker(playerId);
            return;
        }

        int ticksLeft = data.getStatus().getGodRitualTicks();
        boolean flickering = GodKiRetentionTracker.isFlickering(playerId);

        if (flickering) {
            boolean isRitualGroup = TransformationsHelper.isGodRitualGroup(
                    data.getCharacter().getRaceName(),
                    data.getCharacter().getActiveFormGroup()
            );
            boolean isFlickerForm = HybridFormHelper.isFlickerForm(data.getCharacter().getActiveForm());
            if (!data.getCharacter().hasActiveForm() || (!isRitualGroup && !isFlickerForm) || ticksLeft <= 0) {
                GodKiRetentionTracker.clearFlicker(playerId);
                return;
            }
        } else if (!GodRitualHelper.isActiveForm(data)) {
            return;
        }

        int configuredWindow = (int) Math.round(AddonConfig.FLICKER_WINDOW_SECONDS.get() * 20.0);
        int totalRitualTicks = Math.max(20, cfg.getDurationTicks());
        int windowTicks = Math.min(configuredWindow, (int) Math.round(totalRitualTicks * 0.90));

        if (windowTicks <= 0 || ticksLeft > windowTicks || ticksLeft <= 1) {
            return;
        }

        String targetGroup = AddonConfig.TARGET_FORM_GROUP.get();
        String targetForm = AddonConfig.TARGET_FORM_NAME.get();
        FormConfig targetGroupCfg = ConfigManager.getFormGroup(GodRitualHelper.RACE, targetGroup);
        if (targetGroupCfg == null || targetGroupCfg.getForm(targetForm) == null) {
            return;
        }

        GodKiRetentionTracker.FlickerState state = GodKiRetentionTracker.getOrCreateFlickerState(
                playerId,
                data,
                cfg.getGroupName(),
                cfg.getFormName()
        );

        double progress = 1.0 - ((double) ticksLeft / (double) windowTicks);
        progress = Math.max(0.0, Math.min(1.0, progress));

        if (state.stepTicksRemaining <= 0) {
            int totalCycle = (HybridFormHelper.FLICKER_INTERMEDIATE_STEPS * 2) + 2; // 18 posiciones: 0=God, 1..8=bajada, 9=SSJ, 10..17=subida
            int ssjPeakIndex = HybridFormHelper.FLICKER_INTERMEDIATE_STEPS + 1;    // 9
            state.waveIndex = (state.waveIndex + 1) % totalCycle;
            var rng = serverPlayer.getRandom();

            if (state.waveIndex == 0) {
                // Mantiene SSJ God de forma pausada (2.2s-2.8s al inicio, 1.3s-1.7s en la segunda mitad)
                state.stepTicksRemaining = progress < 0.50
                        ? 44 + rng.nextInt(13)
                        : 26 + rng.nextInt(9);
            } else if (state.waveIndex == ssjPeakIndex) {
                // Desciende a SSJ con vaiven moderado (0.85s-1.15s al inicio, 1.2s-1.6s en la segunda mitad)
                state.stepTicksRemaining = progress < 0.50
                        ? 17 + rng.nextInt(7)
                        : 24 + rng.nextInt(9);
            } else {
                // 8 micro-pasos fluidos de 2 ticks (100ms) -> 0.80s de transicion continua por bajada/subida
                state.stepTicksRemaining = 2;
            }

            applyWaveIndex(serverPlayer, data, cfg, targetGroup, state, progress);
        }
        state.stepTicksRemaining--;
    }

    private static void spawnChestFireBurst(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        Vec3 look = player.getLookAngle();
        Vec3 horizontalForward = new Vec3(look.x, 0.0, look.z);
        if (horizontalForward.lengthSqr() > 1.0E-4) {
            horizontalForward = horizontalForward.normalize().scale(0.22);
        } else {
            horizontalForward = Vec3.ZERO;
        }

        double cx = player.getX() + horizontalForward.x;
        double cy = player.getY() + 1.12;
        double cz = player.getZ() + horizontalForward.z;

        serverLevel.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 4, 0.14, 0.16, 0.14, 0.015);
        serverLevel.sendParticles(CHEST_GOLD_FLAME, cx, cy, cz, 5, 0.18, 0.20, 0.18, 0.01);
        serverLevel.sendParticles(CHEST_RED_FLAME, cx, cy, cz, 3, 0.16, 0.18, 0.16, 0.01);
    }

    private static void applyWaveIndex(
            ServerPlayer player,
            StatsData data,
            GeneralServerConfig.GodRitualConfig cfg,
            String targetGroup,
            GodKiRetentionTracker.FlickerState state,
            double progress
    ) {
        int stage = HybridFormHelper.progressToStage(progress);
        int ssjPeakIndex = HybridFormHelper.FLICKER_INTERMEDIATE_STEPS + 1; // 9
        int totalCycle = ssjPeakIndex * 2;                                   // 18

        String nextGroup;
        String nextForm;
        boolean reachedSsjPeak = false;

        if (state.waveIndex == 0) {
            nextGroup = stage == 0 ? cfg.getGroupName() : targetGroup;
            nextForm = HybridFormHelper.flickerGodFormName(cfg.getFormName(), stage);
        } else if (state.waveIndex == ssjPeakIndex) {
            nextGroup = targetGroup;
            nextForm = HybridFormHelper.flickerSsjFormName(stage);
            reachedSsjPeak = true;
        } else {
            int step = state.waveIndex < ssjPeakIndex
                    ? state.waveIndex
                    : (totalCycle - state.waveIndex);
            nextGroup = targetGroup;
            nextForm = HybridFormHelper.flickerStepFormName(step, stage);
        }

        switchFlickerForm(player, data, state, nextGroup, nextForm, reachedSsjPeak, progress);
    }

    private static void switchFlickerForm(
            ServerPlayer player,
            StatsData data,
            GodKiRetentionTracker.FlickerState state,
            String nextGroup,
            String nextForm,
            boolean flashedToSsj,
            double progress
    ) {
        if (nextGroup.equalsIgnoreCase(state.currentGroup) && nextForm.equalsIgnoreCase(state.currentForm)) {
            return;
        }
        state.currentGroup = nextGroup;
        state.currentForm = nextForm;

        applyFormVisual(player, data, nextGroup, nextForm);

        if (AddonConfig.DETRANSFORM_RISING_SOUND.get() && flashedToSsj) {
            double minVol = AddonConfig.MIN_DETRANSFORM_VOLUME.get();
            double maxVol = Math.max(minVol, AddonConfig.MAX_DETRANSFORM_VOLUME.get());
            double curve = Math.pow(progress, 1.35) * 0.78;
            float volume = (float) (minVol + (maxVol - minVol) * curve);
            float pitch = (float) (1.15 - 0.16 * progress);

            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    MainSounds.INSTA_FORM_OFF.get(),
                    SoundSource.PLAYERS,
                    volume,
                    pitch
            );
        }
    }

    private static void applyFormVisual(ServerPlayer player, StatsData data, String group, String form) {
        float[] resourceSnapshot = data.snapshotMultiplierResources();
        data.getCharacter().clearPreviousFormRecord();
        data.getCharacter().setActiveForm(group, form);
        data.restoreMultiplierGains(player, resourceSnapshot);

        if (!HybridFormHelper.isFlickerForm(form) && !HybridFormHelper.isDivineOutlineFadeForm(form)) {
            player.refreshDimensions();
        }
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GodKiRetentionTracker.RetainedDivineState restored = GodKiRetentionTracker.loadFromNbt(serverPlayer);
            if (restored != null) {
                StatsData data = StatsProvider.get(StatsCapability.INSTANCE, serverPlayer).orElse(null);
                if (data != null && GodKiRetentionTracker.isTargetFormActive(data)) {
                    int configuredFadeTicks = (int) Math.round(AddonConfig.DIVINE_OUTLINE_FADE_SECONDS.get() * 20.0);
                    int maxFadeWindow = Math.max(20, (int) Math.round(restored.totalTicks * 0.50));
                    int fadeWindowTicks = Math.min(configuredFadeTicks, maxFadeWindow);
                    String initialForm = HybridFormHelper.MASTERED_DIVINE_OUTLINE;
                    if (fadeWindowTicks > 0 && restored.remainingTicks <= fadeWindowTicks) {
                        double fadeProgress = 1.0 - ((double) restored.remainingTicks / (double) fadeWindowTicks);
                        fadeProgress = Math.max(0.0, Math.min(0.9999, fadeProgress));
                        int step = (int) Math.floor(fadeProgress * HybridFormHelper.DIVINE_OUTLINE_FADE_STEPS);
                        restored.lastOutlineFadeStep = step;
                        initialForm = HybridFormHelper.divineOutlineFadeFormName(step);
                    }
                    applyFormVisual(
                            serverPlayer,
                            data,
                            AddonConfig.TARGET_FORM_GROUP.get(),
                            initialForm
                    );
                } else {
                    GodKiRetentionTracker.clearServer(serverPlayer);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GodKiRetentionTracker.clearFlicker(serverPlayer.getUUID());
            GodKiRetentionTracker.clearEyeFade(serverPlayer.getUUID());
            GodKiRetentionTracker.RetainedDivineState state = GodKiRetentionTracker.getRetainedDivineState(serverPlayer.getUUID());
            if (state != null) {
                GodKiRetentionTracker.syncNbtTimer(serverPlayer, state);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GodKiRetentionTracker.clearServer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GodKiRetentionTracker.clearAll();
        HybridFormHelper.clearCache();
    }
}
