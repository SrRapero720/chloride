package me.srrapero720.chloride.forge.sodium.client.gui.widgets;

import me.srrapero720.chloride.forge.sodium.client.gui.Dimensioned;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

/** Flat widget laid out over a {@link Dim2i}, with the drawing helpers every settings control shares. */
public abstract class AbstractWidget implements Renderable, GuiEventListener, NarratableEntry, Dimensioned {
    private static final String ELLIPSIS = "...";

    protected final Font font;
    private final Dim2i dim;
    protected boolean focused;
    protected boolean hovered;

    protected AbstractWidget(final Dim2i dim) {
        this.font = Minecraft.getInstance().font;
        this.dim = dim;
    }

    @Override
    public Dim2i getDimensions() {
        return this.dim;
    }

    /** Returns whether the cursor was over the widget on its last render. */
    public boolean isHovered() {
        return this.hovered;
    }

    @Override
    public boolean isMouseOver(final double mouseX, final double mouseY) {
        return mouseX >= this.getX() && mouseX < this.getLimitX() && mouseY >= this.getY() && mouseY < this.getLimitY();
    }

    /** Scrolls over both axes, the shape the settings screens are written against. */
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontal, final double vertical) {
        return false;
    }

    // THIS GAME VERSION ONLY SCROLLS VERTICALLY, SO ITS CALL IS FORWARDED TO THE TWO-AXIS ONE THE WIDGETS OVERRIDE
    @Override
    public final boolean mouseScrolled(final double mouseX, final double mouseY, final double delta) {
        return this.mouseScrolled(mouseX, mouseY, 0.0, delta);
    }

    @Override
    public ScreenRectangle getRectangle() {
        return new ScreenRectangle(this.getX(), this.getY(), this.getWidth(), this.getHeight());
    }

    @Override
    public boolean isFocused() {
        return this.focused;
    }

    // ONLY KEYBOARD NAVIGATION SHOWS A FOCUS, A CLICK NEVER LEAVES ONE BEHIND
    @Override
    public void setFocused(final boolean focused) {
        final InputType input = Minecraft.getInstance().getLastInputType();
        this.focused = focused && (input == InputType.KEYBOARD_TAB || input == InputType.KEYBOARD_ARROW);
    }

    @Nullable
    @Override
    public ComponentPath nextFocusPath(final FocusNavigationEvent event) {
        return this.isFocused() ? null : ComponentPath.leaf(this);
    }

    @Override
    public NarrationPriority narrationPriority() {
        return this.focused ? NarrationPriority.FOCUSED : this.hovered ? NarrationPriority.HOVERED : NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(final NarrationElementOutput output) {
        if (this.focused) output.add(NarratedElementType.USAGE, Component.translatable("narration.button.usage.focused"));
        else if (this.hovered) output.add(NarratedElementType.USAGE, Component.translatable("narration.button.usage.hovered"));
    }

    protected void drawString(final GuiGraphics graphics, final String text, final int x, final int y, final int color) {
        graphics.drawString(this.font, text, x, y, color);
    }

    protected void drawString(final GuiGraphics graphics, final Component text, final int x, final int y, final int color) {
        graphics.drawString(this.font, text, x, y, color);
    }

    protected void drawCenteredString(final GuiGraphics graphics, final Component text, final int x, final int y, final int color) {
        graphics.drawCenteredString(this.font, text, x, y, color);
    }

    protected void drawRect(final GuiGraphics graphics, final int x1, final int y1, final int x2, final int y2, final int color) {
        graphics.fill(x1, y1, x2, y2, color);
    }

    protected void drawBorder(final GuiGraphics graphics, final int x1, final int y1, final int x2, final int y2, final int color) {
        graphics.fill(x1, y1, x2, y1 + 1, color);
        graphics.fill(x1, y2 - 1, x2, y2, color);
        graphics.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        graphics.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    protected void playClickSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Cuts {@code text} down to the longest prefix that fits {@code width} with an ellipsis appended. */
    protected String truncateTextToFit(final String text, final int width) {
        if (this.font.width(text) <= width) return text;
        // BINARY SEARCH OVER THE PREFIX LENGTH: low ALWAYS FITS, high NEVER DOES
        final int available = width - this.font.width(ELLIPSIS);
        int low = 0;
        int high = text.length();
        while (high - low > 1) {
            final int middle = (low + high) >>> 1;
            if (this.font.width(text.substring(0, middle)) <= available) low = middle;
            else high = middle;
        }
        return text.substring(0, low).trim() + ELLIPSIS;
    }
}
