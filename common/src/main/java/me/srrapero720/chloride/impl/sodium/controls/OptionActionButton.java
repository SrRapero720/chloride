package me.srrapero720.chloride.impl.sodium.controls;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.Chloride;
import net.caffeinemc.mods.sodium.client.gui.Colors;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.caffeinemc.mods.sodium.client.gui.widgets.AbstractWidget;
import net.caffeinemc.mods.sodium.client.util.Dim2i;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;

import java.util.function.BooleanSupplier;

/** Square icon button for an undo or reset action, standing alone or in a trailing slot of an option row. */
public class OptionActionButton extends AbstractWidget {
    public enum Type {
        UNDO(Chloride.id("textures/gui/undo.png")), RESET(Chloride.id("textures/gui/reset.png"));

        public final Identifier icon;
        Type(final Identifier icon) {
            this.icon = icon;
        }
    }

    private final AbstractWidget parent;
    private final Type type;
    private final BooleanSupplier shown;
    private final Runnable action;

    public OptionActionButton(final Dim2i dim, final Type type, final BooleanSupplier shown, final Runnable action) {
        super(square(dim));
        this.parent = null;
        this.type = type;
        this.shown = shown;
        this.action = action;
    }

    /** Creates a square action button in a right-aligned slot of {@code parent}. */
    public OptionActionButton(final AbstractWidget parent, final Type type, final BooleanSupplier shown, final Runnable action) {
        super(new Dim2i(0, 0, parent.getHeight(), parent.getHeight()));
        this.parent = parent;
        this.type = type;
        this.shown = shown;
        this.action = action;
    }

    private static Dim2i square(final Dim2i dim) {
        if (dim.width() != dim.height()) throw new IllegalArgumentException("Option action buttons must be square");
        return dim;
    }

    @Override
    public int getX() {
        return this.parent == null ? super.getX() : this.parent.getLimitX() - (2 - this.type.ordinal()) * this.getWidth();
    }

    @Override
    public int getY() {
        return this.parent == null ? super.getY() : this.parent.getY();
    }

    public boolean shown() {
        return this.shown.getAsBoolean();
    }

    public Type type() {
        return this.type;
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
        if (!this.shown()) return;
        this.hovered = this.isMouseOver(mouseX, mouseY);
        this.drawRect(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), this.hovered ? Colors.BACKGROUND_HOVER : Colors.BACKGROUND_MEDIUM);
        VideoSettingsScreen.renderIconWithSpacing(graphics, this.type.icon, 0xffffffff, false, this.getX(), this.getY(), this.getHeight(), 2);
        if (this.isFocused()) {
            this.drawBorder(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), Colors.BUTTON_BORDER);
        }
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || !this.shown() || !this.isMouseOver(event.x(), event.y())) return false;
        this.activate();
        return true;
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        if (!this.isFocused() || !this.shown() || !event.isSelection()) return false;
        this.activate();
        return true;
    }

    @Override
    public ComponentPath nextFocusPath(final FocusNavigationEvent event) {
        return this.shown() ? super.nextFocusPath(event) : null;
    }

    private void activate() {
        this.action.run();
        this.playClickSound();
    }
}
