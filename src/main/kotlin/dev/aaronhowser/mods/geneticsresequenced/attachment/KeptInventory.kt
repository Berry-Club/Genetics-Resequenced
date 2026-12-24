package dev.aaronhowser.mods.geneticsresequenced.attachment

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttachmentTypes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

data class KeptInventory(
	val slots: List<ItemStack>,
	val overflow: List<ItemStack>
) {

	constructor() : this(emptyList(), emptyList())

	companion object {

		private val INVENTORY_CODEC: Codec<KeptInventory> =
			RecordCodecBuilder.create { instance ->
				instance.group(
					ItemStack.OPTIONAL_CODEC.listOf()
						.fieldOf("slots")
						.forGetter(KeptInventory::slots),
					ItemStack.CODEC.listOf()
						.fieldOf("overflow")
						.forGetter(KeptInventory::overflow)
				).apply(instance, ::KeptInventory)
			}

		//TODO: Remove legacy support
		val CODEC: Codec<KeptInventory> =
			Codec.withAlternative(
				INVENTORY_CODEC,
				ItemStack.CODEC.listOf(),
				::fromLegacyInventory
			)

		private fun fromLegacyInventory(stacks: List<ItemStack>): KeptInventory =
			KeptInventory(emptyList(), stacks)

		var Player.savedInventory: KeptInventory
			get() = getData(ModAttachmentTypes.KEPT_INVENTORY)
			set(value) {
				setData(ModAttachmentTypes.KEPT_INVENTORY, value)
			}

	}

}