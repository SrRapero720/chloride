package me.srrapero720.chloride.test.mixin;

import me.srrapero720.chloride.test.Harness;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// THE CLOCK OF THE TESTS: THEY WAIT ON FRAMES INSTEAD OF SLEEPING, AND THE FARM READS THE COUNT AS THE HEARTBEAT
@Mixin(Minecraft.class)
public class FrameMixin {

    @Inject(method = "runTick", at = @At("TAIL"))
    private void inject$frame(final boolean renderLevel, final CallbackInfo ci) {
        // NOBODY TOUCHES THE GAME DURING THE TESTS, AND A GAME WITHOUT INPUT DRAWS 30 FRAMES A SECOND AFTER A MINUTE
        if (Harness.deaf()) ((Minecraft) (Object) this).getFramerateLimitTracker().onInputReceived();
        Harness.frame();
    }
}
