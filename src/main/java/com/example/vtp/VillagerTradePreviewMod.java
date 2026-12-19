package com.example.vtp;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VillagerTradePreviewMod implements ModInitializer {

    public static final String MOD_ID = "vtp";

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[{}] Villager Trade Preview Mod Loaded.", MOD_ID);
    }
}