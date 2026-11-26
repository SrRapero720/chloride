package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.LightUpdates;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

// APPLIES AFTER SODIUM (1000), WHICH ADDS ITS LINES TO THE SAME LISTS THIS MIXIN KEEPS BETWEEN REFRESHES
@Mixin(value = DebugScreenOverlay.class, priority = 1100)
public class SteadyDebugMixin {
    @Unique private static final long TICK_MS = 50L;
    @Unique private static final String RENDER_LINES = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;extractLines(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;ZI)V";

    @Shadow @Final private Minecraft minecraft;
    @Unique private List<String> chloride$game;
    @Unique private List<String> chloride$system;
    @Unique private long chloride$refreshedMs;
    @Unique private boolean chloride$refresh = true;

    // DECIDES ONCE PER FRAME IF THE TEXT AND THE TWO TARGET RAYCASTS BEHIND IT ARE REBUILT OR REUSED
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void inject$scheduleRefresh(final CallbackInfo ci) {
        if (!ChlorideConfig.ui.debug.steady) {
            this.chloride$refresh = true;
            return;
        }
        final long now = Util.getMillis();
        this.chloride$refresh = this.chloride$game == null || this.chloride$system == null
                || now - this.chloride$refreshedMs >= ChlorideConfig.ui.debug.interval * TICK_MS;
        if (this.chloride$refresh) this.chloride$refreshedMs = now;
    }

    // EVERY LINE COMES FROM AN ENTRY, THE TARGET RAYCASTS INCLUDED, SO NO ENTRY RUNS BETWEEN TWO REFRESHES
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntry;display(Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/chunk/LevelChunk;)V"))
    private void wrap$displayEntry(final DebugScreenEntry entry, final DebugScreenDisplayer displayer, final Level level, final LevelChunk clientChunk, final LevelChunk serverChunk, final Operation<Void> original) {
        if (this.chloride$refresh) original.call(entry, displayer, level, clientChunk, serverChunk);
    }

    // THE LISTS ARE HANDED OUT AS COPIES, THE LIGHT UPDATES REMINDER IS APPENDED TO THEM EVERY FRAME
    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = RENDER_LINES, ordinal = 0), index = 1)
    private List<String> wrap$collectGame(final List<String> lines) {
        final boolean steady = ChlorideConfig.ui.debug.steady;
        if (steady && (this.chloride$refresh || this.chloride$game == null)) this.chloride$game = lines;
        final List<String> shown = steady ? new ArrayList<>(this.chloride$game) : lines;
        // THE DEBUG TEXT EVENT OF NEOFORGE IS GONE, SO BOTH LOADERS ADD THE REMINDER HERE, ONLY WHILE F3 IS OPEN
        if (this.minecraft.debugEntries.isOverlayVisible()) LightUpdates.warn(shown);
        return shown;
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = RENDER_LINES, ordinal = 1), index = 1)
    private List<String> wrap$collectSystem(final List<String> lines) {
        if (!ChlorideConfig.ui.debug.steady) return lines;
        if (this.chloride$refresh || this.chloride$system == null) this.chloride$system = lines;
        return new ArrayList<>(this.chloride$system);
    }
}
