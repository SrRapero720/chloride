package me.srrapero720.chloride.mixins.impl.darkness;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Darkness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EndFlashState;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.21.11 COMPUTES THE LIGHTMAP ON GPU (lightmap.fsh + LightmapInfo UBO), SO DARKNESS CAN'T TOUCH ITS PIXELS ANYMORE
// WHEN DARKNESS IS ON, THIS GATHERS THE SHADER INPUTS, Darkness.fillLightmap DOES ITS MATH ON CPU AND THIS UPLOADS IT
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @Unique private static final Vector3fc CHLORIDE_AMBIENT = new Vector3f(1.0F, 1.0F, 1.0F);
    @Unique private static final Vector3fc CHLORIDE_END_AMBIENT = new Vector3f(0.99F, 1.12F, 1.0F);

    @Shadow @Final private GpuTexture texture;
    @Shadow @Final private Minecraft minecraft;
    @Shadow public boolean updateLightTexture;
    @Shadow public float blockLightRedFlicker;

    @Unique private NativeImage chloride$pixels;

    @Shadow
    private float calculateDarknessScale(final LivingEntity entity, final float gamma, final float partialTick) {
        throw new AssertionError();
    }

    // THE LIGHTMAP TEXTURE IS CREATED WITHOUT USAGE_COPY_DST, WHICH writeToTexture NEEDS
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuDevice;createTexture(Ljava/lang/String;ILcom/mojang/blaze3d/textures/TextureFormat;IIII)Lcom/mojang/blaze3d/textures/GpuTexture;"), index = 1)
    public int modify$textureUsage(final int usage) {
        return usage | GpuTexture.USAGE_COPY_DST;
    }

    // RESOURCE PACKS THAT OVERRIDE lightmap.fsh ARE BYPASSED WHILE TRUE DARKNESS IS ON
    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    public void inject$darkenedUpdate(final float partialTicks, final CallbackInfo ci) {
        if (!Darkness.enabled) return;

        ci.cancel();
        if (!this.updateLightTexture) return;
        this.updateLightTexture = false;

        final ClientLevel level = this.minecraft.level;
        if (level == null) return;

        Profiler.get().push("lightTex");

        // SAME INPUTS THE VANILLA PASS FEEDS INTO THE LightmapInfo UBO
        final var player = this.minecraft.player;
        final var probe = this.minecraft.gameRenderer.getMainCamera().attributeProbe();
        final EndFlashState endFlash = level.endFlashState();
        final Vector3fc ambientColor = endFlash != null ? CHLORIDE_END_AMBIENT : CHLORIDE_AMBIENT;
        // THE END FLASHES BRIGHTEN THE SKY LIGHT, ONLY A THIRD WHILE THE BOSS FOG IS UP
        final float flash = endFlash == null || this.minecraft.options.hideLightningFlash().get() ? 0.0F : endFlash.getIntensity(partialTicks);
        final float skyLightFactor = probe.getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, partialTicks) + (this.minecraft.gui.getBossOverlay().shouldCreateWorldFog() ? flash / 3.0F : flash);

        final float effectScale = this.minecraft.options.darknessEffectScale().get().floatValue();
        final float darknessGamma = player.getEffectBlendFactor(MobEffects.DARKNESS, partialTicks) * effectScale;
        // THROUGH THE GAME METHOD, SO WHAT SHADER MODS HOOK THERE (THE DARKNESS FACTOR OF IRIS) STILL RUNS
        final float darknessScale = this.calculateDarknessScale(player, darknessGamma, partialTicks) * effectScale;

        final float waterVision = player.getWaterVision();
        final float nightVision;
        if (player.hasEffect(MobEffects.NIGHT_VISION)) {
            nightVision = GameRenderer.getNightVisionScale(player, partialTicks);
        } else if (waterVision > 0.0F && player.hasEffect(MobEffects.CONDUIT_POWER)) {
            nightVision = waterVision;
        } else {
            nightVision = 0.0F;
        }

        // EXTENDED BRIGHTNESS REPLACES THE GAMMA OPTION HERE THE SAME WAY ExtendedBrightnessMixin DOES ON THE GPU PATH
        final float gamma = ChlorideConfig.world.brightness > 100 ? ChlorideConfig.world.brightness / 100.0F : this.minecraft.options.gamma().get().floatValue();

        if (this.chloride$pixels == null) this.chloride$pixels = new NativeImage(16, 16, false);
        Darkness.fillLightmap(this.chloride$pixels, level.dimensionType().ambientLight(), skyLightFactor, this.blockLightRedFlicker + 1.5F, nightVision,
                darknessScale, this.minecraft.gameRenderer.getDarkenWorldAmount(partialTicks), Math.max(0.0F, gamma - darknessGamma),
                probe.getValue(EnvironmentAttributes.SKY_LIGHT_COLOR, partialTicks), ambientColor);

        RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, this.chloride$pixels);
        Profiler.get().pop();
    }

    @Inject(method = "close", at = @At("TAIL"))
    public void inject$close(final CallbackInfo ci) {
        if (this.chloride$pixels != null) {
            this.chloride$pixels.close();
            this.chloride$pixels = null;
        }
    }
}