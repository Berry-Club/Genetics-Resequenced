package dev.aaronhowser.mods.geneticsresequenced.datagen

import dev.aaronhowser.mods.geneticsresequenced.datamap.OverridingGenes
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes.getHolderOrThrow
import net.minecraft.core.HolderLookup
import net.minecraft.data.PackOutput
import net.neoforged.neoforge.common.data.DataMapProvider
import java.util.concurrent.CompletableFuture

class ModDataMapProvider(
	packOutput: PackOutput,
	lookupProvider: CompletableFuture<HolderLookup.Provider>
) : DataMapProvider(packOutput, lookupProvider) {

	override fun gather(provider: HolderLookup.Provider) {

		builder(OverridingGenes.DATA_MAP)
			.add(
				ModGenes.SPEED_FOUR,
				OverridingGenes(ModGenes.SPEED.getHolderOrThrow(provider), ModGenes.SPEED_TWO.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.SPEED_TWO,
				OverridingGenes(ModGenes.SPEED.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.REGENERATION_FOUR,
				OverridingGenes(ModGenes.REGENERATION.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.HASTE_TWO,
				OverridingGenes(ModGenes.HASTE.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.RESISTANCE_TWO,
				OverridingGenes(ModGenes.RESISTANCE.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.STRENGTH_TWO,
				OverridingGenes(ModGenes.STRENGTH.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.POISON_FOUR,
				OverridingGenes(ModGenes.POISON.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.SLOWNESS_FOUR,
				OverridingGenes(ModGenes.SLOWNESS.getHolderOrThrow(provider)),
				false
			)
			.add(
				ModGenes.SLOWNESS_SIX,
				OverridingGenes(ModGenes.SLOWNESS.getHolderOrThrow(provider), ModGenes.SLOWNESS_FOUR.getHolderOrThrow(provider)),
				false
			)
	}
}