package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.impl.FastBlocks;
import me.srrapero720.chloride.impl.TrueBrightness;
import me.srrapero720.chloride.impl.sodium.OptionInsertions;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionFlag;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionImpact;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ConfigBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.EnumOptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionPageBuilder;
import me.srrapero720.chloride.forge.sodium.client.gui.SodiumConfigBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static me.srrapero720.chloride.Chloride.id;
import static me.srrapero720.chloride.impl.sodium.SodiumFeatures.*;

/**
 * Adds Chloride's options to Sodium's own General and Performance pages. The public config API can replace or
 * overlay an option of another mod (see {@code ChlorideConfigIntegration#registerConfigLate}) but cannot add new
 * ones to its pages, so these are queued after the Sodium option they extend or appended as a group of their own.
 */
@Mixin(value = SodiumConfigBuilder.class, remap = false)
public class SodiumConfigBuilderMixin {

    // THESE BELONG NEXT TO THE SODIUM OPTION THEY EXTEND: QUEUED HERE, SLOTTED IN WHILE SODIUM FILLS THAT GROUP
    // THE BUILDER COMES THROUGH @Local, SODIUM 0.9.4 ADDED A PARAMETER TO THE PAGE BUILDERS
    @Inject(method = "buildGeneralPage", at = @At("HEAD"))
    private void chloride$queueInsertions(final CallbackInfoReturnable<OptionPageBuilder> cir, @Local(argsOnly = true) final ConfigBuilder b) {
        OptionInsertions.after(ResourceLocation.parse("sodium:general.fullscreen_resolution"),
                b.createBooleanOption(id("disableBorderlessOptimizations"))
                        .setName(Component.translatable("chloride.general.screen.borderless.optimization"))
                        .setTooltip(Component.translatable("chloride.general.screen.borderless.optimization.desc"))
                        .setStorageHandler(STORAGE)
                        .setImpact(OptionImpact.HIGH)
                        .setDefaultValue(false)
                        .setBinding(v -> {
                            ChlorideConfig.fullscreen.disableBorderlessOptimizations = v;
                            Borderless.reloadFullscreenMode();
                        }, () -> ChlorideConfig.fullscreen.disableBorderlessOptimizations));

        OptionInsertions.after(ResourceLocation.parse("sodium:general.gamma"),
                b.createEnumOption(id("trueBrightness"), TrueBrightness.class)
                        .setName(Component.translatable("chloride.general.truebrightness.title"))
                        .setTooltip(Component.translatable("chloride.general.truebrightness.desc"))
                        .setElementNameProvider(EnumOptionBuilder.nameProviderFrom(
                                Component.translatable("options.off"),
                                Component.translatable("chloride.general.truebrightness.brighter"),
                                Component.translatable("chloride.general.truebrightness.brightest")))
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(TrueBrightness.OFF)
                        .setBinding(v -> ChlorideConfig.world.trueBrightness = v, () -> ChlorideConfig.world.trueBrightness));
    }

    @ModifyReturnValue(method = "buildGeneralPage", at = @At("RETURN"))
    private OptionPageBuilder chloride$general(final OptionPageBuilder page, @Local(argsOnly = true) final ConfigBuilder b) {
        return page.addOptionGroup(b.createOptionGroup()
                .addOption(b.createIntegerOption(id("screenEffectScale"))
                        .setName(Component.translatable("options.screenEffectScale"))
                        .setTooltip(Component.translatable("options.screenEffectScale.tooltip"))
                        .setValueFormatter(PERCENT)
                        .setRange(0, 100, 1)
                        .setStorageHandler(VANILLA_STORAGE)
                        .setImpact(OptionImpact.LOW)
                        .setDefaultValue(100)
                        .setBinding(v -> Minecraft.getInstance().options.screenEffectScale().set(v / 100d),
                                () -> (int) Math.round(Minecraft.getInstance().options.screenEffectScale().get() * 100))));
    }

    @ModifyReturnValue(method = "buildPerformancePage", at = @At("RETURN"))
    private OptionPageBuilder chloride$performance(final OptionPageBuilder page, @Local(argsOnly = true) final ConfigBuilder b) {
        return page.addOptionGroup(b.createOptionGroup()
                .addOption(b.createBooleanOption(id("fastChests"))
                        .setName(Component.translatable("chloride.performance.fastchest.title"))
                        .setTooltip(Component.translatable("chloride.performance.fastchest.desc"))
                        .setStorageHandler(STORAGE)
                        .setImpact(OptionImpact.MEDIUM)
                        .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD, OptionFlag.REQUIRES_GAME_RESTART)
                        .setEnabled(FastBlocks.canUseOnChests())
                        .setDefaultValue(false)
                        .setBinding(v -> {
                            ChlorideConfig.fastBlocks.chests = v;
                            Chloride.PLATFORM.fastBlocksUpdated(true);
                        }, () -> ChlorideConfig.fastBlocks.chests))
                .addOption(b.createBooleanOption(id("fastBeds"))
                        .setName(Component.translatable("chloride.performance.fastbeds.title"))
                        .setTooltip(Component.translatable("chloride.performance.fastbeds.desc"))
                        .setStorageHandler(STORAGE)
                        .setImpact(OptionImpact.MEDIUM)
                        .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD, OptionFlag.REQUIRES_GAME_RESTART)
                        .setDefaultValue(false)
                        .setBinding(v -> {
                            ChlorideConfig.fastBlocks.beds = v;
                            Chloride.PLATFORM.fastBlocksUpdated(false);
                        }, () -> ChlorideConfig.fastBlocks.beds)));
    }
}
