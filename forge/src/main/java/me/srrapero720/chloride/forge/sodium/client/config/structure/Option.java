package me.srrapero720.chloride.forge.sodium.client.config.structure;

import me.srrapero720.chloride.forge.sodium.api.config.option.OptionImpact;
import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.AbstractOptionList;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.Control;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.ControlElement;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** One option of a settings session, read through its handle over Embeddium's model. */
public class Option {
    final ResourceLocation id;
    protected final NativeOption<?> handle;

    Option(final NativeOption<?> handle) {
        this.id = handle.id();
        this.handle = handle;
    }

    /** Returns the label of the option. */
    public Component getName() {
        return this.handle.name();
    }

    /** Returns the text shown when hovering the option. */
    public Component getTooltip() {
        return this.handle.tooltip();
    }

    /** Returns the performance cost advertised by the option, or null when it advertises none. */
    @Nullable
    public OptionImpact getImpact() {
        final String impact = this.handle.impact();
        return impact == null ? null : OptionImpact.valueOf(impact);
    }

    /** Returns whether the option can be changed right now. */
    public boolean isEnabled() {
        return this.handle.available();
    }

    /** Returns whether the option holds a pending value, always false for options without a value. */
    public boolean hasChanged() {
        return false;
    }

    /** Sets the pending value back to the default, doing nothing for options without a value. */
    public void resetToDefault() {}

    /** Returns a control drawing the option with Embeddium's own element, for the shapes the screens do not know. */
    public Control getControl() {
        return new Control() {
            @Override
            public Option getOption() {
                return Option.this;
            }

            @Override
            public ControlElement createElement(final Screen screen, final AbstractOptionList list, final Dim2i dim, final ColorTheme theme) {
                return new Wrapped(Option.this, list, dim, theme, Option.this.handle.element(dim.x(), dim.y(), dim.width(), dim.height()));
            }
        };
    }

    // EMBEDDIUM'S ELEMENT KEEPS THE POSITION IT WAS BUILT AT, SO THE SCROLL OF THE LIST IS APPLIED AROUND IT
    private static final class Wrapped extends ControlElement {
        private final Option option;
        private final GuiEventListener element;

        private Wrapped(final Option option, final AbstractOptionList list, final Dim2i dim, final ColorTheme theme, final GuiEventListener element) {
            super(list, dim, theme);
            this.option = option;
            this.element = element;
        }

        @Override
        public Option getOption() {
            return this.option;
        }

        @Override
        public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
            final int scroll = this.list.getScrollAmount();
            this.hovered = this.isMouseOver(mouseX, mouseY);
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, -scroll, 0.0F);
            ((Renderable) this.element).render(graphics, mouseX, mouseY + scroll, delta);
            graphics.pose().popPose();
        }

        @Override
        public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
            return this.element.mouseClicked(mouseX, mouseY + this.list.getScrollAmount(), button);
        }

        @Override
        public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
            return this.element.mouseReleased(mouseX, mouseY + this.list.getScrollAmount(), button);
        }

        @Override
        public boolean mouseDragged(final double mouseX, final double mouseY, final int button, final double deltaX, final double deltaY) {
            return this.element.mouseDragged(mouseX, mouseY + this.list.getScrollAmount(), button, deltaX, deltaY);
        }

        @Override
        public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
            return this.element.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public void setFocused(final boolean focused) {
            super.setFocused(focused);
            this.element.setFocused(this.isFocused());
        }
    }
}
