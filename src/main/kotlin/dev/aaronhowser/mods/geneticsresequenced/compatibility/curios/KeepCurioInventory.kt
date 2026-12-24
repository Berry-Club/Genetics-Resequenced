package dev.aaronhowser.mods.geneticsresequenced.compatibility.curios

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isNotEmpty
import dev.aaronhowser.mods.geneticsresequenced.gene.behavior.DeathGenes
import net.minecraft.world.entity.player.Player
import net.neoforged.bus.api.SubscribeEvent
import top.theillusivec4.curios.api.event.DropRulesEvent
import top.theillusivec4.curios.api.type.capability.ICurio

object KeepCurioInventory {

	@SubscribeEvent
	fun keepCurios(event: DropRulesEvent) {
		val player = event.entity as? Player ?: return
		if (!DeathGenes.shouldKeepInventory(player)) return

		event.addOverride(
			{ it.isNotEmpty() },
			ICurio.DropRule.ALWAYS_KEEP
		)
	}

}