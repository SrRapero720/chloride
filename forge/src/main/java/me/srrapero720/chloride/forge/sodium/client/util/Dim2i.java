package me.srrapero720.chloride.forge.sodium.client.util;

/** Screen rectangle in GUI pixels, anchored at its top left corner. */
public record Dim2i(int x, int y, int width, int height) {
    public int getLimitX() {
        return this.x + this.width;
    }

    public int getLimitY() {
        return this.y + this.height;
    }

    public int getCenterX() {
        return this.x + this.width / 2;
    }

    public int getCenterY() {
        return this.y + this.height / 2;
    }

    /** Returns this rectangle with its left edge moved {@code amount} pixels to the right. */
    public Dim2i insetLeft(final int amount) {
        return new Dim2i(this.x + amount, this.y, this.width - amount, this.height);
    }
}
