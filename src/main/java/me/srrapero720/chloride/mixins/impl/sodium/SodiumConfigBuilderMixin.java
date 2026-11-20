package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.api.events.FastModelSettingsUpdate;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.impl.FastBlocks;
import me.srrapero720.chloride.impl.sodium.OptionInsertions;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionPageBuilder;
import net.caffeinemc.mods.sodium.client.gui.SodiumConfigBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static me.srrapero720.chloride.Chloride.id;
import static me.srrapero720.chloride.impl.sodium.SodiumFeatures.*;

/**
 * Injects Chloride's additive toggles directly into Sodium's own option pages. The public config API can replace or
 * overlay existing options (see {@code ChlorideConfigIntegration#registerOptionReplacement} for the fullscreen swap)
 * but cannot add brand-new options to another mod's page, so these are appended at the end of the relevant page.
 */
@Mixin(SodiumConfigBuilder.class)
public class SodiumConfigBuilderMixin {

    // THESE BELONG NEXT TO THE SODIUM OPTION THEY EXTEND, SO THEY ARE QUEUED HERE AND SLOTTED IN WHILE SODIUM IS STILL FILLING THAT GROUP.
    @Inject(method = "buildGeneralPage", at = @At("HEAD"))
    private void chloride$queueInsertions(final ConfigBuilder b, final CallbackInfoReturnable<OptionPageBuilder> callback) {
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
                b.createIntegerOption(id("extendedBrightness"))
                        .setName(Component.translatable("chloride.general.brightness.title"))
                        .setTooltip(Component.translatable("chloride.general.brightness.desc"))
                        .setValueFormatter(v -> v <= 100 ? Component.translatable("options.off")
                                : v >= 1_500 ? Component.translatable("chloride.general.brightness.full")
                                : Component.literal(v + "%"))
                        .setRange(100, 1_500, 50)
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(100)
                        .setBinding(v -> ChlorideConfig.world.brightness = v, () -> ChlorideConfig.world.brightness));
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
                            NeoForge.EVENT_BUS.post(new FastModelSettingsUpdate.ChestEvent());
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
                            NeoForge.EVENT_BUS.post(new FastModelSettingsUpdate.BedEvent());
                        }, () -> ChlorideConfig.fastBlocks.beds)));
    }
}
