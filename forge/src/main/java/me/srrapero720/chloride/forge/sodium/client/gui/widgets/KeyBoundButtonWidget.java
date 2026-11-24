package me.srrapero720.chloride.forge.sodium.client.gui.widgets;

import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Flat button that also fires on Alt plus a letter key, underlining that letter while Alt is held. */
public class KeyBoundButtonWidget extends FlatButtonWidget {
    private final int key;
    private final Component shortcutLabel;

    public KeyBoundButtonWidget(final Dim2i dim, final Component label, final Runnable action, final boolean drawBackground,
                                final boolean leftAlign, final int key) {
        super(dim, label, action, drawBackground, leftAlign);
        this.key = key;
        // THE FIRST LETTER MATCHING THE KEY GETS THE UNDERLINE, WITHOUT ONE THE KEY IS APPENDED IN BRACKETS
        final String text = label.getString();
        final char letter = Character.toLowerCase((char) key);
        int index = -1;
        for (int i = 0; i < text.length() && index < 0; i++) {
            if (Character.toLowerCase(text.charAt(i)) == letter) index = i;
        }
        this.shortcutLabel = index < 0
                ? Component.empty().append(label).append(" [").append(Component.literal(String.valueOf((char) key)).withStyle(ChatFormatting.UNDERLINE)).append("]")
                : Component.literal(text.substring(0, index)).append(Component.literal(text.substring(index, index + 1)).withStyle(ChatFormatting.UNDERLINE))
                .append(text.substring(index + 1));
    }

    @Nullable
    @Override
    protected Component getRenderedLabel() {
        return this.isEnabled() && Screen.hasAltDown() ? this.shortcutLabel : super.getRenderedLabel();
    }

    /** Runs the action when Alt and the bound key are down and returns true when it did. */
    public boolean tryActivateShortcut(final int keyCode, final int modifiers) {
        if (!this.isEnabled() || !this.isVisible() || (modifiers & GLFW.GLFW_MOD_ALT) == 0 || keyCode != this.key) return false;
        this.doAction();
        return true;
    }
}
