package me.srrapero720.chloride.forge.sodium.client.gui.widgets;

import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Widget holding child widgets, which get its input through the vanilla container defaults. */
public abstract class AbstractParentWidget extends AbstractWidget implements ContainerEventHandler {
    private final List<GuiEventListener> children = new ArrayList<>();
    private final List<Renderable> renderables = new ArrayList<>();
    @Nullable
    private GuiEventListener focusedChild;
    private boolean dragging;

    protected AbstractParentWidget(final Dim2i dim) {
        super(dim);
    }

    protected <T extends GuiEventListener> T addChild(final T child) {
        this.children.add(child);
        return child;
    }

    protected <T extends GuiEventListener & Renderable> T addRenderableChild(final T child) {
        this.children.add(child);
        this.renderables.add(child);
        return child;
    }

    protected void clearChildren() {
        this.children.clear();
        this.renderables.clear();
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta) {
        for (final Renderable child: this.renderables) child.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.children;
    }

    // THE CHILD UNDER THE CURSOR TAKES THE SCROLL, THE WAY THE VANILLA CONTAINERS HAND IT DOWN
    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontal, final double vertical) {
        return this.getChildAt(mouseX, mouseY).filter(child -> child.mouseScrolled(mouseX, mouseY, vertical)).isPresent();
    }

    @Override
    public boolean isDragging() {
        return this.dragging;
    }

    @Override
    public void setDragging(final boolean dragging) {
        this.dragging = dragging;
    }

    @Nullable
    @Override
    public GuiEventListener getFocused() {
        return this.focusedChild;
    }

    @Override
    public void setFocused(@Nullable final GuiEventListener child) {
        if (this.focusedChild != null) this.focusedChild.setFocused(false);
        if (child != null) child.setFocused(true);
        this.focusedChild = child;
    }
}
