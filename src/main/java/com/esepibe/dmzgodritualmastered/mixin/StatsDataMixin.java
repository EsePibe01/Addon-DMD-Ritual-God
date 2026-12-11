package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.stats.StatsData;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(value = StatsData.class, remap = false)
public abstract class StatsDataMixin {

    @Inject(method = "getFormMultiplier", at = @At("RETURN"), cancellable = true, remap = false)
    private void dmzRitualMastered$onGetFormMultiplier(String statName, CallbackInfoReturnable<Double> cir) {
        StatsData self = (StatsData) (Object) this;
        UUID owner = GodKiRetentionTracker.getOwner(self);
        if (owner == null) {
            return;
        }
        if (!GodKiRetentionTracker.isFlickering(owner) && !GodKiRetentionTracker.hasAbsorbedGodKi(owner)) {
            return;
        }
        if (!GodKiRetentionTracker.isFlickering(owner) && !GodKiRetentionTracker.isTargetFormActive(self)) {
            return;
        }
        double current = cir.getReturnValue();
        double retained = GodKiRetentionTracker.getRetainedMultiplier(owner, statName, current);
        if (retained > current) {
            cir.setReturnValue(retained);
        }
    }
}
