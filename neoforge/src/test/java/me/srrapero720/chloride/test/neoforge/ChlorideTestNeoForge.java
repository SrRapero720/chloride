package me.srrapero720.chloride.test.neoforge;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.test.Harness;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

// ENTRYPOINT OF THE TEST MOD, THE TESTS THEMSELVES LIVE IN THE TEST SOURCES OF common
@Mod(value = Chloride.ID + "_test", dist = Dist.CLIENT)
public class ChlorideTestNeoForge {

    public ChlorideTestNeoForge() {
        Harness.start();
    }
}
