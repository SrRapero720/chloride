package me.srrapero720.chloride.mixins.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CloudRenderer.class)
public class CloudHeightMixin {
    // DEFAULT OF THE CLOUD_HEIGHT ATTRIBUTE, DIMENSIONS AND BIOMES WITH THEIR OWN HEIGHT ARE LEFT ALONE
    @Unique private static final float CHLORIDE_VANILLA_CLOUD_HEIGHT = 192.33F;
    @Unique private static final int CHLORIDE_DEFAULT_HEIGHT = 192; // THE CONFIG DEFAULT, THE OPTION MOVES THE CLOUDS BY ITS DISTANCE TO IT

    // AN OFFSET KEEPS THE FRACTION OF VANILLA, WHICH STOPS THE CLOUDS FROM FLICKERING AGAINST THE TOP OF BLOCKS
    // A BARE NAME WOULD PICK THE RELOAD LISTENER OVERLOAD OF PREPARE
    @ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float inject$cloudHeight(final float height) {
        return height == CHLORIDE_VANILLA_CLOUD_HEIGHT ? height + (ChlorideConfig.world.cloudsHeight - CHLORIDE_DEFAULT_HEIGHT) : height;
    }
}