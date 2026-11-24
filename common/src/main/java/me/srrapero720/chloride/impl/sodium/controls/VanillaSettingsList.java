package me.srrapero720.chloride.impl.sodium.controls;

import me.srrapero720.chloride.impl.sodium.salty.SaltyAction;
import me.srrapero720.chloride.impl.sodium.salty.SaltyEntry;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOption;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.mixins.impl.sodium.OptionAccessor;
import me.srrapero720.chloride.forge.sodium.api.config.option.SteppedValidator;
import me.srrapero720.chloride.forge.sodium.client.config.structure.*;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.ExternalButtonControl;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Vanilla option list built exclusively from Minecraft's regular menu widgets. */
public final class VanillaSettingsList extends ContainerObjectSelectionList<VanillaSettingsList.Entry> implements SettingsView {
    private static final int ROW_WIDTH = 310;
    private static final int ROW_HEIGHT = 25;
    private static final int CONTROL_GAP = 10;
    private static final int RESET_SIZE = 20;
    private static final int RESET_GAP = 2;

    private final SaltySettingsScreen screen;
    private final List<Option> shown = new ArrayList<>();
    @Nullable
    private Entry pending;

    public VanillaSettingsList(final SaltySettingsScreen screen, final Dim2i dim) {
        super(Minecraft.getInstance(), dim.width(), dim.height(), dim.y(), dim.getLimitY(), ROW_HEIGHT);
        this.screen = screen;
        this.setLeftPos(dim.x());
        this.centerListVertically = false;
        // THIS VERSION'S LISTS PAINT DIRT UNDER THEIR ROWS AND OVER THE TAB BAR AND THE FOOTER
        this.setRenderBackground(false);
        this.setRenderTopAndBottom(false);
    }

    @Override
    public int getRowWidth() {
        return Mth.clamp(this.getWidth() - 20, 1, ROW_WIDTH);
    }

    // THIS VERSION PINS THE SCROLLBAR AT width / 2 + 124, INSIDE THE SECOND COLUMN, NEWER ONES PLACE IT PAST THE ROWS
    @Override
    protected int getScrollbarPosition() {
        return this.x0 + this.width / 2 + this.getRowWidth() / 2 + 10;
    }

    @Override
    public void showPage(final ModOptions mod, final Page page) {
        this.showPage(mod, page, null);
    }

    @Override
    public void showPageResults(final ModOptions mod, final Page page, final List<Option> options) {
        final Set<Option> matches = Collections.newSetFromMap(new IdentityHashMap<>());
        matches.addAll(options);
        this.showPage(mod, page, matches);
    }

    private void showPage(final ModOptions mod, final Page page, @Nullable final Set<Option> matches) {
        this.clearEntries();
        this.shown.clear();
        this.pending = null;
        for (final OptionGroup group: page.groups()) {
            final List<Option> options = matches == null ? group.options() : group.options().stream().filter(matches::contains).toList();
            if (options.isEmpty()) continue;
            this.pending = null;
            if (group.name() != null) this.addEntry(Entry.header(group.name()));
            for (final Option option: options) this.addOption(option);
        }
        this.setScrollAmount(0.0);
    }

    @Override
    public void showResults(final List<SaltySettingsScreen.Section> sections) {
        this.clearEntries();
        this.shown.clear();
        this.pending = null;
        for (final SaltySettingsScreen.Section section: sections) {
            this.pending = null;
            this.addEntry(Entry.header(Component.literal(section.mod().name())));
            for (final Option option: section.options()) this.addOption(option);
        }
        this.setScrollAmount(0.0);
    }

    @Override
    public boolean dropFiles(final List<Path> paths) {
        for (final Option option: this.shown) {
            final SaltyEntry entry = SaltyOptions.get(idOf(option));
            if (entry != null && entry.drop(paths)) return true;
        }
        return false;
    }

    @Nullable
    @Override
    public SaltySettingsScreen.Tip tooltipAt(final int mouseX, final int mouseY) {
        return null;
    }

    private void addOption(final Option option) {
        this.shown.add(option);
        final SaltyEntry salty = SaltyOptions.get(idOf(option));
        final AbstractWidget control;
        if (salty instanceof final SaltyAction action) control = Button.builder(CommonComponents.optionNameValue(option.getName(), action.label()),
                button -> action.run()).build();
        else if (salty instanceof final SaltyOption.Text text) {
            final EditBox box = new EditBox(Minecraft.getInstance().font, 0, 0, 150, 20, option.getName());
            box.setMaxLength(text.maxLength);
            box.setHint(option.getName().copy().withStyle(ChatFormatting.GRAY));
            box.setValue(text.value());
            box.setResponder(text::value);
            control = box;
        } else if (salty instanceof final SaltyOption.Choices choices) {
            final List<String> values = choices.entries();
            if (values.isEmpty()) {
                final Button empty = Button.builder(CommonComponents.optionNameValue(option.getName(),
                        Component.translatable("chloride.settings.empty")), button -> {}).build();
                empty.active = false;
                control = empty;
            } else {
                control = CycleButton.builder(Component::literal)
                        .withValues(values)
                        .withInitialValue(choices.value())
                        .create(0, 0, 150, 20, option.getName(), (button, value) -> choices.value(value));
            }
        } else if (salty instanceof final SaltyOption.Identifiers identifiers) {
            final ResourceLocation id = idOf(option);
            final Component value = Component.translatable("chloride.settings.list.entries", identifiers.value().size());
            control = Button.builder(CommonComponents.optionNameValue(option.getName(), value),
                    button -> this.screen.toggleExpanded(id)).build();
            this.addControl(option, control, OptionRows.state(identifiers));
            if (this.screen.expanded(id) && option.isEnabled()) {
                this.pending = null;
                for (final ResourceLocation entry: List.copyOf(identifiers.value())) {
                    this.addControl(option, Button.builder(Component.literal(entry + "  ×"), button -> {
                                identifiers.value().remove(entry);
                                this.screen.refresh();
                            }).build(), null);
                }
                this.addControl(option, new IdentifierInput(identifiers), null);
                this.pending = null;
            }
            return;
        } else if (option instanceof final BooleanOption flag) control = CycleButton.onOffBuilder(flag.getValidatedValue()).create(0, 0, 150, 20, option.getName(), (button, value) -> flag.modifyValue(value));
        else if (option instanceof final IntegerOption number) control = new IntegerSlider(number);
        else if (option instanceof final EnumOption<?> choice) control = this.enumControl(choice);
        else if (option instanceof final ExternalButtonOption external) control = Button.builder(CommonComponents.optionNameValue(option.getName(),
                        ExternalButtonControl.BASE_BUTTON_TEXT),
                button -> external.getCurrentScreenConsumer().accept(this.screen)).build();
        else {
            final Button unsupported = Button.builder(CommonComponents.optionNameValue(option.getName(),
                    Component.translatable("chloride.settings.unsupported")), button -> {}).build();
            unsupported.active = false;
            control = unsupported;
        }

        // ONLY THE OPTIONS THAT HOLD A VALUE GET A RESET BUTTON
        this.addControl(option, control, salty instanceof final SaltyOption<?> value ? OptionRows.state(value)
                : option instanceof final StatefulOption<?> stateful ? OptionRows.state(stateful) : null);
    }

    private void addControl(final Option option, final AbstractWidget control, @Nullable final OptionRows.OptionState state) {
        if (this.pending == null || this.pending.full()) {
            this.pending = new Entry();
            this.addEntry(this.pending);
        }
        // A LOCKED OPTION REFUSES EVERY CHANGE, SO ITS RESET STAYS OFF
        final boolean locked = state != null && SaltyOptions.locked(idOf(option));
        this.pending.add(option, control, state == null ? null : new ResetButton(() -> !locked && state.appliedNonDefault().getAsBoolean(), () -> {
            state.reset().run();
            // THE CONTROLS ARE BUILT FROM THE VALUES, SO THE LIST IS REBUILT AND PUT BACK WHERE IT WAS
            final double scroll = this.getScrollAmount();
            this.screen.refresh();
            this.setScrollAmount(scroll);
        }));
    }

    private <E extends Enum<E>> AbstractWidget enumControl(final EnumOption<E> option) {
        final List<E> values = Arrays.stream(option.enumClass.getEnumConstants()).filter(option::isValueAllowed).toList();
        if (values.isEmpty()) {
            final Button empty = Button.builder(CommonComponents.optionNameValue(option.getName(),
                    Component.translatable("chloride.settings.empty")), button -> {}).build();
            empty.active = false;
            return empty;
        }
        return CycleButton.builder(option::getElementName)
                .withValues(values)
                .withInitialValue(option.getValidatedValue())
                .create(0, 0, 150, 20, option.getName(), (button, value) -> option.modifyValue(value));
    }

    private static ResourceLocation idOf(final Option option) {
        return ((OptionAccessor) option).chloride$id();
    }

    /** Identifier input committed with Enter, matching vanilla text-field keyboard behavior. */
    private final class IdentifierInput extends EditBox {
        private final SaltyOption.Identifiers identifiers;

        private IdentifierInput(final SaltyOption.Identifiers identifiers) {
            super(Minecraft.getInstance().font, 0, 0, 150, 20, Component.translatable("chloride.settings.list.add"));
            this.identifiers = identifiers;
            this.setHint(Component.translatable("chloride.settings.list.add").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
            if (!CommonInputs.selected(keyCode)) return super.keyPressed(keyCode, scanCode, modifiers);
            final ResourceLocation entry = ResourceLocation.tryParse(this.getValue());
            if (entry == null || this.identifiers.value().contains(entry)) return true;
            this.identifiers.value().add(entry);
            VanillaSettingsList.this.screen.refresh();
            return true;
        }
    }

    /** A regular vanilla slider which resolves Sodium's dynamic range whenever it is used. */
    private static final class IntegerSlider extends AbstractSliderButton {
        private final IntegerOption option;

        private IntegerSlider(final IntegerOption option) {
            super(0, 0, 150, 20, CommonComponents.EMPTY, normalized(option));
            this.option = option;
            this.updateMessage();
        }

        private static double normalized(final IntegerOption option) {
            final SteppedValidator range = option.getSteppedValidator();
            final int steps = Math.max(1, (range.max() - range.min()) / range.step());
            return (double) ((option.getValidatedValue() - range.min()) / range.step()) / steps;
        }

        private void sync() {
            this.value = normalized(this.option);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(this.option == null ? CommonComponents.EMPTY
                    : CommonComponents.optionNameValue(this.option.getName(), this.option.formatValue(this.option.getValidatedValue())));
        }

        @Override
        protected void applyValue() {
            final SteppedValidator range = this.option.getSteppedValidator();
            final int steps = Math.max(1, (range.max() - range.min()) / range.step());
            this.option.modifyValue(Math.min(range.max(), range.min() + (int) Math.round(this.value * steps) * range.step()));
        }
    }

    /** Square vanilla button with the reset icon, which stages the default of the option beside it. */
    private static final class ResetButton extends Button {
        private final BooleanSupplier resettable;

        private ResetButton(final BooleanSupplier resettable, final Runnable action) {
            super(0, 0, RESET_SIZE, RESET_SIZE, Component.translatable("chloride.settings.reset"), button -> action.run(), DEFAULT_NARRATION);
            this.resettable = resettable;
            this.setTooltip(Tooltip.create(this.getMessage()));
        }

        // THE MESSAGE ONLY FEEDS THE NARRATOR AND THE TOOLTIP, THE FACE OF THE BUTTON IS THE ICON
        @Override
        public void renderString(final GuiGraphics graphics, final Font font, final int color) {
            if (!this.active) graphics.setColor(1.0F, 1.0F, 1.0F, 0.4F);
            graphics.blit(OptionActionButton.Type.RESET.icon, this.getX() + 2, this.getY() + 2, 0.0F, 0.0F, 16, 16, 16, 16);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** One option of a row: its control, whether the control was built enabled and its reset button, if it has a value. */
    private record Cell(Option option, AbstractWidget control, boolean active, @Nullable ResetButton reset) {}

    static final class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        @Nullable
        private final Component header;
        private final List<Cell> cells = new ArrayList<>(2);
        private final List<AbstractWidget> widgets = new ArrayList<>(4);

        private Entry() {
            this.header = null;
        }

        private Entry(final Component header) {
            this.header = header;
        }

        private static Entry header(final Component label) {
            return new Entry(label.copy().withStyle(ChatFormatting.BOLD));
        }

        private void add(final Option option, final AbstractWidget control, @Nullable final ResetButton reset) {
            this.cells.add(new Cell(option, control, control.active, reset));
            this.widgets.add(control);
            if (reset != null) this.widgets.add(reset);
            control.setTooltip(Tooltip.create(option.getTooltip()));
        }

        private boolean full() {
            return this.cells.size() == 2;
        }

        @Override
        public void render(final GuiGraphics graphics, final int index, final int top, final int left, final int width, final int height,
                           final int mouseX, final int mouseY, final boolean hovering, final float delta) {
            final var font = Minecraft.getInstance().font;
            if (this.header != null) {
                graphics.drawCenteredString(font, this.header, left + width / 2, top + (height - font.lineHeight) / 2, 0xFFFFFFFF);
                return;
            }

            final int cellWidth = Math.max(1, (width - CONTROL_GAP) / 2);
            for (int cellIndex = 0; cellIndex < this.cells.size(); cellIndex++) {
                final Cell cell = this.cells.get(cellIndex);
                final int x = left + cellIndex * (cellWidth + CONTROL_GAP);
                final AbstractWidget control = cell.control();
                final ResetButton reset = cell.reset();
                control.active = cell.option().isEnabled() && cell.active();
                control.setPosition(x, top);
                control.setWidth(reset == null ? cellWidth : Math.max(1, cellWidth - RESET_SIZE - RESET_GAP));
                if (control instanceof final IntegerSlider slider) slider.sync();
                control.render(graphics, mouseX, mouseY, delta);
                if (reset == null) continue;
                reset.active = reset.resettable.getAsBoolean();
                reset.setPosition(x + cellWidth - RESET_SIZE, top);
                reset.render(graphics, mouseX, mouseY, delta);
            }
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return this.widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return this.widgets;
        }
    }
}
