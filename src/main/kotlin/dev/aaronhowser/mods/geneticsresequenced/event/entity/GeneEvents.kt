package dev.aaronhowser.mods.geneticsresequenced.event.entity

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.tell
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.withHoverText
import dev.aaronhowser.mods.aaron.scheduler.SchedulerExtensions.scheduleTaskInTicks
import dev.aaronhowser.mods.geneticsresequenced.GeneticsResequenced
import dev.aaronhowser.mods.geneticsresequenced.advancement.ModAdvancements
import dev.aaronhowser.mods.geneticsresequenced.attachment.EffectiveGenesCache
import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.getEffectiveGenes
import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.permanentGeneHolders
import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.removeGene
import dev.aaronhowser.mods.geneticsresequenced.data.GeneRequirements
import dev.aaronhowser.mods.geneticsresequenced.datagen.lang.ModLanguageProvider.Companion.toComponent
import dev.aaronhowser.mods.geneticsresequenced.datagen.lang.ModMessageLang
import dev.aaronhowser.mods.geneticsresequenced.event.custom.GeneChangeEvent
import dev.aaronhowser.mods.geneticsresequenced.event.custom.GeneCooldownEvent
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.getName
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene.Companion.isGene
import dev.aaronhowser.mods.geneticsresequenced.gene.behavior.AttributeGenes
import dev.aaronhowser.mods.geneticsresequenced.gene.behavior.TickGenes
import dev.aaronhowser.mods.geneticsresequenced.packet.server_to_client.GeneChangedPacket
import dev.aaronhowser.mods.geneticsresequenced.packet.server_to_client.ShearedPacket
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import dev.aaronhowser.mods.geneticsresequenced.util.OtherUtil
import net.minecraft.core.Holder
import net.minecraft.network.chat.Style
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.LivingEntity
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.event.TagsUpdatedEvent
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent

@EventBusSubscriber(
	modid = GeneticsResequenced.MOD_ID
)
object GeneEvents {

	@SubscribeEvent(priority = EventPriority.LOWEST)
	fun afterGeneChanged(event: GeneChangeEvent.Post) {
		val (livingEntity: LivingEntity, geneHolder: Holder<Gene>, wasAdded: Boolean) = event

		tellAllPlayersGeneChanged(livingEntity, geneHolder, wasAdded)

		val effectiveGenes = livingEntity.getEffectiveGenes()
		if (!wasAdded || geneHolder in effectiveGenes) {
			geneHolder.value().setAttributeModifiers(livingEntity, wasAdded)
		}
		AttributeGenes.updateModifiers(livingEntity, effectiveGenes)

		if (!wasAdded && geneHolder.value().potions.isNotEmpty()) {
			TickGenes.handlePotionGeneRemoved(livingEntity, geneHolder)
		}

		if (livingEntity is ServerPlayer) {
			if (wasAdded) {
				ModAdvancements.triggerGeneAdded(livingEntity, geneHolder)
			}
		}

		livingEntity.level().scheduleTaskInTicks(1) {
			checkForMissingRequirements(livingEntity)
		}
	}

	private fun checkForMissingRequirements(entity: LivingEntity) {
		val entityGeneHolders = entity.permanentGeneHolders

		for (geneHolder in entityGeneHolders) {
			val genesWithMissingRequirements = GeneRequirements.getRequiredGeneHolders(
				geneHolder,
				entity.registryAccess()
			).filter { it !in entityGeneHolders }

			if (genesWithMissingRequirements.isEmpty()) continue

			entity.removeGene(geneHolder)

			val requiredGenesComponent =
				ModMessageLang.MISSING_GENE_REQUIREMENTS_LIST.toComponent()

			val missingGenes = GeneRequirements.getRequiredGeneHolders(
				geneHolder,
				entity.registryAccess()
			).filter { it !in entityGeneHolders }

			requiredGenesComponent.append(
				OtherUtil.componentList(
					missingGenes.map(Gene::getNameComponent)
				)
			)

			if (!entity.level().isClientSide) {
				entity.tell(ModMessageLang.MISSING_GENE_REQUIREMENTS_1.toComponent(geneHolder.getName()))
				entity.tell(
					ModMessageLang.MISSING_GENE_REQUIREMENTS_2.toComponent()
						.withStyle(Style.EMPTY.withHoverText(requiredGenesComponent))
				)
			}
		}
	}

	private fun tellAllPlayersGeneChanged(entity: LivingEntity, changedGene: Holder<Gene>, wasAdded: Boolean) {
		if (entity.level().isClientSide) return

		val server = entity.server
		if (server == null) {
			GeneticsResequenced.LOGGER.error("Server is null when trying to tell all players about gene change")
			return
		}

		val packet = GeneChangedPacket(entity.id, changedGene, wasAdded)
		packet.messageAllPlayers()
	}

	@SubscribeEvent
	fun onCooldownEnded(event: GeneCooldownEvent.Remove) {
		val (entity, geneHolder) = event

		if (entity is ServerPlayer && geneHolder.isGene(ModGenes.WOOLY)) {
			val packet = ShearedPacket(removingSkin = false)
			packet.messagePlayer(entity)
		}
	}

	@SubscribeEvent
	fun onTagsUpdated(event: TagsUpdatedEvent) {
		EffectiveGenesCache.invalidateAll()
	}

	@SubscribeEvent
	fun onDataMapsUpdated(event: DataMapsUpdatedEvent) {
		if (event.registryKey == ModGenes.GENE_REGISTRY_KEY) {
			EffectiveGenesCache.invalidateAll()
		}
	}

}