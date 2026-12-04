package me.srrapero720.chloride.impl;

import com.mojang.blaze3d.systems.RenderSystem;

public enum GraphicsEngine {
    OPENGL("OpenGL"),
    VULKAN("Vulkan");

    private final String title;

    GraphicsEngine(final String title) {
        this.title = title;
    }

    /** Returns the name the overlay shows for this engine. */
    public String title() {
        return this.title;
    }

    /** Returns the backend the game renders with. */
    public static GraphicsEngine active() {
        // EACH BACKEND NAMES ITSELF IN THE DEVICE INFO WITH THE SAME WORD AS ITS TITLE
        return VULKAN.title.equals(RenderSystem.getDevice().getDeviceInfo().backendName()) ? VULKAN : OPENGL;
    }
}
