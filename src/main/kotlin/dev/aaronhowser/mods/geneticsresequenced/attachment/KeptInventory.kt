package dev.aaronhowser.mods.geneticsresequenced.attachment

import com.mojang.serialization.Codec
import net.minecraft.world.entity.player.Inventory
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttachmentTypes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.util.Collections

data class KeptInventory(
	val slots: List<ItemStack>
) {

	constructor() : this(emptyList())

	companion object {

		private val INVENTORY_CODEC: Codec<KeptInventory> =
			ItemStack.OPTIONAL_CODEC.listOf()
				.fieldOf("slots")
				.codec()
				.xmap(::KeptInventory, KeptInventory::slots)

		//TODO: Remove legacy support
		val CODEC: Codec<KeptInventory> =
			Codec.withAlternative(
				INVENTORY_CODEC,
				ItemStack.CODEC.listOf(),
				::fromLegacyInventory
			)

		// Legacy stacks have no slot information. Put them past the offhand for normal insertion.
		private fun fromLegacyInventory(stacks: List<ItemStack>): KeptInventory =
			KeptInventory(Collections.nCopies(Inventory.SLOT_OFFHAND + 1, ItemStack.EMPTY) + stacks)

		var Player.savedInventory: KeptInventory?
			get() = getExistingDataOrNull(ModAttachmentTypes.KEPT_INVENTORY)
			set(value) {
				if (value == null) {
					removeData(ModAttachmentTypes.KEPT_INVENTORY)
				} else {
					setData(ModAttachmentTypes.KEPT_INVENTORY, value)
				}
			}

	}

}