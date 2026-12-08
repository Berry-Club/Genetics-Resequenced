package dev.aaronhowser.mods.geneticsresequenced.util

import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isServerSide
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isTrue
import dev.aaronhowser.mods.geneticsresequenced.GeneticsResequenced
import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.getEffectiveGenes
import dev.aaronhowser.mods.geneticsresequenced.config.ClientConfig
import dev.aaronhowser.mods.geneticsresequenced.gene.behavior.OtherGenes
import dev.aaronhowser.mods.geneticsresequenced.item.components.SpecificEntityItemComponent
import dev.aaronhowser.mods.geneticsresequenced.registry.ModItems
import net.minecraft.client.Minecraft
import net.minecraft.client.Options
import net.minecraft.core.RegistryAccess
import net.minecraft.world.InteractionHand
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.PlayerModelPart

object ClientUtil {

	val localRegistryAccess: RegistryAccess?
		get() = Minecraft.getInstance().level?.registryAccess()

	fun playerIsCreative(): Boolean = AaronClientUtil.localPlayer?.isCreative.isTrue()

	private fun getOptions(): Options = Minecraft.getInstance().options

	private var removedSkinLayers: Set<PlayerModelPart> = emptySet()
	fun shearPlayerSkin() {
		val options = getOptions()

		val enabledModelParts = options.modelParts.toMutableSet()
		if (!ClientConfig.CONFIG.woolyRemovesCape.get()) {
			enabledModelParts.remove(PlayerModelPart.CAPE)
		}

		for (part in enabledModelParts) {
			options.toggleModelPart(part, false)
		}

		this.removedSkinLayers = enabledModelParts

		GeneticsResequenced.LOGGER.info("Sheared layers off player skin: ${this.removedSkinLayers.joinToString(", ")}")
	}

	fun addSkinLayersBack() {
		if (this.removedSkinLayers.isEmpty()) return

		val options = getOptions()
		for (part in this.removedSkinLayers) {
			options.toggleModelPart(part, true)
		}

		GeneticsResequenced.LOGGER.info("Added layers back to player skin: ${this.removedSkinLayers.joinToString(", ")}")
		this.removedSkinLayers = emptySet()
	}

	@JvmStatic
	fun shouldHidePotionInInventory(mobEffectInstance: MobEffectInstance): Boolean {
		val localPlayer = AaronClientUtil.localPlayer ?: return false

		val playerGeneHolders = localPlayer.getEffectiveGenes()

		for (geneHolder in playerGeneHolders) {
			val genePotions = geneHolder.value().potionDetails

			for (potionDetail in genePotions) {
				if (potionDetail.showIcon) continue

				if (potionDetail.effect == mobEffectInstance.effect
					&& (potionDetail.level - 1) >= mobEffectInstance.amplifier
				) {
					return true
				}
			}
		}

		return false
	}

	@JvmStatic
	fun shouldMobGlow(entityToGlow: LivingEntity): Boolean {
		val level = entityToGlow.level()
		if (level.isServerSide) return false

		if (OtherGenes.shouldMobGlowFromMobSight(entityToGlow)) {
			return true
		}

		val localPlayer = AaronClientUtil.localPlayer ?: return false
		val mainHandStack = localPlayer.getItemInHand(InteractionHand.MAIN_HAND)
		val offHandStack = localPlayer.getItemInHand(InteractionHand.OFF_HAND)

		if (mainHandStack.isItem(ModItems.METAL_SYRINGE)) {
			val syringeUuid = SpecificEntityItemComponent.getEntityUuid(mainHandStack)
			if (syringeUuid != null && syringeUuid == entityToGlow.uuid) {
				return true
			}
		}

		if (offHandStack.isItem(ModItems.METAL_SYRINGE)) {
			val syringeUuid = SpecificEntityItemComponent.getEntityUuid(offHandStack)
			if (syringeUuid != null && syringeUuid == entityToGlow.uuid) {
				return true
			}
		}

		return false
	}

}