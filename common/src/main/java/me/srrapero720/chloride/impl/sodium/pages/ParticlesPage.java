package me.srrapero720.chloride.impl.sodium.pages;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Particles;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ConfigBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionGroupBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionPageBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import static me.srrapero720.chloride.impl.sodium.SodiumFeatures.STORAGE;

/** Options of the Particles page. */
public final class ParticlesPage {
    private ParticlesPage() {}

    /** Builds the page with its option groups. */
    public static OptionPageBuilder build(final ConfigBuilder b) {
        final OptionPageBuilder page = b.createOptionPage().setName(Component.translatable("chloride.particles"));

        page.addOptionGroup(b.createOptionGroup()
                .addOption(b.createBooleanOption(Chloride.id("rainParticles"))
                        .setName(Component.translatable("chloride.particles.rain.title"))
                        .setTooltip(Component.translatable("chloride.particles.rain.desc"))
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(true)
                        .setEnabledProvider(state -> state.readBooleanOption(WorldPage.WEATHER), WorldPage.WEATHER)
                        .setBinding(v -> ChlorideConfig.particles.rain = v, () -> ChlorideConfig.particles.rain))
                .addOption(b.createBooleanOption(Chloride.id("rainDropParticles"))
                        .setName(Component.translatable("chloride.particles.rain.drop.title"))
                        .setTooltip(Component.translatable("chloride.particles.rain.drop.desc"))
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(true)
                        .setEnabledProvider(state -> state.readBooleanOption(WorldPage.WEATHER), WorldPage.WEATHER)
                        .setBinding(v -> ChlorideConfig.particles.rainDrops = v, () -> ChlorideConfig.particles.rainDrops))
                .addOption(b.createBooleanOption(Chloride.id("crackingBlockParticles"))
                        .setName(Component.translatable("chloride.particles.block.cracking.title"))
                        .setTooltip(Component.translatable("chloride.particles.block.cracking.desc"))
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(true)
                        .setBinding(v -> ChlorideConfig.particles.blockCracking = v, () -> ChlorideConfig.particles.blockCracking))
                .addOption(b.createBooleanOption(Chloride.id("destroyedBlockParticles"))
                        .setName(Component.translatable("chloride.particles.block.destroy.title"))
                        .setTooltip(Component.translatable("chloride.particles.block.destroy.desc"))
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(true)
                        .setBinding(v -> ChlorideConfig.particles.blockDestroyed = v, () -> ChlorideConfig.particles.blockDestroyed))
        );

        // ONE TOGGLE PER REGISTERED PARTICLE. SODIUM'S SCREEN DRAWS EVERY ROW AND CHOKES ON MODPACKS WITH
        // HUNDREDS OF THEM (ISSUE #174), SO IT KEEPS THE EXTERNAL LIST SCREEN AND ONLY CHLORIDE'S SCREENS,
        // WHICH CULL OFF-SCREEN ROWS, GET THEM INLINE.
        if (SettingsScreens.extended()) {
            final OptionGroupBuilder group = b.createOptionGroup().setName(Component.translatable("chloride.particles.list"));
            for (final ResourceLocation id: BuiltInRegistries.PARTICLE_TYPE.keySet().stream().sorted().toList()) {
                // AN ID OF ITS OWN, THE PARTICLE ID COULD BE THE OPTION ID OF THE MOD THAT ADDS THE PARTICLE
                group.addOption(b.createBooleanOption(Chloride.id(Particles.OPTION, id))
                        .setName(Component.literal(id.toString()))
                        .setTooltip(Component.translatable("chloride.particles.toggle.desc"))
                        .setStorageHandler(STORAGE)
                        .setDefaultValue(true)
                        .setBinding(v -> Particles.toggle(id, v), () -> !Particles.disabled(id)));
            }
            page.addOptionGroup(group);
        }

        return page;
    }
}
