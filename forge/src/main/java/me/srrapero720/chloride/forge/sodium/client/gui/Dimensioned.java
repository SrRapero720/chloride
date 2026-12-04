package me.srrapero720.chloride.forge.sodium.client.gui;

import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;

/** Anything laid out over a {@link Dim2i}, with its edges derived from the overridable position. */
public interface Dimensioned {
    /** Returns the rectangle the element is laid out over. */
    Dim2i getDimensions();

    /** Returns the left edge in GUI pixels. */
    default int getX() {
        return this.getDimensions().x();
    }

    /** Returns the top edge in GUI pixels. */
    default int getY() {
        return this.getDimensions().y();
    }

    /** Returns the width in GUI pixels. */
    default int getWidth() {
        return this.getDimensions().width();
    }

    /** Returns the height in GUI pixels. */
    default int getHeight() {
        return this.getDimensions().height();
    }

    /** Returns the right edge, the first column outside the element. */
    default int getLimitX() {
        return this.getX() + this.getWidth();
    }

    /** Returns the bottom edge, the first row outside the element. */
    default int getLimitY() {
        return this.getY() + this.getHeight();
    }

    /** Returns the column at the horizontal middle. */
    default int getCenterX() {
        return this.getX() + this.getWidth() / 2;
    }

    /** Returns the row at the vertical middle. */
    default int getCenterY() {
        return this.getY() + this.getHeight() / 2;
    }
}
