package dev.aaronhowser.mods.geneticsresequenced.gene.behavior

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.nextRange
import dev.aaronhowser.mods.geneticsresequenced.advancement.ModAdvancements
import dev.aaronhowser.mods.geneticsresequenced.attachment.GeneCooldowns
import dev.aaronhowser.mods.geneticsresequenced.attachment.KeptInventory
import dev.aaronhowser.mods.geneticsresequenced.attachment.KeptInventory.Companion.savedInventory
import dev.aaronhowser.mods.geneticsresequenced.config.ServerConfig
import dev.aaronhowser.mods.geneticsresequenced.entity.SupportSlime
import dev.aaronhowser.mods.geneticsresequenced.gene.GeneExtensions.hasEffectiveGene
import dev.aaronhowser.mods.geneticsresequenced.registry.ModAttributes
import dev.aaronhowser.mods.geneticsresequenced.registry.ModGenes
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Mth
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.GameRules
import net.minecraft.world.level.Level
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent
import net.neoforged.neoforge.event.level.ExplosionEvent
import java.util.*

object DeathGenes {

	fun shouldKeepInventory(player: Player): Boolean {
		val level = player.level()
		return !level.isClientSide
			&& !level.gameRules.getBoolean(GameRules.RULE_KEEPINVENTORY)
			&& !level.levelData.isHardcore
			&& player.hasEffectiveGene(ModGenes.KEEP_INVENTORY)
	}

	fun saveInventory(player: Player) {
		if (!shouldKeepInventory(player)) return

		val inventory = player.inventory
		val slots = ArrayList<ItemStack>(inventory.containerSize)
		for (slot in 0 until inventory.containerSize) {
			slots.add(inventory.getItem(slot).copy())
		}

		val previous = player.savedInventory
		val overflow = previous.overflow.toMutableList()
		for (stack in previous.slots) {
			if (!stack.isEmpty) overflow.add(stack)
		}

		player.savedInventory = KeptInventory(slots, overflow)
		inventory.clearContent()
	}

	fun returnInventory(player: Player) {
		val saved = player.savedInventory
		if (saved.slots.isEmpty() && saved.overflow.isEmpty()) return

		val inventory = player.inventory
		val overflow = mutableListOf<ItemStack>()
		for (slot in saved.slots.indices) {
			val stack = saved.slots[slot]
			if (stack.isEmpty) continue

			if (slot < inventory.containerSize && inventory.getItem(slot).isEmpty) {
				inventory.setItem(slot, stack)
			} else {
				overflow.add(stack)
			}
		}

		overflow.addAll(saved.overflow)
		val remaining = mutableListOf<ItemStack>()
		for (stack in overflow) {
			inventory.add(stack)
			if (stack.isEmpty) continue

			val droppedItem = ItemEntity(player.level(), player.x, player.y, player.z, stack.copy())
			if (!player.level().addFreshEntity(droppedItem)) {
				remaining.add(stack)
			}
		}

		player.savedInventory = KeptInventory(emptyList(), remaining)
	}

	fun handleEmeraldHeart(event: LivingDeathEvent) {
		val entity = event.entity
		if (!entity.hasEffectiveGene(ModGenes.EMERALD_HEART)) return

		if (entity !is Player) {
			val itemEntity = ItemEntity(entity.level(), entity.x, entity.y, entity.z, ItemStack(Items.EMERALD, 1))
			entity.level().addFreshEntity(itemEntity)
			return
		}

		val putOnCooldown = GeneCooldowns.addCooldown(
			entity,
			ModGenes.EMERALD_HEART,
			ServerConfig.CONFIG.emeraldHeartCooldown.get()
		)

		if (!putOnCooldown) return

		entity.inventory.add(ItemStack(Items.EMERALD, 1))
	}

	private val RECENTLY_EXPLODED_ENTITIES: MutableSet<UUID> = mutableSetOf()

	private const val GUNPOWDER_REQUIRED = 5
	private const val EXPLOSION_STRENGTH = 3f

	fun handleExplosiveExit(event: LivingDeathEvent) {
		val entity = event.entity
		if (!entity.hasEffectiveGene(ModGenes.EXPLOSIVE_EXIT)) return

		val shouldExplode = if (entity !is Player) {
			true
		} else {
			val amountGunpowder = entity.inventory.items.sumOf { if (it.item == Items.GUNPOWDER) it.count else 0 }
			amountGunpowder >= GUNPOWDER_REQUIRED
		}

		if (!shouldExplode) return

		RECENTLY_EXPLODED_ENTITIES.add(entity.uuid)

		entity.level().explode(
			entity,
			entity.x,
			entity.y,
			entity.z,
			EXPLOSION_STRENGTH,
			Level.ExplosionInteraction.NONE // What the heck does this do
		)

		RECENTLY_EXPLODED_ENTITIES.remove(entity.uuid)

		if (entity is Player) {
			var amountGunpowderRemoved = 0
			for (stack in entity.inventory.items) {
				if (stack.item != Items.GUNPOWDER) continue

				while (stack.count > 0 && amountGunpowderRemoved < GUNPOWDER_REQUIRED) {
					stack.shrink(1)
					amountGunpowderRemoved++
				}

				if (amountGunpowderRemoved >= GUNPOWDER_REQUIRED) break
			}
		}

	}

	fun explosiveExitDetonation(event: ExplosionEvent.Detonate) {
		val exploderUuid = event.explosion.directSourceEntity?.uuid
		if (exploderUuid !in RECENTLY_EXPLODED_ENTITIES) return

		event.affectedEntities.removeAll { it !is LivingEntity }
		event.affectedBlocks.clear()
	}

	fun handleSlimyDeath(event: LivingDeathEvent) {
		if (event.isCanceled) return

		val entity = event.entity
		if (!entity.hasEffectiveGene(ModGenes.SLIMY_DEATH)) return

		val putOnCooldown = GeneCooldowns.addCooldown(
			entity,
			ModGenes.SLIMY_DEATH,
			ServerConfig.CONFIG.slimyDeathCooldown.get()
		)

		if (!putOnCooldown) return

		val amount = entity.random.nextRange(3, 6)
		val level = entity.level()

		for (i in 0 until amount) {
			val supportSlime = SupportSlime(entity.level(), entity.uuid)

			val randomNearbyPosition = entity.position().add(
				entity.random.nextRange(-1.0, 1.0),
				0.0,
				entity.random.nextRange(-1.0, 1.0)
			)

			supportSlime.moveTo(randomNearbyPosition.x, randomNearbyPosition.y, randomNearbyPosition.z)
			level.addFreshEntity(supportSlime)
		}

		event.isCanceled = true
		entity.health = entity.maxHealth * ServerConfig.CONFIG.slimyDeathHealthMultiplier.get().toFloat()

		if (entity is ServerPlayer) {
			ModAdvancements.trigger(entity, ModAdvancements.TRIGGER_SLIMY_DEATH)
		}
	}

	fun handleExperienced(event: LivingExperienceDropEvent) {
		val entity = event.entity
		if (!entity.hasEffectiveGene(ModGenes.EXPERIENCED)) return

		val multiplier = entity.getAttributeValue(ModAttributes.XP_DROP_MULTIPLIER)
		event.droppedExperience = Mth.ceil(event.droppedExperience * multiplier)
	}

}