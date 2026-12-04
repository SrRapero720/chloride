package me.srrapero720.chloride.forge.sodium.client.util;

/** Screen rectangle in GUI pixels, anchored at its top left corner. */
public record Dim2i(int x, int y, int width, int height) {
    /** Returns the right edge, the first column outside the rectangle. */
    public int getLimitX() {
        return this.x + this.width;
    }

    /** Returns the bottom edge, the first row outside the rectangle. */
    public int getLimitY() {
        return this.y + this.height;
    }

    /** Returns the column at the horizontal middle. */
    public int getCenterX() {
        return this.x + this.width / 2;
    }

    /** Returns the row at the vertical middle. */
    public int getCenterY() {
        return this.y + this.height / 2;
    }

    /** Returns this rectangle with its left edge moved {@code amount} pixels to the right. */
    public Dim2i insetLeft(final int amount) {
        return new Dim2i(this.x + amount, this.y, this.width - amount, this.height);
    }
}
