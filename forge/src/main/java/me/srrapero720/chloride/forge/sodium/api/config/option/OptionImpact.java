package me.srrapero720.chloride.forge.sodium.api.config.option;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Performance cost an option advertises. Each constant maps to Embeddium's impact of the same name and position. */
public enum OptionImpact {
    LOW(ChatFormatting.GREEN), MEDIUM(ChatFormatting.YELLOW), HIGH(ChatFormatting.GOLD), VARIES(ChatFormatting.WHITE);

    private final Component name;

    OptionImpact(final ChatFormatting color) {
        // EMBEDDIUM SHIPS THE SAME KEYS AS SODIUM FOR THESE LABELS
        this.name = Component.translatable("sodium.option_impact." + this.name().toLowerCase(Locale.ROOT)).withStyle(color);
    }

    /** Returns the colored label shown next to options with this impact. */
    public Component getName() {
        return this.name;
    }
}
