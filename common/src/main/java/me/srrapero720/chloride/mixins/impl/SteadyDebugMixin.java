package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.api.ISteadyDebug;
import net.minecraft.Util;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

// APPLIES AFTER EMBEDDIUM (1000), SO THE WRAPPED TEXT METHODS ALREADY CARRY THE LINES ITS MIXIN ADDS
@Mixin(value = DebugScreenOverlay.class, priority = 1100)
public class SteadyDebugMixin implements ISteadyDebug {
    @Unique private static final long TICK_MS = 50L;

    @Shadow private HitResult block;
    @Shadow private HitResult liquid;
    @Unique private List<String> chloride$game;
    @Unique private List<String> chloride$system;
    @Unique private long chloride$refreshedMs;
    @Unique private boolean chloride$refresh = true;

    // DECIDES ONCE PER FRAME IF THE TEXT AND THE TWO TARGET RAYCASTS BEHIND IT ARE REBUILT OR REUSED
    // FORGE ONLY RUNS render FOR THE FRAME CHART: ITS OWN OVERLAY ASKS FROM update (ForgeDebugOverlayMixin)
    @Override
    public boolean chloride$schedule() {
        if (!ChlorideConfig.ui.debug.steady) {
            this.chloride$refresh = true;
            return true;
        }
        final long now = Util.getMillis();
        this.chloride$refresh = this.chloride$game == null || this.chloride$system == null
                || now - this.chloride$refreshedMs >= ChlorideConfig.ui.debug.interval * TICK_MS;
        if (this.chloride$refresh) this.chloride$refreshedMs = now;
        return this.chloride$refresh;
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;pick(DFZ)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult wrap$pickTarget(final Entity entity, final double distance, final float partialTick, final boolean fluids, final Operation<HitResult> original) {
        if (this.chloride$refresh) return original.call(entity, distance, partialTick, fluids);
        return fluids ? this.liquid : this.block;
    }

    // THE LISTS ARE HANDED OUT AS COPIES, VANILLA AND NEOFORGE APPEND MORE LINES TO THEM EVERY FRAME
    @WrapMethod(method = "getGameInformation")
    private List<String> wrap$collectGame(final Operation<List<String>> original) {
        if (!ChlorideConfig.ui.debug.steady) return original.call();
        if (this.chloride$refresh || this.chloride$game == null) this.chloride$game = original.call();
        return new ArrayList<>(this.chloride$game);
    }

    @WrapMethod(method = "getSystemInformation")
    private List<String> wrap$collectSystem(final Operation<List<String>> original) {
        if (!ChlorideConfig.ui.debug.steady) return original.call();
        if (this.chloride$refresh || this.chloride$system == null) this.chloride$system = original.call();
        return new ArrayList<>(this.chloride$system);
    }
}
