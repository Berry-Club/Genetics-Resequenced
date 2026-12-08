package dev.aaronhowser.mods.geneticsresequenced.gene

import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.permanentGeneHolders
import dev.aaronhowser.mods.geneticsresequenced.attachment.TemporaryGenesData.Companion.temporaryGeneHolders
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isDisabled
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isGene
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttachmentTypes
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import net.minecraft.core.Holder
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

object GeneExtensions {

	@JvmStatic
	fun LivingEntity.getActiveGenes(): Set<Holder<Gene>> {
		return this.permanentGeneHolders + this.temporaryGeneHolders
	}

	@JvmStatic
	fun LivingEntity.getEffectiveGenes(): Set<Holder<Gene>> {
		return this.getData(ModAttachmentTypes.EFFECTIVE_GENES).getGenes(this)
	}

	@JvmStatic
	@OptIn(ExperimentalContracts::class)
	fun Entity.hasEffectiveGene(gene: Holder<Gene>): Boolean {
		contract { returns(true) implies (this@hasEffectiveGene is LivingEntity) }
		if (this !is LivingEntity) return false
		return gene in this.getEffectiveGenes()
	}

	@JvmStatic
	@OptIn(ExperimentalContracts::class)
	fun Entity.hasEffectiveGene(geneKey: ResourceKey<Gene>): Boolean {
		contract { returns(true) implies (this@hasEffectiveGene is LivingEntity) }
		val holder = ModGenes.fromResourceKey(registryAccess(), geneKey) ?: return false
		return this.hasEffectiveGene(holder)
	}

	@JvmStatic
	@OptIn(ExperimentalContracts::class)
	fun Entity.hasPermanentGene(gene: Holder<Gene>): Boolean {
		contract { returns(true) implies (this@hasPermanentGene is LivingEntity) }
		if (gene.isDisabled || this !is LivingEntity) return false

		return gene in this.permanentGeneHolders
	}

	@JvmStatic
	@OptIn(ExperimentalContracts::class)
	fun Entity.hasGene(gene: Holder<Gene>): Boolean {
		contract { returns(true) implies (this@hasGene is LivingEntity) }
		if (gene.isDisabled || this !is LivingEntity) return false

		return gene in this.permanentGeneHolders || gene in this.temporaryGeneHolders
	}

	@JvmStatic
	@OptIn(ExperimentalContracts::class)
	fun Entity.hasGene(geneKey: ResourceKey<Gene>): Boolean {
		contract { returns(true) implies (this@hasGene is LivingEntity) }

		val holder = ModGenes.fromResourceKey(registryAccess(), geneKey) ?: return false
		return this.hasGene(holder)
	}

	@JvmStatic
	fun Collection<Holder<Gene>>.containsGene(geneKey: ResourceKey<Gene>): Boolean {
		return any { it.isGene(geneKey) }
	}

}