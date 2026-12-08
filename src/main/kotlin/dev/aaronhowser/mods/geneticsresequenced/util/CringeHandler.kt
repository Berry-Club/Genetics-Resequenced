package dev.aaronhowser.mods.geneticsresequenced.util

import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.status
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.withHoverText
import dev.aaronhowser.mods.aaron.scheduler.SchedulerExtensions.scheduleTaskInTicks
import dev.aaronhowser.mods.geneticsresequenced.GeneticsResequenced
import dev.aaronhowser.mods.geneticsresequenced.attachment.GenesData.Companion.hasEffectiveGene
import dev.aaronhowser.mods.geneticsresequenced.config.ClientConfig
import dev.aaronhowser.mods.geneticsresequenced.datagen.lang.ModLanguageProvider.Companion.toComponent
import dev.aaronhowser.mods.geneticsresequenced.datagen.lang.ModMessageLang
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style

object CringeHandler {

	private var languageChangeAttempts = 0
		set(value) {
			field = value.coerceAtLeast(0)
		}

	private var nonCringeLanguage: String? = null
	private var hadEffectiveCringe = false

	fun updateCringeLanguage() {
		val localPlayer = AaronClientUtil.localPlayer ?: return
		val hasEffectiveCringe = localPlayer.hasEffectiveGene(ModGenes.CRINGE)
		if (hasEffectiveCringe == hadEffectiveCringe) return

		hadEffectiveCringe = hasEffectiveCringe
		handleCringe(hasEffectiveCringe)
	}

	fun resetCringeLanguage() {
		hadEffectiveCringe = false
		handleCringe(false, 0)
	}

	private fun handleCringe(
		wasAdded: Boolean,
		countdownSeconds: Int = 10
	) {
		if (ClientConfig.CONFIG.disableCringeLangChange.get()) {
			GeneticsResequenced.LOGGER.info("Cringe language-changing is disabled in the config!")
			return
		}

		val languageManager = Minecraft.getInstance().languageManager
		val currentLanguage = languageManager.selected

		val lolcat = "lol_us"

		if (wasAdded) {
			if (!currentLanguage.startsWith("en_")) {
				GeneticsResequenced.LOGGER.warn("Cringe language-changing is only available in English!")
				return
			}

			this.nonCringeLanguage = currentLanguage
			languageManager.selected = lolcat

			GeneticsResequenced.LOGGER.info("Changed language to cringe!")
		} else {
			if (languageManager.selected != lolcat) return

			if (this.nonCringeLanguage == null && languageManager.selected == lolcat) {
				GeneticsResequenced.LOGGER.warn("Tried to remove cringe language, but no non-cringe language was saved!")
				return
			}

			languageManager.selected = this.nonCringeLanguage ?: "en_us"
			this.nonCringeLanguage = null

			GeneticsResequenced.LOGGER.info("Changed language back to non-cringe!")
		}

		val localPlayer = AaronClientUtil.localPlayer ?: return

		localPlayer.level().scheduleTaskInTicks(1) {
			val component = if (wasAdded) {
				ModMessageLang.CRINGE_ADDED.toComponent(countdownSeconds)
			} else {
				ModMessageLang.CRINGE_REMOVED.toComponent(countdownSeconds)
			}.withStyle(Style.EMPTY.withHoverText(ModMessageLang.CRINGE_CONFIG.toComponent()))

			localPlayer.sendSystemMessage(component)
		}

		var secondsLeft = countdownSeconds

		while (secondsLeft > 0) {
			val scheduleIn = 20 * (countdownSeconds - secondsLeft)
			if (scheduleIn != 0) {
				val secondsLeftFinal = secondsLeft

				localPlayer.level().scheduleTaskInTicks(scheduleIn) {
					AaronClientUtil.localPlayer?.status(Component.literal("$secondsLeftFinal..."))
				}
			}

			secondsLeft--
		}

		this.languageChangeAttempts++
		localPlayer.level().scheduleTaskInTicks(20 * countdownSeconds) {
			localPlayer.sendSystemMessage(
				ModMessageLang.CRINGE_RELOADING
					.toComponent()
					.withStyle(Style.EMPTY.withHoverText(ModMessageLang.CRINGE_CONFIG.toComponent()))
			)

			if (this.languageChangeAttempts == 1) {
				Minecraft.getInstance().reloadResourcePacks()
				this.languageChangeAttempts--
			} else {
				GeneticsResequenced.LOGGER.warn("Tried to reload resources, but it would have caused a concurrency error!")
			}
		}
	}

}