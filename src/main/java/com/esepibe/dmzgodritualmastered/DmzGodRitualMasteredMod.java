package com.esepibe.dmzgodritualmastered;

import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.esepibe.dmzgodritualmastered.effect.AddonEffects;
import com.esepibe.dmzgodritualmastered.network.AddonNetwork;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DmzGodRitualMasteredMod.MOD_ID)
public class DmzGodRitualMasteredMod {
    public static final String MOD_ID = "dmzgodritualmastered";

    public DmzGodRitualMasteredMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AddonConfig.SPEC, "dmzgodritualmastered-common.toml");
        AddonEffects.MOB_EFFECTS.register(modEventBus);
        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(AddonNetwork::register);
    }
}
