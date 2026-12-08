package dev.aaronhowser.mods.geneticsresequenced.gene.behavior

import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.getEffectiveGenes
import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.permanentGeneHolders
import dev.aaronhowser.mods.geneticsresequenced.gene.Gene
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttributes
import net.minecraft.core.Holder
import net.minecraft.world.entity.LivingEntity
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent

object AttributeGenes {

	fun handleEfficiency(event: PlayerEvent.BreakSpeed) {
		val efficiencyAttribute = event.entity.attributes.getInstance(ModAttributes.EFFICIENCY) ?: return
		if (efficiencyAttribute.value <= 0.0) return

		event.newSpeed += (1 + efficiencyAttribute.value * efficiencyAttribute.value).toFloat()
	}

	fun updateModifiers(entity: LivingEntity, effectiveGenes: Set<Holder<Gene>>) {
		val permanentGenes = entity.permanentGeneHolders

		for (geneHolder in permanentGenes) {
			if (geneHolder in effectiveGenes) continue
			geneHolder.value().setAttributeModifiers(entity, false, reportMissingAttribute = false)
		}

		for (geneHolder in permanentGenes) {
			if (geneHolder !in effectiveGenes) continue
			geneHolder.value().setAttributeModifiers(entity, true, reportMissingAttribute = false)
		}
	}

	fun returnModifiersOnDeath(event: PlayerRespawnEvent) {
		val player = event.entity
		updateModifiers(player, player.getEffectiveGenes())
	}

	fun respawnWithMaxHealth(event: PlayerRespawnEvent) {
		val player = event.entity
		player.health = player.maxHealth
	}

}