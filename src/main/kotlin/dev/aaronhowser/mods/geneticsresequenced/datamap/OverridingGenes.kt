package dev.aaronhowser.mods.geneticsresequenced.datamap

import com.mojang.serialization.Codec
import dev.aaronhowser.mods.geneticsresequenced.GeneticsResequenced
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import net.minecraft.core.Holder
import net.neoforged.neoforge.registries.datamaps.DataMapType

class OverridingGenes(
	val inferiorGenes: List<Holder<Gene>>
) {

	constructor(vararg genes: Holder<Gene>) : this(genes.toList())

	companion object {
		val CODEC: Codec<OverridingGenes> =
			Gene.CODEC.listOf().xmap(::OverridingGenes, OverridingGenes::inferiorGenes)

		val DATA_MAP: DataMapType<Gene, OverridingGenes> =
			DataMapType
				.builder(
					GeneticsResequenced.modResource("overriding_genes"),
					ModGenes.GENE_REGISTRY_KEY,
					CODEC
				)
				.synced(CODEC, true)
				.build()
	}

}