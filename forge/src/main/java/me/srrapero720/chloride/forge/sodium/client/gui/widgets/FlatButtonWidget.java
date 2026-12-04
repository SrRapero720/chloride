package me.srrapero720.chloride.forge.sodium.client.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.forge.sodium.client.gui.ButtonTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.Colors;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Flat text button: a fill that lights up under the cursor, or a frame when it draws no fill. */
public class FlatButtonWidget extends AbstractWidget {
    public static final ButtonTheme DEFAULT_THEME = new ButtonTheme(Colors.FOREGROUND, Colors.FOREGROUND, Colors.FOREGROUND_DISABLED,
            Colors.BACKGROUND_HOVER, Colors.BACKGROUND_DEFAULT, Colors.BACKGROUND_LIGHT);
    private static final int LEFT_PADDING = 8;

    @Nullable
    private final Component label;
    private final Runnable action;
    private final boolean drawBackground;
    private final boolean leftAlign;
    private final ButtonTheme theme;
    private boolean enabled = true;
    private boolean visible = true;

    public FlatButtonWidget(final Dim2i dim, @Nullable final Component label, final Runnable action, final boolean drawBackground,
                            final boolean leftAlign, final ButtonTheme theme) {
        super(dim);
        this.label = label;
        this.action = action;
        this.drawBackground = drawBackground;
        this.leftAlign = leftAlign;
        this.theme = theme;
    }

    public FlatButtonWidget(final Dim2i dim, @Nullable final Component label, final Runnable action, final boolean drawBackground,
                            final boolean leftAlign) {
        this(dim, label, action, drawBackground, leftAlign, DEFAULT_THEME);
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
        if (!this.visible) return;
        this.hovered = this.isMouseOver(mouseX, mouseY);
        if (this.drawBackground)
            this.drawRect(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(),
                    !this.enabled ? this.theme.bgInactive : this.hovered ? this.theme.bgHighlight : this.theme.bgDefault);
        final Component text = this.getRenderedLabel();
        if (text != null) {
            final int x = this.leftAlign ? this.getX() + LEFT_PADDING : this.getCenterX() - this.font.width(text) / 2;
            this.drawString(graphics, text, x, this.getCenterY() - this.font.lineHeight / 2, this.getTextColor());
        }
        // A BUTTON WITHOUT A FILL IS OUTLINED, ANY OTHER ONLY WHILE THE KEYBOARD FOCUS IS ON IT
        if (!this.drawBackground || this.enabled && this.isFocused())
            this.drawBorder(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), Colors.BUTTON_BORDER);
    }

    protected int getTextColor() {
        return this.enabled ? this.theme.themeLighter : this.theme.themeDarker;
    }

    @Nullable
    protected Component getRenderedLabel() {
        return this.label;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (!this.enabled || !this.visible || button != InputConstants.MOUSE_BUTTON_LEFT || !this.isMouseOver(mouseX, mouseY)) return false;
        this.doAction();
        return true;
    }

    @Override
    public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
        if (!this.isFocused() || !CommonInputs.selected(keyCode)) return false;
        this.doAction();
        return true;
    }

    protected void doAction() {
        this.action.run();
        this.playClickSound();
    }

    /** Sets whether the button reacts to clicks and keys, a disabled one is drawn dimmed. */
    public void setEnabled(final boolean enabled) {
        this.enabled = enabled;
    }

    /** Returns whether the button reacts to clicks and keys. */
    public boolean isEnabled() {
        return this.enabled;
    }

    /** Sets whether the button is drawn, a hidden one also ignores clicks and focus. */
    public void setVisible(final boolean visible) {
        this.visible = visible;
    }

    /** Returns whether the button is drawn. */
    public boolean isVisible() {
        return this.visible;
    }

    @Nullable
    @Override
    public ComponentPath nextFocusPath(final FocusNavigationEvent event) {
        return this.enabled && this.visible ? super.nextFocusPath(event) : null;
    }
}
