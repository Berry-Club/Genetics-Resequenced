package dev.aaronhowser.mods.geneticsresequenced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aaronhowser.mods.geneticsresequenced.gene.GeneExtensions;
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {

	@WrapOperation(
			method = "updateLightTexture",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"
			)
	)
	private boolean geneticsresequenced$hasNightVision(LocalPlayer player, Holder<MobEffect> effect, Operation<Boolean> original) {
		return original.call(player, effect)
				|| (effect == MobEffects.NIGHT_VISION && GeneExtensions.hasEffectiveGene(player, ModGenes.NIGHT_VISION));
	}

	@WrapOperation(
			method = "updateLightTexture",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/GameRenderer;getNightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F"
			)
	)
	private float geneticsresequenced$getNightVisionScale(LivingEntity player, float partialTicks, Operation<Float> original) {
		if (GeneExtensions.hasEffectiveGene(player, ModGenes.NIGHT_VISION)) {
			return 1.0F;
		}

		return original.call(player, partialTicks);
	}

}