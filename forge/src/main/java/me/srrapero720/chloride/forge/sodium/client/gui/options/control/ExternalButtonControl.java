package me.srrapero720.chloride.forge.sodium.client.gui.options.control;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.forge.sodium.client.config.structure.ExternalButtonOption;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.Colors;
import me.srrapero720.chloride.forge.sodium.client.gui.Layout;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Control of an option that opens another screen: its label plus an underlined button text. */
public class ExternalButtonControl implements Control {
    public static final Component BASE_BUTTON_TEXT = Component.translatable("sodium.options.open_external_page_button");
    public static final String EXTERNAL_PAGE_PREFIX = "▶ ";

    private final ExternalButtonOption option;

    public ExternalButtonControl(final ExternalButtonOption option) {
        this.option = option;
    }

    /** Returns the button text: underlined with an accented arrow while enabled, struck through otherwise. */
    public static Component formatExternalButtonText(final boolean enabled, final ColorTheme theme) {
        if (!enabled) return BASE_BUTTON_TEXT.copy().withStyle(ChatFormatting.STRIKETHROUGH, ChatFormatting.GRAY);
        return Component.empty().append(BASE_BUTTON_TEXT.copy().withStyle(ChatFormatting.UNDERLINE))
                .append(Component.literal(" >").withStyle(Style.EMPTY.withColor(theme.theme & 0xFFFFFF)));
    }

    @Override
    public Option getOption() {
        return this.option;
    }

    @Override
    public ControlElement createElement(final Screen screen, final AbstractOptionList list, final Dim2i dim, final ColorTheme theme) {
        return new ControlElement(list, dim, theme) {
            @Override
            public Option getOption() {
                return ExternalButtonControl.this.option;
            }

            @Override
            public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
                final boolean enabled = ExternalButtonControl.this.option.isEnabled();
                this.hovered = this.isMouseOver(mouseX, mouseY);
                this.drawRect(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), this.hovered ? Colors.BACKGROUND_HOVER : Colors.BACKGROUND_LIGHT);
                final int baseline = this.getCenterY() + Layout.REGULAR_TEXT_BASELINE_OFFSET;
                this.drawString(graphics, ExternalButtonControl.this.option.getName(), this.getX() + Layout.OPTION_TEXT_SIDE_PADDING, baseline,
                        enabled ? Colors.FOREGROUND : Colors.FOREGROUND_DISABLED);
                final Component text = formatExternalButtonText(enabled, this.theme);
                this.drawString(graphics, text, this.getLimitX() - Layout.OPTION_TEXT_SIDE_PADDING - this.font.width(text), baseline, Colors.FOREGROUND);
            }

            @Override
            public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
                if (button != InputConstants.MOUSE_BUTTON_LEFT || !ExternalButtonControl.this.option.isEnabled() || !this.isMouseOver(mouseX, mouseY)) return false;
                this.playClickSound();
                ExternalButtonControl.this.option.getCurrentScreenConsumer().accept(screen);
                return true;
            }

            @Override
            public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
                if (!this.isFocused() || !CommonInputs.selected(keyCode)) return false;
                this.playClickSound();
                ExternalButtonControl.this.option.getCurrentScreenConsumer().accept(screen);
                return true;
            }
        };
    }
}
