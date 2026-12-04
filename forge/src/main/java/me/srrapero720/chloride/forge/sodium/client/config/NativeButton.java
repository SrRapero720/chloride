package me.srrapero720.chloride.forge.sodium.client.config;

import com.mojang.blaze3d.platform.InputConstants;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.control.Control;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlElement;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import me.jellysquid.mods.sodium.client.util.Dim2i;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.ExternalButtonControl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.gui.theme.DefaultColors;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Embeddium option standing for a button that opens another screen. It holds no value and the session keeps its id. */
public final class NativeButton implements Option<Void>, Control<Void> {
    private static final ColorTheme THEME = new ColorTheme(DefaultColors.ELEMENT_ACTIVATED);
    private static final OptionStorage<?> STORAGE = new ConfigManager.Storage(() -> {});
    private static final int MAX_WIDTH = 65;
    private static final int TEXT_PADDING = 6;

    private final Component name;
    private final Component tooltip;
    private final BooleanSupplier enabled;
    private final Consumer<Screen> screen;

    public NativeButton(final Component name, final Component tooltip, final BooleanSupplier enabled, final Consumer<Screen> screen) {
        this.name = name;
        this.tooltip = tooltip;
        this.enabled = enabled;
        this.screen = screen;
    }

    /** Returns the action that opens the screen, handed the screen the button was pressed on. */
    public Consumer<Screen> screen() {
        return this.screen;
    }

    @Override
    public Component getName() {
        return this.name;
    }

    @Override
    public Component getTooltip() {
        return this.tooltip;
    }

    @Nullable
    @Override
    public OptionImpact getImpact() {
        return null;
    }

    @Override
    public Control<Void> getControl() {
        return this;
    }

    @Nullable
    @Override
    public Void getValue() {
        return null;
    }

    @Override
    public void setValue(final Void value) {}

    @Override
    public void reset() {}

    @Override
    public OptionStorage<?> getStorage() {
        return STORAGE;
    }

    @Override
    public boolean isAvailable() {
        return this.enabled.getAsBoolean();
    }

    @Override
    public boolean hasChanged() {
        return false;
    }

    @Override
    public void applyChanges() {}

    @Override
    public Collection<OptionFlag> getFlags() {
        return List.of();
    }

    @Override
    public Option<Void> getOption() {
        return this;
    }

    @Override
    public ControlElement<Void> createElement(final Dim2i dim) {
        return new Element(this, dim);
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    // EMBEDDIUM'S ROW WITH THE BUTTON TEXT OF THE SETTINGS SCREENS ON ITS RIGHT EDGE
    private static final class Element extends ControlElement<Void> {
        private final NativeButton button;

        private Element(final NativeButton button, final Dim2i dim) {
            super(button, dim);
            this.button = button;
        }

        @Override
        public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
            super.render(graphics, mouseX, mouseY, delta);
            final Component text = ExternalButtonControl.formatExternalButtonText(this.button.isAvailable(), THEME);
            this.drawString(graphics, text, this.dim.getLimitX() - TEXT_PADDING - this.font.width(text), this.dim.getCenterY() - this.font.lineHeight / 2, 0xFFFFFFFF);
        }

        // THE SCREEN ON SHOW IS THE ONE THE OPENED SCREEN GOES BACK TO
        @Override
        public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
            if (button != InputConstants.MOUSE_BUTTON_LEFT || !this.button.isAvailable() || !this.dim.containsCursor(mouseX, mouseY)) return false;
            this.playClickSound();
            this.button.screen.accept(Minecraft.getInstance().screen);
            return true;
        }

        @Override
        public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
            if (!this.isFocused() || !CommonInputs.selected(keyCode)) return false;
            this.playClickSound();
            this.button.screen.accept(Minecraft.getInstance().screen);
            return true;
        }
    }
}
