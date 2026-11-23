package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

public class HideNametag {

    /** True when the options hide the nametag drawn by that renderer. */
    public static boolean hidden(final EntityRenderer<?, ?> renderer) {
        if (!ChlorideConfig.entities.nametags.items && (renderer instanceof ItemFrameRenderer || renderer instanceof ItemEntityRenderer)) return true;
        if (!ChlorideConfig.entities.nametags.players && renderer instanceof AvatarRenderer) return true;
        return !ChlorideConfig.entities.nametags.entities;
    }
}
