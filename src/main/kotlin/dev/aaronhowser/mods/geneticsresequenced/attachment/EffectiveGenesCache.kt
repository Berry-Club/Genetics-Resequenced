package dev.aaronhowser.mods.geneticsresequenced.attachment

import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.getActiveGenes
import dev.aaronhowser.mods.geneticsresequenced.datamap.OverridingGenes
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isDisabled
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttachmentTypes
import net.minecraft.core.Holder
import net.minecraft.world.entity.LivingEntity
import java.util.Collections
import java.util.concurrent.atomic.AtomicLong

class EffectiveGenesCache {

	private var cachedPermanentGenes: GenesData? = null
	private var cachedTemporaryGenes: TemporaryGenesData? = null
	private var cachedRevision = -1L
	private var cachedGenes: Set<Holder<Gene>> = emptySet()

	fun getGenes(entity: LivingEntity): Set<Holder<Gene>> {
		val permanentGenes = entity.getData(ModAttachmentTypes.GENES)
		val temporaryGenes = entity.getData(ModAttachmentTypes.TEMPORARY_GENES)
		val revision = datapackRevision.get()

		if (
			cachedRevision == revision
			&& cachedPermanentGenes === permanentGenes
			&& cachedTemporaryGenes === temporaryGenes
		) {
			return cachedGenes
		}

		val effectiveGenes = mutableSetOf<Holder<Gene>>()
		val overriddenGenes = mutableSetOf<Holder<Gene>>()

		for (geneHolder in entity.getActiveGenes()) {
			if (geneHolder.isDisabled) continue

			effectiveGenes.add(geneHolder)
			val overrides = geneHolder.getData(OverridingGenes.DATA_MAP) ?: continue
			for (overriddenGene in overrides.inferiorGenes) {
				if (overriddenGene != geneHolder) overriddenGenes.add(overriddenGene)
			}
		}

		effectiveGenes.removeAll(overriddenGenes)
		cachedGenes = Collections.unmodifiableSet(effectiveGenes)
		cachedPermanentGenes = permanentGenes
		cachedTemporaryGenes = temporaryGenes
		cachedRevision = revision

		return cachedGenes
	}

	companion object {
		private val datapackRevision = AtomicLong()

		fun invalidateAll() {
			datapackRevision.incrementAndGet()
		}
	}

}