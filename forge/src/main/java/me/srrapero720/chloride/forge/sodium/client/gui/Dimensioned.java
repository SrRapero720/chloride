package me.srrapero720.chloride.forge.sodium.client.gui;

import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;

/** Anything laid out over a {@link Dim2i}, with its edges derived from the overridable position. */
public interface Dimensioned {
    Dim2i getDimensions();

    default int getX() {
        return this.getDimensions().x();
    }

    default int getY() {
        return this.getDimensions().y();
    }

    default int getWidth() {
        return this.getDimensions().width();
    }

    default int getHeight() {
        return this.getDimensions().height();
    }

    default int getLimitX() {
        return this.getX() + this.getWidth();
    }

    default int getLimitY() {
        return this.getY() + this.getHeight();
    }

    default int getCenterX() {
        return this.getX() + this.getWidth() / 2;
    }

    default int getCenterY() {
        return this.getY() + this.getHeight() / 2;
    }
}
