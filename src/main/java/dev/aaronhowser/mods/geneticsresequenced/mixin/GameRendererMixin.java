package dev.aaronhowser.mods.geneticsresequenced.mixin;

import dev.aaronhowser.mods.geneticsresequenced.gene.GeneExtensions;
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

	@Inject(
			method = "getNightVisionScale",
			at = @At("HEAD"),
			cancellable = true
	)
	private static void geneticsresequenced$getNightVisionScale(
			LivingEntity entity,
			float partialTicks,
			CallbackInfoReturnable<Float> callback
	) {
		if (GeneExtensions.hasEffectiveGene(entity, ModGenes.NIGHT_VISION)) {
			callback.setReturnValue(1.0F);
		}
	}

}