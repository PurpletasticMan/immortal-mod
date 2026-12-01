package com.immortalmod.item;

import com.immortalmod.MagicManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The right-click magic items. All the lasting effects are handled by {@link MagicManager}. */
public final class MagicItems {
	private MagicItems() {
	}

	/** Casts a volley of falling stars where you are looking. */
	public static class StarfallWandItem extends Item {
		public StarfallWandItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel serverLevel) {
				Vec3 target = player.pick(40.0, 1.0F, false).getLocation();
				MagicManager.addStarfall(serverLevel, player, target, 9, 9.0F);
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.4F);
				player.getCooldowns().addCooldown(stack, 60);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Surrounds you with a bubble that blocks all damage and pushes enemies and projectiles away for 8 seconds. */
	public static class CelestialShieldItem extends Item {
		public CelestialShieldItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
				MagicManager.activateShield(serverPlayer, 160);
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.5F);
				player.getCooldowns().addCooldown(stack, 400);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Launches every mob and player (except you) within 24 blocks high into the air. */
	public static class GravityOrbItem extends Item {
		public GravityOrbItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel serverLevel) {
				int lifted = 0;
				for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(24.0),
						e -> e != player && e.isAlive() && e.distanceTo(player) <= 24.0F && !e.isSpectator())) {
					MagicManager.addLift(entity, 30);
					lifted++;
				}
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6F, 1.8F);
				player.getCooldowns().addCooldown(stack, 300);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Right-click to dash forward (1 second cooldown). Three jump-crits in a row summon a damage circle (see MagicManager). */
	public static class DashScytheItem extends Item {
		public DashScytheItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel serverLevel) {
				Vec3 look = player.getLookAngle();
				Vec3 flat = new Vec3(look.x, 0.0, look.z);
				if (flat.lengthSqr() > 1.0E-4) {
					MagicManager.launch(player, flat.normalize().scale(1.8).add(0.0, 0.2, 0.0));
				}
				MagicManager.trail(serverLevel, player);
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.6F);
				player.getCooldowns().addCooldown(stack, 20);
			}
			return InteractionResult.SUCCESS;
		}
	}
}
