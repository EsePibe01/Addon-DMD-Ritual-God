package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.GodRitualHelper;
import com.esepibe.dmzgodritualmastered.data.GodKiRetentionTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(value = GodRitualHelper.class, remap = false)
public abstract class GodRitualHelperMixin {

    @Inject(method = "isActiveForm", at = @At("RETURN"), cancellable = true, remap = false)
    private static void dmzRitualMastered$onIsActiveForm(StatsData data, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || data == null || !data.getCharacter().hasActiveForm()) {
            return;
        }
        UUID owner = GodKiRetentionTracker.getOwner(data);
        if (owner != null && GodKiRetentionTracker.isFlickering(owner)) {
            cir.setReturnValue(true);
        }
    }
}
