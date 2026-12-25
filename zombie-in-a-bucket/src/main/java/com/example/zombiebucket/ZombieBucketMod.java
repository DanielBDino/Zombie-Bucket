package com.example.zombiebucket;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ZombieBucketMod implements ModInitializer {
    public static final String MOD_ID = "zombie_in_a_bucket";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ZombieBucketInteractions.register();
        LOGGER.info("Zombie in a Bucket initialized. No items or entities are registered by this mod.");
    }
}
