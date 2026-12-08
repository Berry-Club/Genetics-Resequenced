package dev.aaronhowser.mods.geneticsresequenced.attachment

import com.mojang.serialization.Codec
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isHolder
import dev.aaronhowser.mods.geneticsresequenced.GeneticsResequenced
import dev.aaronhowser.mods.geneticsresequenced.attachment.TemporaryGenesData.Companion.temporaryGeneHolders
import dev.aaronhowser.mods.geneticsresequenced.config.ServerConfig
import dev.aaronhowser.mods.geneticsresequenced.datamap.OverridingGenes
import dev.aaronhowser.mods.geneticsresequenced.event.custom.GeneChangeEvent
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isDisabled
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isHelixOnly
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isNegative
import dev.aaronhowser.mods.geneticsresequenced.packet.server_to_client.SetGenesPacket
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttachmentTypes
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import net.minecraft.core.Holder
import net.minecraft.core.HolderLookup
import net.minecraft.core.HolderSet
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import thedarkcolour.kotlinforforge.neoforge.forge.FORGE_BUS
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract


data class GenesData(
	val genes: HolderSet<Gene>
) {

	constructor() : this(HolderSet.empty())
	constructor(set: Set<Holder<Gene>>) : this(HolderSet.direct(set.toList()))

	companion object {

		val CODEC: Codec<GenesData> = Gene.CODEC.listOf().xmap(
			{ GenesData(it.toSet()) },
			{ it.genes.toList() }
		)

		fun syncPlayer(player: Player) {
			if (player !is ServerPlayer) return

			val packet = SetGenesPacket(player.id, player.permanentGeneHolders)
			packet.messagePlayer(player)
		}

		@JvmStatic
		var LivingEntity.permanentGeneHolders: Set<Holder<Gene>>
			get() = this.getData(ModAttachmentTypes.GENE_CONTAINER).genes.toSet()
			private set(value) {
				this.setData(ModAttachmentTypes.GENE_CONTAINER, GenesData(value))
			}

		@JvmStatic
		fun LivingEntity.getActiveGenes(): Set<Holder<Gene>> {
			return this.permanentGeneHolders + this.temporaryGeneHolders
		}

		@JvmStatic
		fun LivingEntity.getEffectiveGenes(): Set<Holder<Gene>> {
			val effectiveGenes = mutableSetOf<Holder<Gene>>()
			val overriddenGenes = mutableSetOf<Holder<Gene>>()

			for (geneHolder in this.getActiveGenes()) {
				if (geneHolder.isDisabled) continue

				effectiveGenes.add(geneHolder)
				val overrides = geneHolder.getData(OverridingGenes.DATA_MAP) ?: continue
				for (overriddenGene in overrides.inferiorGenes) {
					if (overriddenGene != geneHolder) overriddenGenes.add(overriddenGene)
				}
			}

			effectiveGenes.removeAll(overriddenGenes)
			return effectiveGenes
		}

		@JvmStatic
		@OptIn(ExperimentalContracts::class)
		fun Entity.hasEffectiveGene(gene: Holder<Gene>): Boolean {
			contract { returns(true) implies (this@hasEffectiveGene is LivingEntity) }
			if (!this.hasGene(gene)) return false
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
		fun LivingEntity.addGene(newGeneHolder: Holder<Gene>): Boolean {
			if (this.hasGene(newGeneHolder)) return false

			if (newGeneHolder.isHelixOnly) {
				GeneticsResequenced.LOGGER.debug(
					"Cannot add gene $newGeneHolder to entities, as it has tag `#geneticsresequenced:helix_only`."
				)
				return false
			}

			if (
				this is Player
				&& newGeneHolder.isNegative
				&& ServerConfig.CONFIG.disableGivingPlayersNegativeGenes.get()
				&& !newGeneHolder.isHolder(ModGenes.CRINGE)
			) {
				GeneticsResequenced.LOGGER.debug(
					StringBuilder()
						.append("Tried to give negative gene ")
						.append(newGeneHolder.key?.location() ?: newGeneHolder)
						.append(" to player ").append(name.string)
						.append(", but \"disableGivingPlayersNegativeGenes\" is true in the server config.")
						.toString()
				)
				return false
			}

			val allowedTypes = newGeneHolder.value().allowedEntities.map(Holder<EntityType<*>>::value)
			if (this.type !in allowedTypes) {
				GeneticsResequenced.LOGGER.debug(
					StringBuilder()
						.append("Tried to give gene ")
						.append(newGeneHolder.key?.location() ?: newGeneHolder)
						.append(" to entity ").append(name.string)
						.append(", but that entity type cannot have that gene!")
						.toString()
				)
				return false
			}

			val incompatibleGenes = newGeneHolder.value().incompatibleGenes
			val foundIncompatibleGenes = this.permanentGeneHolders.filter { it.key in incompatibleGenes }
			if (foundIncompatibleGenes.isNotEmpty()) {
				GeneticsResequenced.LOGGER.debug(
					StringBuilder()
						.append("Tried to give gene ")
						.append(newGeneHolder.key?.location() ?: newGeneHolder)
						.append(" to entity ").append(name.string)
						.append(", but it is incompatible with the following genes the entity already has: ")
						.append(foundIncompatibleGenes.joinToString { it.key?.location().toString() })
						.toString()
				)
				return false
			}

			val eventPre = GeneChangeEvent.Pre(this@addGene, newGeneHolder, true)
			if (FORGE_BUS.post(eventPre).isCanceled) {
				GeneticsResequenced.LOGGER.debug("Event was canceled: $eventPre")
				return false
			}

			this.permanentGeneHolders += newGeneHolder

			val eventPost = GeneChangeEvent.Post(this@addGene, newGeneHolder, true)
			FORGE_BUS.post(eventPost)

			return true
		}

		@JvmStatic
		fun LivingEntity.addGene(newGeneKey: ResourceKey<Gene>): Boolean {
			val holder = ModGenes.fromResourceKey(registryAccess(), newGeneKey) ?: return false
			return this.addGene(holder)
		}

		@JvmStatic
		fun LivingEntity.removeGene(removedGeneHolder: Holder<Gene>): Boolean {
			if (removedGeneHolder !in this.permanentGeneHolders) return false

			val eventPre = GeneChangeEvent.Pre(this, removedGeneHolder, false)
			val wasCanceled = FORGE_BUS.post(eventPre).isCanceled
			if (wasCanceled) {
				GeneticsResequenced.LOGGER.debug("Event was canceled: $eventPre")
				return false
			}

			this.permanentGeneHolders -= removedGeneHolder

			val eventPost = GeneChangeEvent.Post(this, removedGeneHolder, false)
			FORGE_BUS.post(eventPost)

			return true
		}

		@JvmStatic
		fun LivingEntity.removeGene(removedGeneKey: ResourceKey<Gene>): Boolean {
			val holder = ModGenes.fromResourceKey(registryAccess(), removedGeneKey) ?: return false
			return this.removeGene(holder)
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
		fun Collection<Holder<Gene>>.hasGene(registries: HolderLookup.Provider, geneKey: ResourceKey<Gene>): Boolean {
			val holder = ModGenes.fromResourceKey(registries, geneKey) ?: return false
			return this.hasGene(holder)
		}

		@JvmStatic
		fun Collection<Holder<Gene>>.hasGene(gene: Holder<Gene>): Boolean {
			return !gene.isDisabled && gene in this
		}

		@JvmStatic
		fun LivingEntity.removeAllGenes() {
			for (gene in this.permanentGeneHolders) {
				this.removeGene(gene)
			}
		}

		@JvmStatic
		fun LivingEntity.addAllGenes(registries: HolderLookup.Provider, includeNegative: Boolean = false) {
			val genesToAdd =
				ModGenes.getAllGeneHolders(registries).filter { includeNegative || !it.isNegative }

			for (gene in genesToAdd) {
				this.addGene(gene)
			}
		}

	}
}