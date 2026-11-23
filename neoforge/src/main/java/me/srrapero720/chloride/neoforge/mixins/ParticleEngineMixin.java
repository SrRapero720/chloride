package me.srrapero720.chloride.neoforge.mixins;

import me.srrapero720.chloride.api.IParticleTypeData;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// NEOFORGE KEYS THE PARTICLE PROVIDERS BY Identifier, VANILLA KEEPS THE INT ID AND HAS NO LOOKUP TO SKIP
@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {

    @Redirect(method = "makeParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Registry;getKey(Ljava/lang/Object;)Lnet/minecraft/resources/Identifier;"))
    private Identifier redirect$particleRegistry(final Registry<?> instance, final Object type) {
        return ((IParticleTypeData) type).getId();
    }
}
