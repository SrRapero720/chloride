package me.srrapero720.chloride.impl;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.platform.DisplayData;
import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextInputManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import com.mojang.blaze3d.systems.BackendCreationException;
import com.mojang.blaze3d.systems.DeviceInfo;
import com.mojang.blaze3d.systems.GpuBackend;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.TimerQuery;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vulkan.VulkanBackend;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.mixins.impl.HotswapMixins;
import me.srrapero720.chloride.mixins.impl.sodium.DrawBackendAccessor;
import me.srrapero720.chloride.mixins.impl.sodium.SodiumWorldRendererInvoker;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.BooleanOption;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.ResourceLoadStateTracker;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.WorldBorderRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWWindowCloseCallback;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static me.srrapero720.chloride.Chloride.LOGGER;

public enum GraphicsEngine {
    OPENGL("OpenGL"),
    VULKAN("Vulkan");

    private static final Marker IT = MarkerManager.getMarker(GraphicsEngine.class.getSimpleName());

    // CONSTANTS
    private static final Identifier HOTSWAP = Chloride.id("hotswap");

    // STATE
    private static GpuDebugOptions debugOptions;
    private static Boolean iris;
    private static boolean swapping;
    private static boolean irisWarned;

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
        return Minecraft.getInstance().getWindow().backend() instanceof VulkanBackend ? VULKAN : OPENGL;
    }

    /** Returns true while the window and the device are being rebuilt. */
    public static boolean swapping() {
        return GraphicsEngine.swapping;
    }

    /** Returns true when a change of the graphics backend or of exclusive fullscreen applies without a restart. */
    public static boolean live() {
        return ChlorideConfig.fullscreen.hotswap && !iris();
    }

    /** Returns {@link #live()} for an option the settings Apply stores, where a pending toggle counts with the value it is about to get. */
    public static boolean liveAfterApply() {
        final boolean hotswap = ConfigManager.CONFIG != null && ConfigManager.CONFIG.getOption(HOTSWAP) instanceof final BooleanOption toggle && toggle.hasChanged()
                ? toggle.getValidatedValue() : ChlorideConfig.fullscreen.hotswap;
        return hotswap && !iris();
    }

    /** Keeps the debug options the game created its device with, every rebuilt device takes them too. */
    public static void debugOptions(final GpuDebugOptions options) {
        GraphicsEngine.debugOptions = options;
    }

    /** Rebuilds the window and the device when the options ask for another backend or kind of fullscreen, called after every frame. */
    public static void onFrame() {
        if (!ChlorideConfig.fullscreen.hotswap) return;
        final Minecraft mc = Minecraft.getInstance();
        // A RELOAD IN PROGRESS OWNS THE TEXTURES THE SWAP REBUILDS
        if (mc.gui.overlay() != null) return;

        // THE RUNNING BACKEND WAS DECIDED FOR THE PREFERENCE OF THE BOOT OR OF THE LAST SWAP
        final PreferredGraphicsApi api = mc.options.preferredGraphicsBackend().get();
        final boolean exclusive = mc.options.exclusiveFullscreen().get();
        final boolean decided = api == mc.options.preferredGraphicsBackendFromStartup;
        if (decided && exclusive == mc.window.exclusiveFullscreen) {
            GraphicsEngine.irisWarned = false;
            return;
        }

        final boolean vulkan = mc.window.backend() instanceof VulkanBackend;
        // DEFAULT AND A DECIDED PREFERENCE KEEP THE BACKEND THE GAME RUNS ON
        final boolean toVulkan = decided || api == PreferredGraphicsApi.DEFAULT ? vulkan : api == PreferredGraphicsApi.VULKAN;
        if (toVulkan == vulkan && exclusive == mc.window.exclusiveFullscreen) {
            mc.options.preferredGraphicsBackendFromStartup = api;
            return;
        }

        // A MACHINE WITHOUT VULKAN KEEPS ITS BACKEND AND THE PREFERENCE COUNTS AS DECIDED
        if (toVulkan && !vulkan) {
            final BackendCreationException unavailable = VulkanBackend.checkBackendAvailable();
            if (unavailable != null) {
                LOGGER.warn(IT, "Vulkan is not available, the game keeps rendering with OpenGL", unavailable);
                mc.options.preferredGraphicsBackendFromStartup = api;
                return;
            }
        }

        if (iris()) {
            if (!GraphicsEngine.irisWarned) LOGGER.warn(IT, "Iris renders through OpenGL internals that cannot follow a rebuilt context, the graphics settings apply on the next launch");
            GraphicsEngine.irisWarned = true;
            return;
        }

        try {
            swap(mc, toVulkan);
        } catch (final Throwable t) {
            LOGGER.error(IT, "The graphics backend hotswap failed", t);
            throw t;
        }
    }

    // AN IRIS THAT BOOTED ON OPENGL CANNOT FOLLOW A REBUILT CONTEXT
    private static boolean iris() {
        if (GraphicsEngine.iris != null) return GraphicsEngine.iris;
        try {
            GraphicsEngine.iris = Chloride.installed("iris") && !IrisMixinPlugin.usingVulkan;
        } catch (final LinkageError e) {
            LOGGER.warn(IT, "Could not read the graphics backend of Iris, the graphics settings apply on the next launch", e);
            GraphicsEngine.iris = true;
        }
        return GraphicsEngine.iris;
    }

    // REPLAYS THE BOOT FOR A NEW WINDOW AND DEVICE WHILE THE LEVEL STAYS LOADED
    private static void swap(final Minecraft mc, final boolean toVulkan) {
        final long start = Util.getMillis();
        final Window oldWindow = mc.window;
        final LevelRenderer levelRenderer = mc.levelRenderer;
        final CloudRenderer clouds = levelRenderer.cloudRenderer();
        final boolean exclusive = mc.options.exclusiveFullscreen().get();
        final boolean grabbed = mc.mouseHandler.isMouseGrabbed();
        final int cloudUboSize = (int) clouds.ubo.currentBuffer().size();
        // THE NEW WINDOW STARTS WINDOWED WITH THE SIZE AND THE PLACE THE GAME HAS OR GOES BACK TO IN WINDOWED MODE
        final boolean fullscreen = oldWindow.isFullscreen();
        final DisplayData display = new DisplayData(fullscreen ? oldWindow.windowedWidth : oldWindow.getScreenWidth(), fullscreen ? oldWindow.windowedHeight : oldWindow.getScreenHeight(),
                OptionalInt.empty(), OptionalInt.empty(), false);
        final int[] windowedX = {oldWindow.windowedX};
        final int[] windowedY = {oldWindow.windowedY};
        if (!fullscreen) GLFW.glfwGetWindowPos(oldWindow.handle(), windowedX, windowedY);

        // SODIUM 0.9.2 HOLDS ITS BUFFERS IN THE RENDERER STATE ONLY
        final SodiumWorldRenderer sodium = SodiumWorldRenderer.instanceNullable();
        if (sodium != null) ((SodiumWorldRendererInvoker) sodium).chloride$deleteRendererState();

        levelRenderer.resetLevelRenderData();
        if (levelRenderer.skyRenderer != null) {
            levelRenderer.skyRenderer.close();
            levelRenderer.skyRenderer = null;
        }
        if (levelRenderer.chunkLayerSampler != null) {
            levelRenderer.chunkLayerSampler.close();
            levelRenderer.chunkLayerSampler = null;
        }
        levelRenderer.entityOutlineTarget.destroyBuffers();
        levelRenderer.worldBorderRenderer.close();
        levelRenderer.weatherEffectRenderer().close();
        clouds.ubo.close();
        if (clouds.utb != null) {
            clouds.utb.close();
            clouds.utb = null;
        }
        mc.gameRenderer.close();
        // POST CHAINS AND GLYPH PROVIDERS CLOSED BY THE RELOAD WOULD DELETE NEW OPENGL OBJECTS THAT REUSE THEIR IDS
        mc.getShaderManager().close();
        mc.fontManager.providersToClose.forEach(GlyphProvider::close);
        mc.fontManager.providersToClose.clear();
        mc.timerQuery.close();
        for (final AbstractTexture texture: mc.getTextureManager().byPath.values()) {
            texture.releaseTextures();
            // THE ANIMATED SPRITES AND THE SPRITE BUFFERS OF AN ATLAS GO WITH THE OLD DEVICE TOO
            if (texture instanceof final TextureAtlas atlas) atlas.clearTextureData();
        }
        mc.windowSurface.close();

        // THE DEVICE ONLY CLOSES ONCE THE CALLBACKS OF ITS FENCES RAN
        while (!HotswapMixins.RenderSystemAccessor.chloride$pendingFences().isEmpty()) RenderSystem.executePendingTasks();
        RenderSystem.shutdownRenderer();
        // THE BOOT EXPECTS A RENDER SYSTEM WITHOUT A DEVICE OR SLICES OF ITS BUFFERS
        HotswapMixins.RenderSystemAccessor.chloride$device(null);
        HotswapMixins.RenderSystemAccessor.chloride$projectionMatrixBuffer(null);
        HotswapMixins.RenderSystemAccessor.chloride$savedProjectionMatrixBuffer(null);
        HotswapMixins.RenderSystemAccessor.chloride$shaderFog(null);
        HotswapMixins.RenderSystemAccessor.chloride$shaderLightDirections(null);
        HotswapMixins.RenderSystemAccessor.chloride$globalSettingsUniform(null);
        // THE SHARED INDEX BUFFERS FORGET THEIR CLOSED STORAGE
        for (final RenderSystem.AutoStorageIndexBuffer shared: new RenderSystem.AutoStorageIndexBuffer[] {
                HotswapMixins.RenderSystemAccessor.chloride$sharedSequential(),
                HotswapMixins.RenderSystemAccessor.chloride$sharedSequentialQuad(),
                HotswapMixins.RenderSystemAccessor.chloride$sharedSequentialLines()}) {
            final HotswapMixins.AutoIndexBufferAccessor accessor = (HotswapMixins.AutoIndexBufferAccessor) (Object) shared;
            accessor.chloride$buffer(null);
            accessor.chloride$indexCount(0);
        }

        // THE STATE CACHES STILL HOLD WHAT THE OLD CONTEXT HAD BOUND
        resetGlStateCaches();
        // THE BOOT CLOSE CALLBACK STARTS THE SHUTDOWN WATCHDOG AND MUST SURVIVE THE OLD WINDOW
        final GLFWWindowCloseCallback closeCallback = GLFW.glfwSetWindowCloseCallback(oldWindow.handle(), null);
        GraphicsEngine.swapping = true;
        oldWindow.close();

        Window window = null;
        GpuDevice device = null;
        for (final GpuBackend backend: (toVulkan ? PreferredGraphicsApi.VULKAN : PreferredGraphicsApi.OPENGL).getBackendsToTry()) {
            try {
                GLFW.glfwDefaultWindowHints();
                GLFW.glfwWindowHint(GLFW.GLFW_SOFT_FULLSCREEN, GLX.glfwBool(!exclusive));
                window = new Window(mc, display, mc.options.fullscreenVideoModeString, exclusive, mc.createTitle(), mc.monitorManager, backend);
                device = backend.createDevice(window.handle(), (id, type) -> mc.getShaderManager().getShader(id, type), GraphicsEngine.debugOptions, mc::loadCriticalShaders);
                break;
            } catch (final BackendCreationException e) {
                LOGGER.error(IT, "Could not create the {} backend during the hotswap", backend.getName(), e);
                if (window != null) {
                    window.close();
                    window = null;
                }
            }
        }
        GraphicsEngine.swapping = false;
        if (window == null || device == null) throw new IllegalStateException("The hotswap could not create any graphics backend");

        final DeviceInfo info = device.getDeviceInfo();
        final int maxTexture = info.limits().maxTextureSizeForFormat(GpuFormat.RGBA8_UNORM);
        GLFW.glfwSetWindowSizeLimits(window.handle(), -1, -1, maxTexture, maxTexture);
        // A HOOK OF ANOTHER MOD MAY THROW AFTER THE RENDERER IS UP
        try {
            RenderSystem.initRenderer(device);
        } catch (final Throwable t) {
            if (RenderSystem.tryGetDevice() != device) throw t;
            LOGGER.warn(IT, "An initRenderer hook of another mod failed during the hotswap, the renderer is up anyway", t);
        }
        RenderSystem.setupDefaultState();

        mc.window = window;
        mc.windowSurface = device.createSurface(window.handle());
        mc.textInputManager = new TextInputManager(window);
        GLFW.glfwSetWindowCloseCallback(window.handle(), closeCallback);
        mc.mouseHandler.setup(window);
        mc.keyboardHandler.setup(window);
        try {
            window.setIcon(mc.vanillaPackResources, SharedConstants.getCurrentVersion().stable() ? IconSet.RELEASE : IconSet.SNAPSHOT);
        } catch (final IOException e) {
            LOGGER.warn(IT, "Could not restore the window icon", e);
        }
        // THE NEW WINDOW OPENS CENTRED ON THE PRIMARY MONITOR
        window.windowedX = windowedX[0];
        window.windowedY = windowedY[0];
        window.setWindowed(display.width(), display.height());
        // THE REST OF THE BOOT WINDOW SETUP REPLACES THE ERROR CALLBACK THAT CRASHES THE BOOT
        window.updateRawMouseInput(mc.options.rawMouseInput().get());
        window.setAllowCursorChanges(mc.options.allowCursorChanges().get());
        window.setDefaultErrorCallback();

        // THE GAME RENDERER HOLDS BUFFERS OF THE OLD DEVICE
        mc.timerQuery = new TimerQuery();
        mc.getShaderManager().postChainProjectionMatrixBuffer = new ProjectionMatrixBuffer("post");
        final GameRenderer oldRenderer = mc.gameRenderer;
        mc.gameRenderer = new GameRenderer(mc, mc.getEntityRenderDispatcher().getItemInHandRenderer(), mc.getModelManager());
        // THE OLD CAMERA KEEPS FOLLOWING THE PLAYER WHILE THE NEW ONE HAS NO LEVEL
        mc.gameRenderer.mainCamera = oldRenderer.mainCamera;
        if (oldRenderer.currentPostEffect() != null) mc.gameRenderer.checkEntityPostEffect(mc.getCameraEntity());
        mc.gameRenderer.registerPanoramaTextures(mc.getTextureManager());
        final GameRenderState state = mc.gameRenderer.gameRenderState();
        state.windowRenderState.width = window.getWidth();
        state.windowRenderState.height = window.getHeight();
        // THE FRAME LIMITER DIVIDES BY IT BEFORE THE FIRST FRAME FILLS IT
        state.framerateLimit = mc.getFramerateLimitTracker().getFramerateLimit();
        mc.gameRenderer.globalSettingsUniform.update(window.getWidth(), window.getHeight(), 1.0, 0L, mc.getDeltaTracker(), 0, Vec3.ZERO, false);

        // EVERY HOLDER OF THE RENDER STATES FOLLOWS THE NEW GAME RENDERER
        levelRenderer.gameRenderer = mc.gameRenderer;
        levelRenderer.renderBuffers = mc.gameRenderer.renderBuffers();
        levelRenderer.featureRenderDispatcher = mc.gameRenderer.featureRenderDispatcher();
        levelRenderer.levelRenderState = state.levelRenderState;
        levelRenderer.optionsRenderState = state.optionsRenderState;
        levelRenderer.worldBorderRenderer = new WorldBorderRenderer();
        clouds.ubo = new MappableRingBuffer(() -> "Cloud UBO", 130, cloudUboSize);
        mc.levelExtractor.levelRenderState = state.levelRenderState;
        mc.gui.guiRenderState = state.guiRenderState;

        // SODIUM PICKED ITS DRAW BACKEND FOR THE OLD DEVICE
        DrawBackendAccessor.chloride$backend(DrawBackendAccessor.chloride$chooseBackend());

        // TEXTURES BUILT FROM PIXELS IN MEMORY ARE NOT PART OF THE RESOURCES
        for (final Map.Entry<Identifier, AbstractTexture> entry: mc.getTextureManager().byPath.entrySet()) {
            if (!(entry.getValue() instanceof final DynamicTexture dynamic) || dynamic.getPixels() == null) continue;
            final NativeImage pixels = dynamic.getPixels();
            dynamic.texture = device.createTexture(entry.getKey().toString(), 5, GpuFormat.RGBA8_UNORM, pixels.getWidth(), pixels.getHeight(), 1, 1);
            dynamic.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
            dynamic.textureView = device.createTextureView(dynamic.texture);
            dynamic.upload();
        }

        mc.gameRenderer.resize(window.getWidth(), window.getHeight());

        // THE RESOURCES RELOAD IN PLACE BECAUSE THE LOADING OVERLAY WOULD DRAW WITH MISSING TEXTURES
        final List<PackResources> packs = mc.getResourcePackRepository().openAllSelected();
        mc.reloadStateTracker.startReload(ResourceLoadStateTracker.ReloadReason.MANUAL, packs);
        final ReloadInstance reload = ((ReloadableResourceManager) mc.getResourceManager())
                .createReload(Util.backgroundExecutor().forName("resourceLoad"), mc, CompletableFuture.completedFuture(Unit.INSTANCE), packs);
        mc.managedBlock(reload::isDone);
        try {
            reload.checkExceptions();
        } catch (final RuntimeException e) {
            LOGGER.error(IT, "The resource reload after the hotswap reported errors", e);
        }
        mc.reloadStateTracker.finishReload();
        // THE RELOAD SKIPS THE MISSING FONT, WHOSE GLYPH PAGES LEFT WITH THE OTHER TEXTURES
        mc.fontManager.missingFontSet.reload(Set.of());
        mc.levelExtractor.allChanged();
        // BLOCK UPDATES OF THE NEXT PACKETS NEED THE SECTION MANAGER SODIUM RELEASED ABOVE
        if (sodium != null) sodium.reload();

        // THE OPEN SCREEN AND THE RESIZE LISTENERS SEE THE NEW WINDOW ONCE THE RESOURCES ARE BACK
        if (fullscreen) {
            // LIKE F11 FROM THE WINDOWED WINDOW, SO FULLSCREEN TAKES THE MONITOR UNDER IT
            window.toggleFullScreen();
            window.updateFullscreenIfChanged();
        } else {
            mc.framebufferSizeChanged();
        }
        GLFW.glfwShowWindow(window.handle());
        if (grabbed) mc.mouseHandler.grabMouse();

        if ((window.backend() instanceof VulkanBackend) != toVulkan) LOGGER.warn(IT, "The hotswap fell back to {}", info.backendName());
        // THE RUNNING BACKEND IS NOW DECIDED FOR THIS PREFERENCE
        mc.options.preferredGraphicsBackendFromStartup = mc.options.preferredGraphicsBackend().get();
        mc.options.exclusiveFullscreenFromStartup = exclusive;
        mc.options.save();
        LOGGER.info(IT, "Graphics backend hotswapped to {} ({}) in {} ms", info.backendName(), info.name(), Util.getMillis() - start);
    }

    // THE CACHES SKIP EVERY CALL THAT SETS WHAT THEY ALREADY HOLD
    private static void resetGlStateCaches() {
        GlStateManager.readFbo = 0;
        GlStateManager.writeFbo = 0;
        GlStateManager.activeTexture = 0;
        Arrays.fill(GlStateManager.COLOR_MASK, 15);
        for (final GlStateManager.TextureState texture: GlStateManager.TEXTURES) texture.binding = 0;
        for (final GlStateManager.BlendState blend: GlStateManager.BLEND) {
            if (blend == null) continue;
            blend.mode.enabled = false;
            blend.srcRgb = 1;
            blend.dstRgb = 0;
            blend.modeRgb = 32_774;
            blend.srcAlpha = 1;
            blend.dstAlpha = 0;
            blend.modeAlpha = 32_774;
        }
        GlStateManager.DEPTH.mode.enabled = false;
        GlStateManager.DEPTH.mask = true;
        GlStateManager.DEPTH.func = 513;
        GlStateManager.CULL.enable.enabled = false;
        GlStateManager.POLY_OFFSET.fill.enabled = false;
        GlStateManager.POLY_OFFSET.factor = 0.0F;
        GlStateManager.POLY_OFFSET.units = 0.0F;
        GlStateManager.COLOR_LOGIC.enable.enabled = false;
        GlStateManager.COLOR_LOGIC.op = 5_379;
        GlStateManager.SCISSOR.mode.enabled = false;
        Chloride.PLATFORM.resetGlCaches();
    }
}
