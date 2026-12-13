package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.LightUpdates;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugGroupContents;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// APPLIES AFTER SODIUM (1000), WHICH ADDS ITS LINES TO THE SAME BLOCKS THIS MIXIN KEEPS BETWEEN REFRESHES
@Mixin(value = DebugScreenOverlay.class, priority = 1100)
public class SteadyDebugMixin {
    @Unique private static final long TICK_MS = 50L;

    @Shadow @Final private Minecraft minecraft;
    // WHAT THE ENTRIES WROTE AT THE LAST REFRESH: THE LEFT AND RIGHT PRIORITY BLOCKS, THEN EVERY GROUP IN ITS ORDER
    @Unique private List<DebugGroupContents> chloride$kept;
    @Unique private long chloride$refreshedMs;
    // BUMPED BY THE GAME ON EVERY F3 TOGGLE AND ENTRY CHANGE, SO A REOPENED SCREEN NEVER SHOWS THE BLOCKS OF THE LAST ONE
    @Unique private long chloride$entriesVersion = -1L;
    @Unique private boolean chloride$refresh = true;

    // DECIDES ONCE PER FRAME IF THE TEXT AND THE TWO TARGET RAYCASTS BEHIND IT ARE REBUILT OR REUSED
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void inject$scheduleRefresh(final CallbackInfo ci) {
        if (!ChlorideConfig.ui.debug.steady) {
            this.chloride$refresh = true;
            return;
        }
        this.chloride$refresh = this.chloride$kept == null || this.minecraft.debugEntries.getCurrentlyEnabledVersion() != this.chloride$entriesVersion
                || Util.getMillis() - this.chloride$refreshedMs >= ChlorideConfig.ui.debug.interval * TICK_MS;
    }

    // EVERY LINE COMES FROM AN ENTRY, THE TARGET RAYCASTS INCLUDED, SO NO ENTRY RUNS BETWEEN TWO REFRESHES
    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntry;display(Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/chunk/LevelChunk;)V"))
    private boolean wrap$displayEntry(final DebugScreenEntry entry, final DebugScreenDisplayer displayer, final Level level, final LevelChunk clientChunk, final LevelChunk serverChunk) {
        return this.chloride$refresh;
    }

    // RIGHT BEFORE THE COLUMNS ARE LAID OUT: A REFRESH KEEPS COPIES OF THE BLOCKS, ANY OTHER FRAME PUTS THOSE COPIES BACK.
    // THE LIGHT UPDATES REMINDER IS ADDED AFTER THAT, ON EVERY FRAME AND ONLY WHILE F3 IS OPEN
    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugColumn;newFrame()V", ordinal = 0))
    private void inject$keepBlocks(final CallbackInfo ci, @Local(ordinal = 0) final DebugGroupContents left, @Local(ordinal = 1) final DebugGroupContents right,
                                   @Local final Map<DebugGroup, DebugGroupContents> groups) {
        if (ChlorideConfig.ui.debug.steady) {
            if (this.chloride$refresh) {
                final List<DebugGroupContents> kept = new ArrayList<>(groups.size() + 2);
                kept.add(chloride$copy(left));
                kept.add(chloride$copy(right));
                for (final DebugGroupContents contents: groups.values()) kept.add(chloride$copy(contents));
                this.chloride$kept = kept;
                this.chloride$refreshedMs = Util.getMillis();
                this.chloride$entriesVersion = this.minecraft.debugEntries.getCurrentlyEnabledVersion();
            } else {
                left.lines().clear();
                left.lines().addAll(this.chloride$kept.get(0).lines());
                right.lines().clear();
                right.lines().addAll(this.chloride$kept.get(1).lines());
                groups.clear();
                for (int i = 2; i < this.chloride$kept.size(); i++) groups.put(this.chloride$kept.get(i).group(), chloride$copy(this.chloride$kept.get(i)));
            }
        } else {
            this.chloride$kept = null;
        }
        if (this.minecraft.debugEntries.isOverlayVisible()) LightUpdates.warn(left.lines());
    }

    // UTILITY
    @Unique
    private static DebugGroupContents chloride$copy(final DebugGroupContents contents) {
        return new DebugGroupContents(contents.group(), new ArrayList<>(contents.lines()), new ArrayList<>(contents.facts()), new ArrayList<>(contents.customRenderers()));
    }
}
