package me.srrapero720.chloride.test.forge;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.test.Harness;
import net.minecraftforge.fml.common.Mod;

// ENTRYPOINT OF THE TEST MOD, THE TESTS THEMSELVES LIVE IN THE TEST SOURCES OF common
@Mod(Chloride.ID + "_test")
public class ChlorideTestForge {

    public ChlorideTestForge() {
        Harness.start();
    }
}
