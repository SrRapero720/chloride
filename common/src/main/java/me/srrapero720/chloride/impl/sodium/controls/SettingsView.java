package me.srrapero720.chloride.impl.sodium.controls;

import me.srrapero720.chloride.impl.sodium.salty.SaltyEntry;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.forge.sodium.client.config.structure.EnumOption;
import me.srrapero720.chloride.forge.sodium.client.config.structure.ModOptions;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Page;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Option body of a settings screen, drawn with Sodium-like rows or with vanilla widgets. */
public interface SettingsView {
    /** Shows the groups of {@code page}: every option, or only the {@code matches} of a search when given. */
    void showPage(ModOptions mod, Page page, @Nullable Set<Option> matches);

    /** Shows the hits of a search over every mod, one section per mod. */
    void showResults(List<SaltySettingsScreen.Section> sections);

    /** Returns the options on show, in the order they are listed. */
    List<Option> shown();

    /** Returns the tooltip of the row under the cursor, or {@code null} when it has none. */
    @Nullable
    SaltySettingsScreen.Tip tooltipAt(int mouseX, int mouseY);

    /** Hands dropped files to the first enabled option on show that takes them, false when none does. */
    default boolean dropFiles(final List<Path> paths) {
        // NOT THE ROWS: A SINGLE-CHOICE LIST WITHOUT ENTRIES HAS NONE AND STILL TAKES FILES
        for (final Option option: this.shown()) {
            // A DISABLED OR LOCKED OPTION TAKES NO FILES EITHER
            if (!option.isEnabled()) continue;
            final SaltyEntry entry = SaltyOptions.get(SaltyOptions.id(option));
            if (entry != null && entry.drop(paths)) return true;
        }
        return false;
    }

    /** Returns the values an enum option accepts, in declaration order. */
    static <E extends Enum<E>> List<E> allowed(final EnumOption<E> option) {
        return Arrays.stream(option.enumClass.getEnumConstants()).filter(option::isValueAllowed).toList();
    }
}
