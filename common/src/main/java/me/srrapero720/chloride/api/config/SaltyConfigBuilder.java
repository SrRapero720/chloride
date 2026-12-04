package me.srrapero720.chloride.api.config;

import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ConfigBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.EnumOptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Sodium's config builder extended with the option types Chloride's settings screens can draw. The builder
 * Sodium hands to a {@code ConfigEntryPoint} always implements this interface, so it is safe to cast:
 *
 * <pre>{@code
 * public void registerConfigLate(ConfigBuilder builder) {
 *     SaltyConfigBuilder salty = SaltyConfigBuilder.of(builder);
 *     group.addOption(salty.createIdentifierListOption(id).setName(..).setTooltip(..).setBinding(..));
 * }
 * }</pre>
 *
 * These options are only registered while one of Chloride's screens is active, because Sodium's own screen
 * cannot render them. Check {@code SaltyConfigBuilder.available()} before registering one.
 */
public interface SaltyConfigBuilder extends ConfigBuilder {
    /** Casts Sodium's builder to this interface. */
    static SaltyConfigBuilder of(final ConfigBuilder builder) {
        return (SaltyConfigBuilder) builder;
    }

    /** True while the active settings screen is one of Chloride's, the only ones that draw these options. */
    static boolean available() {
        return SettingsScreens.extended();
    }

    /** Creates a text option, drawn as an inline edit box. */
    StringOptionBuilder createStringOption(ResourceLocation id);

    /** Creates an option holding a list of identifiers, drawn as a foldable list with a row per entry and one to add more. */
    IdentifierListOptionBuilder createIdentifierListOption(ResourceLocation id);

    /** Creates an option holding one string out of a set, drawn as a dropdown or as one flag row per value. */
    ChoiceOptionBuilder createChoiceOption(ResourceLocation id);

    /**
     * Creates an enum option drawn as a dropdown instead of Sodium's cycling bars. The returned builder is
     * Sodium's own, so the option keeps working on every screen and only its looks change on Chloride's.
     */
    <E extends Enum<E>> EnumOptionBuilder<E> createDropdownEnumOption(ResourceLocation id, Class<E> enumClass);

    /** Creates an option that runs something instead of holding a value, drawn as a button. */
    ActionOptionBuilder createActionOption(ResourceLocation id);

    /**
     * Hides an option registered by another mod, together with its group when nothing else is left in it.
     * Never hide an option another one depends on: Sodium refuses to build a config with a missing dependency.
     */
    void hideOption(ResourceLocation id);

    /**
     * Replaces a page of another mod with one of your own, which is how a screen that mod opens externally
     * can be brought into the settings instead.
     *
     * @param configId    The config id of the mod owning the page.
     * @param name        The name of the page to replace, the same component the mod registered it with.
     * @param replacement The page shown in its place.
     */
    void replacePage(String configId, Component name, PageBuilder replacement);
}
