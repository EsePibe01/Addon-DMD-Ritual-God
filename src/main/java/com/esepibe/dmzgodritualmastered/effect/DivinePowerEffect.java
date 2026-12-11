package com.esepibe.dmzgodritualmastered.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public class DivinePowerEffect extends MobEffect {
    public DivinePowerEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFD83B);
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        return Collections.emptyList();
    }
}
