package me.srrapero720.chloride.neoforge;

import com.mojang.blaze3d.systems.GpuBackend;
import com.mojang.blaze3d.vulkan.VulkanBackend;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.impl.GraphicsEngine;
import net.neoforged.fml.loading.EarlyLoadingScreenController;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;

import java.util.function.Supplier;

// ONLY AN OPENGL WINDOW OF THE BOOT MAY ADOPT THE OPENGL WINDOW OF THE FML EARLY LOADING SCREEN
public final class EarlyWindow {
    private static final Marker IT = MarkerManager.getMarker(EarlyWindow.class.getSimpleName());

    private static long adopted;
    private static boolean orphan;
    private static long orphanHandle;

    private EarlyWindow() {}

    /** Returns the early window the game may take over, null while swapping backends or when the backend is Vulkan. */
    public static EarlyLoadingScreenController current(final GpuBackend backend, final Supplier<EarlyLoadingScreenController> original) {
        if (GraphicsEngine.swapping()) return null;
        final EarlyLoadingScreenController early = original.get();
        // THE LAST BACKEND THE BOOT TRIES DECIDES WHETHER THE WINDOW IS LEFT ORPHANED
        EarlyWindow.orphan = early != null && backend instanceof VulkanBackend;
        return EarlyWindow.orphan ? null : early;
    }

    /** Remembers the early window an OpenGL window of the boot took over. */
    public static long adopt(final long handle) {
        EarlyWindow.adopted = handle;
        return handle;
    }

    /** Returns true when the boot closes the early window its OpenGL device failed in, FML draws into it until the mod loading ends. */
    public static boolean keep(final long handle) {
        if (handle == 0L || handle != EarlyWindow.adopted) return false;
        EarlyWindow.adopted = 0L;
        EarlyWindow.orphanHandle = handle;
        return true;
    }

    /** Takes over the early window nobody adopted, so FML can release its OpenGL resources when the mod loading ends. */
    public static void prepareClose() {
        // THE BOOT WINDOW IS SETTLED, A LATER CLOSE OF IT IS A REAL ONE
        EarlyWindow.adopted = 0L;
        if (!EarlyWindow.orphan) return;
        EarlyWindow.orphan = false;
        final EarlyLoadingScreenController early = EarlyLoadingScreenController.current();
        if (early == null) return;
        try {
            // A WINDOW KEPT FROM A FAILED OPENGL DEVICE WAS TAKEN OVER ALREADY
            if (EarlyWindow.orphanHandle == 0L) EarlyWindow.orphanHandle = early.takeOverGlfwWindow();
            else GLFW.glfwMakeContextCurrent(EarlyWindow.orphanHandle);
            GL.createCapabilities();
        } catch (final Throwable t) {
            Chloride.LOGGER.warn(IT, "Could not prepare the FML early loading window for its close", t);
        }
    }

    /** Destroys the early window taken over by {@link #prepareClose()}. */
    public static void release() {
        if (EarlyWindow.orphanHandle == 0L) return;
        try {
            GLFW.glfwMakeContextCurrent(0L);
            GL.setCapabilities(null);
            GLFW.glfwDestroyWindow(EarlyWindow.orphanHandle);
            Chloride.LOGGER.info(IT, "Released the leftover FML early loading window");
        } catch (final Throwable t) {
            Chloride.LOGGER.warn(IT, "Could not release the FML early loading window", t);
        } finally {
            EarlyWindow.orphanHandle = 0L;
        }
    }
}
