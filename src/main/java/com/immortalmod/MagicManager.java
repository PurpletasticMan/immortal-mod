package com.immortalmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Keeps track of everything the magic items leave running: falling stars, shields, lifted entities, damage circles, scythe combos. */
public final class MagicManager {
	private static final class Star {
		final ServerLevel level;
		final UUID owner;
		final Vec3 impact;
		final float damage;
		int ticksLeft;

		Star(ServerLevel level, UUID owner, Vec3 impact, float damage, int ticksLeft) {
			this.level = level;
			this.owner = owner;
			this.impact = impact;
			this.damage = damage;
			this.ticksLeft = ticksLeft;
		}
	}

	private static final class Lift {
		final ServerLevel level;
		final UUID entity;
		int ticksLeft;

		Lift(ServerLevel level, UUID entity, int ticksLeft) {
			this.level = level;
			this.entity = entity;
			this.ticksLeft = ticksLeft;
		}
	}

	private static final class Zone {
		final ServerLevel level;
		final UUID owner;
		final Vec3 center;
		final double radius;
		final float damage;
		int ticksLeft;

		Zone(ServerLevel level, UUID owner, Vec3 center, double radius, float damage, int ticksLeft) {
			this.level = level;
			this.owner = owner;
			this.center = center;
			this.radius = radius;
			this.damage = damage;
			this.ticksLeft = ticksLeft;
		}
	}

	private static final int STAR_FALL_TICKS = 18;
	private static final List<Star> STARS = new ArrayList<>();
	private static final List<Lift> LIFTS = new ArrayList<>();
	private static final List<Zone> ZONES = new ArrayList<>();
	private static final Map<UUID, Integer> SHIELDS = new HashMap<>();
	private static final Map<UUID, int[]> COMBOS = new HashMap<>(); // {crit count, ticks until the combo resets}

	private MagicManager() {
	}

	// ---------------------------------------------------------------- helpers

	/** Sets an entity's velocity and, for players, tells their client about it. */
	public static void launch(Entity entity, Vec3 velocity) {
		entity.setDeltaMovement(velocity);
		if (entity instanceof ServerPlayer player) {
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
	}

	public static void trail(ServerLevel level, Player player) {
		level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.5, 0.4, 0.2);
	}

	public static boolean hasShield(UUID player) {
		return SHIELDS.containsKey(player);
	}

	// ---------------------------------------------------------------- starfall wand

	public static void addStarfall(ServerLevel level, Player owner, Vec3 center, int count, float damage) {
		for (int i = 0; i < count; i++) {
			double angle = level.getRandom().nextDouble() * Math.PI * 2;
			double dist = level.getRandom().nextDouble() * 5.0;
			Vec3 impact = center.add(Math.cos(angle) * dist, 0.0, Math.sin(angle) * dist);
			STARS.add(new Star(level, owner.getUUID(), impact, damage, STAR_FALL_TICKS + i * 3));
		}
	}

	private static void tickStars() {
		Iterator<Star> it = STARS.iterator();
		while (it.hasNext()) {
			Star star = it.next();
			star.ticksLeft--;
			if (star.ticksLeft > STAR_FALL_TICKS) {
				continue; // still waiting its turn
			}
			if (star.ticksLeft > 0) {
				Vec3 p = star.impact.add(0.0, star.ticksLeft * 1.4, 0.0);
				star.level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 4, 0.1, 0.1, 0.1, 0.02);
				star.level.sendParticles(ParticleTypes.FIREWORK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
				continue;
			}
			Entity owner = star.level.getEntity(star.owner);
			AABB box = new AABB(star.impact.x - 3.5, star.impact.y - 2.0, star.impact.z - 3.5, star.impact.x + 3.5, star.impact.y + 4.0, star.impact.z + 3.5);
			for (LivingEntity target : star.level.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive())) {
				target.hurtServer(star.level, star.level.damageSources().magic(), star.damage);
			}
			star.level.sendParticles(ParticleTypes.EXPLOSION, star.impact.x, star.impact.y + 0.5, star.impact.z, 1, 0, 0, 0, 0);
			star.level.sendParticles(ParticleTypes.END_ROD, star.impact.x, star.impact.y + 0.5, star.impact.z, 30, 1.2, 0.6, 1.2, 0.15);
			star.level.playSound(null, star.impact.x, star.impact.y, star.impact.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.0F, 0.8F);
			it.remove();
		}
	}

	// ---------------------------------------------------------------- celestial shield

	public static void activateShield(ServerPlayer player, int ticks) {
		SHIELDS.put(player.getUUID(), ticks);
	}

	private static void tickShields(MinecraftServer server) {
		Iterator<Map.Entry<UUID, Integer>> it = SHIELDS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Integer> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			int left = entry.getValue() - 1;
			if (player == null || !player.isAlive() || left <= 0) {
				it.remove();
				continue;
			}
			entry.setValue(left);
			ServerLevel level = (ServerLevel) player.level();
			if (left % 2 == 0) {
				for (int i = 0; i < 14; i++) {
					double a = level.getRandom().nextDouble() * Math.PI * 2;
					double b = Math.acos(2 * level.getRandom().nextDouble() - 1);
					level.sendParticles(ParticleTypes.END_ROD, player.getX() + 3.4 * Math.sin(b) * Math.cos(a), player.getY() + 1.0 + 3.4 * Math.cos(b), player.getZ() + 3.4 * Math.sin(b) * Math.sin(a), 1, 0, 0, 0, 0);
				}
			}
			AABB box = player.getBoundingBox().inflate(3.6);
			for (Entity other : level.getEntitiesOfClass(Entity.class, box, e -> e != player && !(e instanceof ItemEntity) && e.isAlive())) {
				if (other instanceof Projectile projectile) {
					if (projectile.getOwner() != player) {
						projectile.discard();
					}
					continue;
				}
				if (other instanceof Player otherPlayer && otherPlayer.isSpectator()) {
					continue;
				}
				Vec3 away = other.position().subtract(player.position()).multiply(1, 0, 1);
				if (away.lengthSqr() > 1.0E-4) {
					launch(other, away.normalize().scale(0.7).add(0.0, 0.2, 0.0));
				}
			}
		}
	}

	// ---------------------------------------------------------------- gravity orb

	public static void addLift(LivingEntity entity, int ticks) {
		LIFTS.add(new Lift((ServerLevel) entity.level(), entity.getUUID(), ticks));
	}

	private static void tickLifts() {
		Iterator<Lift> it = LIFTS.iterator();
		while (it.hasNext()) {
			Lift lift = it.next();
			Entity entity = lift.level.getEntity(lift.entity);
			lift.ticksLeft--;
			if (entity == null || !entity.isAlive() || lift.ticksLeft <= 0) {
				it.remove();
				continue;
			}
			Vec3 motion = entity.getDeltaMovement();
			launch(entity, new Vec3(motion.x * 0.6, 0.55, motion.z * 0.6));
			if (lift.ticksLeft % 3 == 0) {
				lift.level.sendParticles(ParticleTypes.PORTAL, entity.getX(), entity.getY() + 0.5, entity.getZ(), 6, 0.3, 0.3, 0.3, 0.3);
			}
		}
	}

	// ---------------------------------------------------------------- scythe combo + damage circle

	/** Called whenever a player attacks something. Three jump-crits in a row with the Immortal Scythe summon a damage circle. */
	public static void onAttack(Player player, Entity target) {
		if (!(player.level() instanceof ServerLevel level) || !(target instanceof LivingEntity living)) {
			return;
		}
		if (!player.getMainHandItem().is(ModItems.IMMORTAL_SCYTHE)) {
			return;
		}
		boolean crit = player.getDeltaMovement().y < -0.1 && !player.isInWater() && player.getAttackStrengthScale(0.5F) > 0.9F;
		if (!crit) {
			COMBOS.remove(player.getUUID());
			return;
		}
		int[] combo = COMBOS.computeIfAbsent(player.getUUID(), k -> new int[] {0, 0});
		combo[0]++;
		combo[1] = 80;
		if (combo[0] >= 3) {
			COMBOS.remove(player.getUUID());
			ZONES.add(new Zone(level, player.getUUID(), living.position(), 5.0, 8.0F, 100));
			level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.8F);
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendSystemMessage(Component.literal("Damage circle!"), true);
			}
		} else if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendSystemMessage(Component.literal("Crit combo " + combo[0] + "/3"), true);
		}
	}

	private static void tickCombos() {
		Iterator<Map.Entry<UUID, int[]>> it = COMBOS.entrySet().iterator();
		while (it.hasNext()) {
			int[] combo = it.next().getValue();
			if (--combo[1] <= 0) {
				it.remove();
			}
		}
	}

	private static void tickZones() {
		Iterator<Zone> it = ZONES.iterator();
		while (it.hasNext()) {
			Zone zone = it.next();
			zone.ticksLeft--;
			if (zone.ticksLeft <= 0) {
				it.remove();
				continue;
			}
			Entity owner = zone.level.getEntity(zone.owner);
			for (int i = 0; i < 24; i++) {
				double a = i * (Math.PI * 2 / 24);
				zone.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, zone.center.x + Math.cos(a) * zone.radius, zone.center.y + 0.15, zone.center.z + Math.sin(a) * zone.radius, 1, 0, 0, 0, 0);
			}
			zone.level.sendParticles(ParticleTypes.WITCH, zone.center.x, zone.center.y + 0.5, zone.center.z, 4, zone.radius * 0.4, 0.3, zone.radius * 0.4, 0.0);
			if (zone.ticksLeft % 10 == 0) {
				AABB box = new AABB(zone.center.x - zone.radius, zone.center.y - 1.0, zone.center.z - zone.radius, zone.center.x + zone.radius, zone.center.y + 3.0, zone.center.z + zone.radius);
				for (LivingEntity target : zone.level.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive())) {
					double dx = target.getX() - zone.center.x;
					double dz = target.getZ() - zone.center.z;
					if (dx * dx + dz * dz <= zone.radius * zone.radius) {
						target.hurtServer(zone.level, zone.level.damageSources().magic(), zone.damage);
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- tick

	public static void tick(MinecraftServer server) {
		tickStars();
		tickShields(server);
		tickLifts();
		tickCombos();
		tickZones();
	}
}
