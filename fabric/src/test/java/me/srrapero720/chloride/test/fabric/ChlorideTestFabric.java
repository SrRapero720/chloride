package me.srrapero720.chloride.test.fabric;

import me.srrapero720.chloride.test.Harness;
import net.fabricmc.api.ClientModInitializer;

// ENTRYPOINT OF THE TEST MOD, THE TESTS THEMSELVES LIVE IN THE TEST SOURCES OF common
public class ChlorideTestFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Harness.start();
    }
}
