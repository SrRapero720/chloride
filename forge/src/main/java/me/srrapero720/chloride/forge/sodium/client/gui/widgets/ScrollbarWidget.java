package me.srrapero720.chloride.forge.sodium.client.gui.widgets;

import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.Util;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntConsumer;

/** Scroll position over a content longer than its viewport, with a draggable thumb. */
public class ScrollbarWidget extends AbstractWidget {
    private static final int TRACK_COLOR = 0x96323232;
    private static final int THUMB_COLOR = 0x96646464;
    private static final long SHOW_MS = 1_000L;

    private final boolean horizontal;
    private final boolean alwaysShow;
    @Nullable
    private final IntConsumer onScrollChange;
    private int visible;
    private int total;
    private int scroll;
    private long scrolledAt;
    private boolean dragging;

    public ScrollbarWidget(final Dim2i dim, final boolean horizontal, final boolean alwaysShow, @Nullable final IntConsumer onScrollChange) {
        super(dim);
        this.horizontal = horizontal;
        this.alwaysShow = alwaysShow;
        this.onScrollChange = onScrollChange;
    }

    /** Sets the viewport and content lengths, keeping the position inside the new bounds. */
    public void setScrollbarContext(final int visible, final int total) {
        this.visible = visible;
        this.total = total;
        this.scrollTo(this.scroll);
    }

    /** Sets the content length, with the length of the bar itself as the viewport. */
    public void setScrollbarContext(final int total) {
        this.setScrollbarContext(this.horizontal ? this.getWidth() : this.getHeight(), total);
    }

    /** Returns whether the content is longer than the viewport. */
    public boolean canScroll() {
        return this.total > this.visible;
    }

    /** Returns how many pixels the content is scrolled. */
    public int getScrollAmount() {
        return this.scroll;
    }

    /** Moves the position by {@code amount} pixels, clamped to the content. */
    public void scroll(final int amount) {
        this.scrollTo(this.scroll + amount);
    }

    /** Sets the position to {@code target} pixels, clamped to the content, and notifies the scroll listener when it moved. */
    public void scrollTo(final int target) {
        final int clamped = Math.max(0, Math.min(this.total - this.visible, target));
        if (clamped == this.scroll) return;
        this.scroll = clamped;
        this.scrolledAt = Util.getMillis();
        if (this.onScrollChange != null) this.onScrollChange.accept(clamped);
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
        if (!this.canScroll()) return;
        // AN AUTO-HIDING BAR SHOWS WHILE HOVERED, DRAGGED OR FOR A SECOND AFTER THE LAST SCROLL
        if (!this.alwaysShow && !this.dragging && !this.isMouseOver(mouseX, mouseY) && Util.getMillis() - this.scrolledAt > SHOW_MS) return;
        this.drawRect(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), TRACK_COLOR);
        final Thumb thumb = this.thumb();
        if (this.horizontal) this.drawRect(graphics, this.getX() + thumb.start, this.getY(), this.getX() + thumb.end, this.getLimitY(), THUMB_COLOR);
        else this.drawRect(graphics, this.getX(), this.getY() + thumb.start, this.getLimitX(), this.getY() + thumb.end, THUMB_COLOR);
    }

    // A PRESS ON THE THUMB STARTS A DRAG, A PRESS ON THE TRACK PAGES ONE VIEWPORT TOWARDS THE CURSOR
    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (!this.canScroll() || !this.isMouseOver(mouseX, mouseY)) return false;
        final double offset = this.horizontal ? mouseX - this.getX() : mouseY - this.getY();
        final Thumb thumb = this.thumb();
        if (offset >= thumb.start && offset <= thumb.end) this.dragging = true;
        else this.scroll(offset > thumb.start ? this.visible : -this.visible);
        return true;
    }

    @Override
    public boolean mouseDragged(final double mouseX, final double mouseY, final int button, final double deltaX, final double deltaY) {
        if (!this.dragging) return false;
        // ONE PIXEL OF THUMB TRAVEL MOVES total / visible PIXELS OF CONTENT
        this.scroll((int) Math.round((this.horizontal ? deltaX : deltaY) * this.total / this.visible));
        return true;
    }

    @Override
    public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
        this.dragging = false;
        return false;
    }

    @Override
    public void updateNarration(final NarrationElementOutput output) {}

    @Nullable
    @Override
    public ComponentPath nextFocusPath(final FocusNavigationEvent event) {
        return null;
    }

    // THE THUMB SPANS THE SHARE OF THE CONTENT IN VIEW, AT LEAST ONE PIXEL, AFTER THE SHARE SCROLLED PAST
    private Thumb thumb() {
        final int length = this.horizontal ? this.getWidth() : this.getHeight();
        final int start = (int) Math.round((double) this.scroll / this.total * length);
        return new Thumb(start, start + Math.max(1, (int) Math.round((double) this.visible / this.total * length)));
    }

    private record Thumb(int start, int end) {}
}
