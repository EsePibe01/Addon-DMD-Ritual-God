package com.esepibe.dmzgodritualmastered.mixin;

import com.dragonminez.common.config.FormConfig;
import com.esepibe.dmzgodritualmastered.data.HybridFormHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FormConfig.class, remap = false)
public abstract class FormConfigMixin {

    @Inject(method = "getForm", at = @At("HEAD"), cancellable = true, remap = false)
    private void dmzRitualMastered$onGetForm(String name, CallbackInfoReturnable<FormConfig.FormData> cir) {
        if (HybridFormHelper.isCustomVisualForm(name)) {
            FormConfig.FormData custom = HybridFormHelper.getCustomVisualForm(name);
            if (custom != null) {
                cir.setReturnValue(custom);
            }
        }
    }
}
