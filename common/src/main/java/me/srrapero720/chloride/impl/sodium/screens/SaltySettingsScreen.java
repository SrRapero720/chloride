package me.srrapero720.chloride.impl.sodium.screens;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.controls.*;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOption;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.structure.*;
import me.srrapero720.chloride.forge.sodium.client.gui.Colors;
import me.srrapero720.chloride.forge.sodium.client.gui.Dimensioned;
import me.srrapero720.chloride.forge.sodium.client.gui.Layout;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.ExternalButtonControl;
import me.srrapero720.chloride.forge.sodium.client.gui.widgets.FlatButtonWidget;
import me.srrapero720.chloride.forge.sodium.client.gui.widgets.KeyBoundButtonWidget;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.*;

/**
 * Base of Chloride's settings screens. It owns the frame (style button, search bar and footer), the option
 * body, the floating dropdown, the tooltip and the apply / undo cycle of every mod's options. A style only
 * lays out its navigation between header and footer, through {@link #initContent}.
 */
public abstract class SaltySettingsScreen extends Screen implements Dimensioned {
    private static final Marker IT = MarkerManager.getMarker(SaltySettingsScreen.class.getSimpleName());
    protected static final int CONTENT_MIN_WIDTH = 505;
    protected static final int CONTENT_MAX_WIDTH = 555;
    protected static final int FRAME_MARGIN = Layout.CONTENT_BORDER_HEIGHT / 2;
    private static final int TOOLTIP_PADDING = 4;
    private static final int TOOLTIP_CURSOR_GAP = 12;
    private static final Component RESET_ALL = Component.translatable("chloride.settings.reset_all");

    private final SettingsScreens.Style style;
    private final Screen prev;
    private final List<ModOptions> mods;
    // IDENTIFIER LIST OPTIONS SHOWING THEIR ENTRIES
    private final Set<ResourceLocation> expanded = new HashSet<>();

    private Dim2i dim = new Dim2i(0, 0, 0, 0);
    // FLOATING CHOICE LIST OF THE OPEN DROPDOWN, DRAWN OVER THE BODY AND OUTSIDE THE LAYOUT
    private DropdownOverlay dropdown;
    private ModOptions mod;
    private Page page;
    private String query = "";
    private List<SearchHit> hits = List.of();
    // EVERY OPTION WITH ITS SEARCHABLE TEXT, BUILT BY THE FIRST SEARCH. THE OPTIONS ARE FIXED WHILE THE SCREEN LIVES
    private List<SearchHit> index;
    // THE WRAPPED LINES OF THE TOOLTIP ON SHOW, KEPT WHILE ITS TEXT IS THE SAME COMPONENT
    private Component tipText;
    private List<FormattedCharSequence> tipLines = List.of();
    private int tipWidth;
    private SettingsView list;
    private EnhancedSearchBar bar;
    private KeyBoundButtonWidget undo;
    private KeyBoundButtonWidget apply;
    private KeyBoundButtonWidget done;
    private List<KeyBoundButtonWidget> shortcuts = List.of();
    private OptionActionButton reset;
    private boolean relayout;
    private boolean resettable;
    private boolean peeking;

    protected SaltySettingsScreen(final Component title, final SettingsScreens.Style style, final Screen prev) {
        super(title);
        this.style = style;
        this.prev = prev;
        this.mods = ConfigManager.CONFIG.getModOptions().stream().filter(mod -> !mod.pages().isEmpty()).toList();
        // SODIUM ALWAYS LEADS THE LIST AND IS WHAT PEOPLE COME LOOKING FOR, SO ITS FOLDER OPENS FIRST
        this.mod = this.mods.get(0);
        this.page = firstPage(this.mod);

        // SODIUM DOES THE SAME BEFORE SHOWING ITS SCREEN: PULL EVERY OPTION BACK FROM ITS BINDING
        ConfigManager.CONFIG.resetAllOptionsFromBindings();
        SaltyOptions.undoAll();
    }

    /** Returns the text of a page tab, with Sodium's arrow in front of the pages that leave the settings. */
    public static Component pageLabel(final Page page) {
        return page instanceof ExternalPage
                ? Component.literal(ExternalButtonControl.EXTERNAL_PAGE_PREFIX).append(page.name())
                : page.name();
    }

    // EXTERNAL PAGES HAVE NOTHING TO SHOW INLINE, SO A MOD OPENS ON ITS FIRST PAGE WITH ACTUAL GROUPS
    protected static Page firstPage(final ModOptions mod) {
        for (final Page page: mod.pages()) {
            if (!(page instanceof ExternalPage)) return page;
        }
        return mod.pages().get(0);
    }

    @Override
    protected final void init() {
        ConfigManager.CONFIG.invalidateGlobalRebuildDependents();
        this.list = null;
        this.bar = null;
        this.undo = null;
        this.apply = null;
        this.done = null;
        this.reset = null;
        this.shortcuts = List.of();
        this.tipText = null;

        this.dim = this.frame();
        final int contentY = this.addHeader();
        final int footerY = this.addFooter();
        this.initContent(new Dim2i(this.getX(), contentY, this.getWidth(), Math.max(0, footerY - Layout.INNER_MARGIN - contentY)));
        if (this.list != null) this.refresh();
    }

    @Override
    public final void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
        if (this.relayout) {
            // SEARCH AND STYLE-SPECIFIC NAVIGATION MAY CHANGE THE BODY GEOMETRY, SO RELAYOUT HAPPENS OUTSIDE ITS EVENT
            this.relayout = false;
            // THE BAR IS RECREATED BY THE RELAYOUT, SO THE FOCUS IS HANDED BACK AND TYPING KEEPS GOING
            final boolean typing = this.searchFocused();
            this.rebuildWidgets();
            if (typing) this.focusSearch();
        }
        // HIDE UI IS HELD DOWN: DRAW NOTHING AT ALL, NOT EVEN THE DIMMED BACKGROUND
        if (this.peeking) return;

        this.resettable = this.defaults(false);
        this.updateActionState(this.hasPendingChanges());

        // THIS VERSION'S SCREENS LEAVE THE BACKGROUND TO EACH SUBCLASS
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        this.renderLayout(graphics, mouseX, mouseY, delta);
        if (this.dropdown != null) this.dropdown.render(graphics, mouseX, mouseY, delta);

        // WHATEVER THE FLOATING LIST COVERS HAS NO BUSINESS EXPLAINING ITSELF THROUGH A TOOLTIP
        if (this.dropdown != null && this.dropdown.isMouseOver(mouseX, mouseY)) return;
        Tip tip = this.layoutTooltipAt(mouseX, mouseY);
        if (tip == null && this.reset != null && this.reset.shown() && this.reset.isMouseOver(mouseX, mouseY))
            tip = new Tip(RESET_ALL, this.accent());
        if (tip == null && this.list != null) tip = this.list.tooltipAt(mouseX, mouseY);
        if (tip != null) this.drawTooltip(graphics, tip, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
        // ESCAPE DISMISSES THE FLOATING LIST BEFORE IT GETS ANYWHERE NEAR CLOSING THE SCREEN
        if (keyCode == InputConstants.KEY_ESCAPE && this.dropdown != null) {
            this.dropdown = null;
            return true;
        }
        // THE BAR EATS ESCAPE WHILE IT HOLDS A QUERY, SO CLEARING THE SEARCH DOES NOT CLOSE THE SCREEN
        return this.handleSearchKey(keyCode, scanCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (this.dropdown == null) return super.mouseClicked(mouseX, mouseY, button);
        // PICKING A CHOICE OR CLICKING ANYWHERE ELSE BOTH DISMISS THE LIST, AND NEITHER REACHES THE BODY
        if (!this.dropdown.mouseClicked(mouseX, mouseY, button)) this.dropdown = null;
        return true;
    }

    @Override
    public boolean mouseDragged(final double mouseX, final double mouseY, final int button, final double deltaX, final double deltaY) {
        if (this.dropdown != null) return this.dropdown.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double vertical) {
        // THE LIST SCROLLS ON ITS OWN. SCROLLING ANYWHERE ELSE DISMISSES IT, SINCE IT IS PINNED TO ITS ROW
        if (this.dropdown != null && this.dropdown.mouseScrolled(mouseX, mouseY, 0.0, vertical)) return true;
        this.dropdown = null;
        return super.mouseScrolled(mouseX, mouseY, vertical);
    }

    @Override
    public boolean keyReleased(final int keyCode, final int scanCode, final int modifiers) {
        for (final KeyBoundButtonWidget button: this.shortcuts) {
            if (button.tryActivateShortcut(keyCode, modifiers)) return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
        this.peeking = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onFilesDrop(final List<Path> paths) {
        // WHATEVER IS ON SHOW DECIDES WHAT TO DO WITH THE FILES, THE LIST IS REBUILT AROUND THE RESULT
        try {
            if (this.list != null && this.list.dropFiles(paths)) this.refresh();
        } catch (final RuntimeException e) {
            // THE DROP COMES FROM A WINDOW CALLBACK, WHERE AN EXCEPTION OF A HANDLER CLOSES THE GAME
            Chloride.LOGGER.error(IT, "Dropped files could not be handled", e);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        // SAME RULE AS THE DONE BUTTON AND SODIUM'S OWN SCREEN: PENDING CHANGES ARE APPLIED OR UNDONE FIRST
        return !this.hasPendingChanges();
    }

    @Override
    public void onClose() {
        // NOTHING IS COMMITTED UNLESS APPLY WAS PRESSED, SO LEAVING DROPS WHATEVER WAS PENDING. THE BODY IS NOT REBUILT FOR IT
        ConfigManager.CONFIG.resetAllOptionsFromBindings();
        SaltyOptions.undoAll();
        this.minecraft.setScreen(this.prev);
    }

    @Override
    public Dim2i getDimensions() {
        return this.dim;
    }

    /** Returns the accent color of the mod on show. */
    public int accent() {
        return this.mod.theme().theme;
    }

    /** Returns the style this screen draws. */
    public final SettingsScreens.Style style() {
        return this.style;
    }

    /** Returns the screen this one goes back to when it closes. */
    public final Screen previousScreen() {
        return this.prev;
    }

    /** Returns the floating choice list on show, or {@code null} when no dropdown is open. */
    @Nullable
    public final DropdownOverlay dropdown() {
        return this.dropdown;
    }

    /** Returns the option body when it is the Sodium-like list, or {@code null} for a style with another one. */
    @Nullable
    public final SettingsList settingsList() {
        return this.list instanceof final SettingsList value ? value : null;
    }

    /** True while the identifier list option {@code id} shows its entries. */
    public boolean expanded(final ResourceLocation id) {
        return this.expanded.contains(id);
    }

    /** Shows or folds the entries of the identifier list option {@code id}. */
    public void toggleExpanded(final ResourceLocation id) {
        if (!this.expanded.remove(id)) this.expanded.add(id);
        this.refresh();
    }

    /** True while the floating choice list of the option {@code id} is open. */
    public boolean dropdownOpen(final ResourceLocation id) {
        return this.dropdown != null && this.dropdown.id().equals(id);
    }

    /** Opens the floating choice list of {@code row}, or closes it when that row already owns it. */
    public void openDropdown(final OptionRows.Row row, final ResourceLocation id, final OptionRows.Choices choices) {
        this.dropdown = this.dropdownOpen(id) ? null : new DropdownOverlay(row, id, choices, this.dim, this.mod.theme());
    }

    /** Returns the mods that have pages, in Sodium's order. */
    public final List<ModOptions> mods() {
        return this.mods;
    }

    /** Returns the mod on show. */
    public final ModOptions mod() {
        return this.mod;
    }

    /** Returns the page on show. */
    public final Page page() {
        return this.page;
    }

    /** True while the search holds a query. */
    public final boolean searching() {
        return !this.query.isEmpty();
    }

    /** Returns the text being searched, empty when there is no search. */
    public final String query() {
        return this.query;
    }

    /** Returns the options matching the search, in the order of their mods and pages. */
    public final List<SearchHit> searchHits() {
        return this.hits;
    }

    /** True while some option of any mod holds a change that was not applied. */
    public final boolean hasPendingChanges() {
        return ConfigManager.CONFIG.anyOptionChanged() || SaltyOptions.anyChanged();
    }

    /** Rebuilds the option body around the current values, closing the dropdown. */
    public final void refresh() {
        if (this.list == null) return;
        this.dropdown = null;
        this.refreshContent();
    }

    /** Saves every pending change of every mod. */
    public final void apply() {
        // THE SESSION'S APPLY WRITES CHLORIDE'S OPTION TYPES TOO (Config#applyAllOptions)
        ConfigManager.CONFIG.applyAllOptions();
    }

    /** Drops every pending change and reads the options back from their bindings. */
    public final void undo() {
        ConfigManager.CONFIG.resetAllOptionsFromBindings();
        SaltyOptions.undoAll();
        this.refresh();
    }

    /** Stages the default of every unlocked option of every mod, which Apply then saves. */
    public final void resetAll() {
        this.defaults(true);
        this.refresh();
    }

    /** Places the style-specific content between the shared header and footer. */
    protected abstract void initContent(Dim2i area);

    /** Returns the box the screen lays out in. Sodium's centered frame, unless a style has its own. */
    protected Dim2i frame() {
        // THE WHOLE WINDOW WHILE IT IS NARROW, THEN A CENTERED BOX GROWING FROM THE MINIMUM TO THE MAXIMUM WIDTH
        final int start = CONTENT_MIN_WIDTH + Layout.CONTENT_BORDER_MIN_WIDTH;
        final int end = CONTENT_MAX_WIDTH + Layout.CONTENT_BORDER_MIN_WIDTH;
        final int width;
        if (this.width <= start) width = this.width - FRAME_MARGIN * 2;
        else if (this.width >= end) width = CONTENT_MAX_WIDTH;
        else width = CONTENT_MIN_WIDTH + (this.width - start) * (CONTENT_MAX_WIDTH - CONTENT_MIN_WIDTH) / (end - start);

        final boolean tall = this.height > Layout.CONTENT_MIN_HEIGHT + Layout.CONTENT_BORDER_HEIGHT;
        final int height = this.height - (tall ? Layout.CONTENT_BORDER_HEIGHT : FRAME_MARGIN * 2);
        return new Dim2i((this.width - width) / 2, (this.height - height) / 2, width, height);
    }

    // THE COMMON FRAME OWNS HEADER AND FOOTER PLACEMENT, STYLES ONLY RECEIVE THE SPACE BETWEEN THEM
    protected int addHeader() {
        final int x = this.getX();
        final int y = this.getY();
        this.addRenderableWidget(new StyleSwitchButton(new Dim2i(x, y, Layout.BUTTON_SHORT, Layout.BUTTON_SHORT), this.style, this.prev));
        final int barX = x + Layout.BUTTON_SHORT + Layout.INNER_MARGIN;
        this.bar = this.addRenderableWidget(new EnhancedSearchBar(new Dim2i(barX, y, this.getLimitX() - barX, Layout.BUTTON_SHORT), this.query, this::onQuery));
        return y + Layout.BUTTON_SHORT + Layout.INNER_MARGIN;
    }

    protected int addFooter() {
        final int y = this.getLimitY() - Layout.BUTTON_SHORT;
        final int step = Layout.BUTTON_LONG + Layout.INNER_MARGIN;
        final int doneX = this.getLimitX() - Layout.BUTTON_LONG;
        this.done = this.addRenderableWidget(new KeyBoundButtonWidget(new Dim2i(doneX, y, Layout.BUTTON_LONG, Layout.BUTTON_SHORT),
                CommonComponents.GUI_DONE, this::onClose, true, false, InputConstants.KEY_D));
        this.apply = this.addRenderableWidget(new KeyBoundButtonWidget(new Dim2i(doneX - step, y, Layout.BUTTON_LONG, Layout.BUTTON_SHORT),
                Component.translatable("sodium.options.buttons.apply"), this::apply, true, false, InputConstants.KEY_A));
        this.undo = this.addRenderableWidget(new KeyBoundButtonWidget(new Dim2i(doneX - step * 2, y, Layout.BUTTON_LONG, Layout.BUTTON_SHORT),
                Component.translatable("sodium.options.buttons.undo"), this::undo, true, false, InputConstants.KEY_U));
        this.shortcuts = List.of(this.done, this.apply, this.undo);

        // HOLD TO PEEK AT THE WORLD BEHIND. POINTLESS OUTSIDE A GAME, WHERE THERE IS NOTHING TO LOOK AT
        final boolean inGame = this.minecraft.level != null;
        if (inGame)
            this.addRenderableWidget(new FlatButtonWidget(new Dim2i(this.getX(), y, Layout.BUTTON_LONG, Layout.BUTTON_SHORT),
                    Component.translatable("chloride.settings.hide_ui"), this::startPeek, true, false));
        // A SQUARE ICON FITS BESIDE THE HIDE BUTTON EVEN ON THE NARROWEST WINDOW, A LABELED BUTTON DOES NOT
        this.reset = this.addRenderableWidget(new OptionActionButton(
                new Dim2i(this.getX() + (inGame ? step : 0), y, Layout.BUTTON_SHORT, Layout.BUTTON_SHORT),
                OptionActionButton.Type.RESET, () -> this.resettable, this::resetAll));
        return y;
    }

    protected void renderLayout(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {}

    @Nullable
    protected Tip layoutTooltipAt(final int mouseX, final int mouseY) {
        return null;
    }

    protected void refreshContent() {
        if (this.searching()) this.showSearchResults();
        else this.showPage(this.mod, this.page);
    }

    /** Updates the footer buttons. The Sodium-like ones here, a style with its own footer replaces this. */
    protected void updateActionState(final boolean pending) {
        if (this.apply != null) this.apply.setEnabled(pending);
        if (this.undo != null) this.undo.setVisible(pending);
        if (this.done != null) this.done.setEnabled(!pending);
    }

    /** True while the search control holds the focus, which a relayout then hands back to it. */
    protected boolean searchFocused() {
        return this.bar != null && this.bar.typing();
    }

    /** Gives the focus to the search control. */
    protected void focusSearch() {
        if (this.bar != null) this.setFocused(this.bar);
    }

    /** Gives the search control the first chance to consume a key. */
    protected boolean handleSearchKey(final int keyCode, final int scanCode, final int modifiers) {
        return this.bar != null && this.bar.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Empties the search control. */
    protected void clearSearch() {
        if (this.bar != null) this.bar.clear();
    }

    protected final void addSettingsList(final Dim2i dim) {
        this.list = this.addRenderableWidget(new SettingsList(this, dim));
    }

    /** Registers the option body of a style, after that body was added as a screen widget. */
    protected final void settingsView(final SettingsView view) {
        this.list = view;
    }

    protected final void showPage(final ModOptions mod, final Page page) {
        if (this.list != null) this.list.showPage(mod, page, null);
    }

    protected final void showSearchResults() {
        if (this.list == null) return;
        final List<Section> sections = new ArrayList<>();
        for (final ModOptions mod: this.mods) {
            final List<Option> options = this.hits.stream().filter(hit -> hit.mod() == mod)
                    .sorted(Comparator.comparing(SearchHit::name, String.CASE_INSENSITIVE_ORDER)).map(SearchHit::option).toList();
            if (!options.isEmpty()) sections.add(new Section(mod, options));
        }
        this.list.showResults(sections);
    }

    protected final void showPageSearchResults(final ModOptions mod, final Page page) {
        if (this.list == null) return;
        // BY IDENTITY: TWO OPTIONS OF DIFFERENT MODS MAY BE EQUAL AND ONLY ONE OF THEM IS A HIT
        final Set<Option> matches = Collections.newSetFromMap(new IdentityHashMap<>());
        for (final SearchHit hit: this.hits) {
            if (hit.page() == page) matches.add(hit.option());
        }
        this.list.showPage(mod, page, matches);
    }

    protected final boolean hasSearchResults(final Page page) {
        for (final SearchHit hit: this.hits) {
            if (hit.page() == page) return true;
        }
        return false;
    }

    /** Selects an internal page, or opens an external page without changing the current selection. */
    protected final boolean selectPage(final ModOptions mod, final Page page) {
        if (page instanceof final ExternalPage external) {
            external.currentScreenConsumer().accept(this);
            return false;
        }
        if (this.mod == mod && this.page == page) return false;
        this.mod = mod;
        this.page = page;
        return true;
    }

    protected final void requestRelayout() {
        this.relayout = true;
    }

    /** Hides the whole settings UI until the current mouse press is released. */
    protected final void startPeek() {
        this.peeking = true;
    }

    /** True while some unlocked option is saved with a value other than its default. */
    protected final boolean resettable() {
        return this.resettable;
    }

    /** Fits the mod tabs into at most {@code maxRows} rows of {@code width}, dropping detail before adding a row. */
    protected final ModRows fitMods(final int width, final int maxRows) {
        for (int rows = 1; rows <= maxRows; rows++) {
            details:
            for (final TabButton.Detail detail: TabButton.Detail.values()) {
                // MODS GO IN ENCOUNTER ORDER, A ROW CLOSES WHEN THE NEXT TAB WOULD OVERFLOW IT
                final List<List<ModOptions>> packed = new ArrayList<>();
                List<ModOptions> row = new ArrayList<>();
                int used = 0;
                for (final ModOptions mod: this.mods) {
                    final int tab = TabButton.modWidth(this.font, mod, detail);
                    if (tab > width) continue details;
                    if (!row.isEmpty() && used + tab > width) {
                        packed.add(row);
                        row = new ArrayList<>();
                        used = 0;
                    }
                    row.add(mod);
                    used += tab;
                }
                packed.add(row);
                if (packed.size() <= rows) return new ModRows(detail, packed);
            }
        }

        // NOT EVEN THE ICONS FIT: THEY ARE SPLIT EVENLY AND THE ROWS OVERFLOW
        final int count = Math.min(Math.max(1, maxRows), this.mods.size());
        final List<List<ModOptions>> split = new ArrayList<>(count);
        int start = 0;
        for (int row = 0; row < count; row++) {
            final int size = Mth.positiveCeilDiv(this.mods.size() - start, count - row);
            split.add(this.mods.subList(start, start + size));
            start += size;
        }
        return new ModRows(TabButton.Detail.ICON, split);
    }

    /** Returns the width of each tab of a mod row: what it needs at {@code detail} plus an even share of the room left. */
    protected final int[] modWidths(final List<ModOptions> row, final TabButton.Detail detail, final int width) {
        final int[] widths = new int[row.size()];
        int desired = 0;
        for (int i = 0; i < widths.length; i++) desired += widths[i] = TabButton.modWidth(this.font, row.get(i), detail);
        final int extra = Math.max(0, width - desired);
        for (int i = 0; i < widths.length; i++) widths[i] += extra / widths.length + (i < extra % widths.length ? 1 : 0);
        return widths;
    }

    @Nullable
    protected final Tip tabTooltipAt(final List<? extends TabButton> tabs, final int mouseX, final int mouseY) {
        for (final TabButton tab: tabs) {
            if (!tab.isMouseOver(mouseX, mouseY)) continue;
            final Component text = tab.tooltip();
            return text == null ? null : new Tip(text, tab.accent());
        }
        return null;
    }

    protected final void onQuery(final String query) {
        if (query.equals(this.query)) return;
        this.query = query;
        final List<SearchHit> hits = new ArrayList<>();
        if (!query.isBlank()) {
            if (this.index == null) {
                this.index = new ArrayList<>();
                for (final ModOptions mod: this.mods) {
                    for (final Page page: mod.pages()) {
                        for (final OptionGroup group: page.groups()) {
                            for (final Option option: group.options()) {
                                final String name = option.getName().getString();
                                this.index.add(new SearchHit(mod, page, option, name, (name + " " + option.getTooltip().getString()).toLowerCase(Locale.ROOT)));
                            }
                        }
                    }
                }
            }
            // EVERY WORD OF THE QUERY HAS TO SHOW UP IN THE NAME OR THE TOOLTIP OF THE OPTION
            final String[] words = query.trim().toLowerCase(Locale.ROOT).split(" +");
            options:
            for (final SearchHit option: this.index) {
                for (final String word: words) {
                    if (!option.text().contains(word)) continue options;
                }
                hits.add(option);
            }
        }
        this.hits = hits;
        // EVERY STYLE DECIDES HOW A SEARCH CHANGES ITS NAVIGATION, SO ITS CONTENT IS LAID OUT AGAIN
        this.relayout = true;
    }

    // FINDS THE UNLOCKED OPTIONS SAVED AWAY FROM THEIR DEFAULT: STOPS AT THE FIRST ONE, OR STAGES THE DEFAULT OF ALL WHEN reset IS SET
    private boolean defaults(final boolean reset) {
        boolean found = false;
        for (final ModOptions mod: this.mods) {
            for (final Page page: mod.pages()) {
                for (final OptionGroup group: page.groups()) {
                    for (final Option option: group.options()) {
                        final ResourceLocation id = SaltyOptions.id(option);
                        if (option instanceof final StatefulOption<?> stateful) {
                            if (Objects.equals(stateful.getAppliedValue(), stateful.getDefaultValue().get(ConfigManager.CONFIG)) || SaltyOptions.locked(id)) continue;
                            if (!reset) return true;
                            stateful.resetToDefault();
                        } else if (SaltyOptions.get(id) instanceof final SaltyOption<?> salty) {
                            if (salty.appliedDefault() || SaltyOptions.locked(id)) continue;
                            if (!reset) return true;
                            salty.reset();
                        } else continue;
                        found = true;
                    }
                }
            }
        }
        return found;
    }

    private void drawTooltip(final GuiGraphics graphics, final Tip tip, final int mouseX, final int mouseY) {
        if (tip.text() != this.tipText) {
            this.tipText = tip.text();
            this.tipLines = this.font.split(tip.text(), Math.min(Layout.MAX_TOOLTIP_WIDTH, this.getWidth() - Layout.TOOLTIP_OUTER_MARGIN * 2));
            this.tipWidth = 0;
            for (final FormattedCharSequence line: this.tipLines) this.tipWidth = Math.max(this.tipWidth, this.font.width(line));
        }
        final List<FormattedCharSequence> lines = this.tipLines;
        final int lineHeight = this.font.lineHeight + Layout.TEXT_LINE_SPACING;

        final int boxWidth = this.tipWidth + TOOLTIP_PADDING * 2;
        final int boxHeight = lines.size() * lineHeight - Layout.TEXT_LINE_SPACING + TOOLTIP_PADDING * 2;
        // THE BOX FOLLOWS THE CURSOR AND FLIPS TO ITS OTHER SIDE WHENEVER IT WOULD LEAVE THE FRAME
        int boxX = mouseX + TOOLTIP_CURSOR_GAP;
        if (boxX + boxWidth > this.getLimitX() - Layout.TOOLTIP_OUTER_MARGIN) boxX = mouseX - TOOLTIP_CURSOR_GAP - boxWidth;
        boxX = Math.max(this.getX() + Layout.TOOLTIP_OUTER_MARGIN, boxX);
        int boxY = mouseY + TOOLTIP_CURSOR_GAP;
        if (boxY + boxHeight > this.getLimitY() - Layout.TOOLTIP_OUTER_MARGIN) boxY = mouseY - TOOLTIP_PADDING - boxHeight;
        boxY = Math.max(this.getY() + Layout.TOOLTIP_OUTER_MARGIN, boxY);

        graphics.pose().pushPose();
        // SAME LIFT SODIUM'S TOOLTIPS USE SO THE BOX DRAWS OVER EVERY WIDGET
        graphics.pose().translate(0.0f, 0.0f, 400.0f);
        graphics.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, Colors.BACKGROUND_OVERLAY);
        // ACCENT BAR ALONG THE BOTTOM CONNECTS THE TOOLTIP TO ITS SOURCE THEME
        graphics.fill(boxX, boxY + boxHeight - 1, boxX + boxWidth, boxY + boxHeight, tip.accent());
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(this.font, lines.get(i), boxX + TOOLTIP_PADDING, boxY + TOOLTIP_PADDING + i * lineHeight, Colors.FOREGROUND);
        }
        graphics.pose().popPose();
    }

    /** Tooltip text plus the accent of whatever it belongs to. */
    public record Tip(Component text, int accent) {}

    /** Search hits of a single mod, already sorted. */
    public record Section(ModOptions mod, List<Option> options) {}

    /** An option with the mod and page it belongs to, its name and the lower case text a search looks into. */
    public record SearchHit(ModOptions mod, Page page, Option option, String name, String text) {}

    /** Mod tabs split into rows, with the detail every tab of them is drawn at. */
    public record ModRows(TabButton.Detail detail, List<List<ModOptions>> rows) {}
}
