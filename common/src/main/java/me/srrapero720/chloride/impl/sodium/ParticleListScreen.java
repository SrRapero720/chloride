package me.srrapero720.chloride.impl.sodium;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Particles;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Searchable list with one toggle per registered particle, opened from Sodium's own screen. That screen draws
 * every row of a page, so it cannot hold hundreds of toggles inline the way Chloride's screens do (issue #174).
 */
public final class ParticleListScreen extends Screen {
    private static final int TITLE_Y = 9;
    private static final int SEARCH_Y = 24;
    private static final int LIST_Y = 52;
    private static final int FOOTER_HEIGHT = 36;
    private static final int ROW_HEIGHT = 32;
    private static final int ROW_WIDTH = 320;
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int TOGGLE_WIDTH = 44;

    private final Screen parent;
    // THE REGISTRY IS FROZEN BY THE TIME A SCREEN OPENS, SO IT IS SORTED ONCE AND NOT ON EVERY KEYSTROKE
    private final List<ResourceLocation> keys = BuiltInRegistries.PARTICLE_TYPE.keySet().stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
    private ParticleList list;
    private EditBox search;
    private boolean dirty;

    public ParticleListScreen(final Screen parent) {
        super(Component.translatable("chloride.particles.list"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        final EditBox previous = this.search;
        this.search = new EditBox(this.font, (this.width - BUTTON_WIDTH) / 2, SEARCH_Y, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("chloride.particles.list.search"));
        if (previous != null) this.search.setValue(previous.getValue());
        this.search.setResponder(text -> this.list.refresh(text));
        // THE LIST OF THIS VERSION PAINTS ITS HEADER BAR OVER WHAT WAS DRAWN BEFORE IT: THE BOX KEEPS THE FIRST FOCUS AND IS DRAWN AFTER
        this.addWidget(this.search);

        // THIS VERSION'S SELECTION LIST TAKES (mc, width, height, top, bottom, itemHeight), THE HEIGHT BEING THE SCREEN'S
        this.list = new ParticleList(this.minecraft, this.width, this.height, LIST_Y, this.height - FOOTER_HEIGHT);
        this.addRenderableWidget(this.list);
        this.addRenderableOnly(this.search);
        this.list.refresh(this.search.getValue());

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds((this.width - BUTTON_WIDTH) / 2, this.height - FOOTER_HEIGHT + 8, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, TITLE_Y, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.dirty) ChlorideConfig.write();
        this.minecraft.setScreen(this.parent);
    }

    private final class ParticleList extends ContainerObjectSelectionList<ParticleList.Entry> {
        private final Map<String, String> providerNames = new HashMap<>();

        private ParticleList(final Minecraft minecraft, final int width, final int height, final int top, final int bottom) {
            super(minecraft, width, height, top, bottom, ROW_HEIGHT);
        }

        // SHOWS THE PARTICLES WHOSE ID OR MOD NAME HOLDS THE FILTER, SORTED BY ID
        private void refresh(final String filter) {
            final String query = filter.trim().toLowerCase(Locale.ROOT);
            this.clearEntries();
            for (final ResourceLocation key: ParticleListScreen.this.keys) {
                if (!query.isEmpty() && !key.toString().contains(query) && !this.providerName(key).toLowerCase(Locale.ROOT).contains(query))
                    continue;
                this.addEntry(new Entry(key));
            }
            this.setScrollAmount(0);
        }

        private String providerName(final ResourceLocation key) {
            return this.providerNames.computeIfAbsent(key.getNamespace(), namespace -> {
                final String mod = Chloride.PLATFORM.modName(namespace);
                return mod != null ? mod : I18n.get("chloride.particles.provider.unknown");
            });
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width / 2 + (this.getRowWidth() / 2) + 8;
        }

        private final class Entry extends ContainerObjectSelectionList.Entry<Entry> {
            private final ResourceLocation key;
            private final String id;
            private final CycleButton<Boolean> toggle;

            private Entry(final ResourceLocation key) {
                this.key = key;
                this.id = key.toString();
                this.toggle = CycleButton.onOffBuilder(!Particles.disabled(key))
                        .displayOnlyValue()
                        .create(0, 0, TOGGLE_WIDTH, BUTTON_HEIGHT, Component.empty(), (button, enabled) -> {
                            Particles.toggle(key, enabled);
                            ParticleListScreen.this.dirty = true;
                        });
                // THE SAME LOCK THE INLINE TOGGLE OF CHLORIDE'S SCREENS OBEYS
                this.toggle.active = !SaltyOptions.locked(Chloride.id(Particles.OPTION, key));
            }

            @Override
            public void render(final GuiGraphics graphics, final int index, final int top, final int left, final int width, final int height,
                               final int mouseX, final int mouseY, final boolean hovering, final float partialTick) {
                graphics.drawString(ParticleListScreen.this.font, this.id, left + 2, top + 4, 0xFFFFFF);
                graphics.drawString(ParticleListScreen.this.font, ParticleList.this.providerName(this.key), left + 2, top + 16, 0xFFAAAAAA);

                this.toggle.setX(left + width - TOGGLE_WIDTH - 4);
                this.toggle.setY(top + 4);
                this.toggle.render(graphics, mouseX, mouseY, partialTick);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of(this.toggle);
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of(this.toggle);
            }
        }
    }
}
