// Immortal & Godly - a Minecraft mod by PurpletasticMan
package com.immortalmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ModBlocks {
	/** Base for blocks you can walk through that hurt whatever touches them (see ModEvents). */
	public static class ContactBlock extends Block {
		public final float damage;
		/** Slowness level applied while touching (-1 = none). */
		public final int slowness;

		public ContactBlock(BlockBehaviour.Properties properties, float damage, int slowness) {
			super(properties);
			this.damage = damage;
			this.slowness = slowness;
		}

		@Override
		protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return Shapes.empty(); // phasable: you can walk straight through it
		}
	}

	/**
	 * A sword standing in the ground (or sticking out of a wall or ceiling). You can walk through it,
	 * but you are slowed right down and take damage while you touch it.
	 * It points away from the face you click when you place it.
	 */
	public static class SwordBlock extends ContactBlock {
		public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
		private static final VoxelShape UP_DOWN = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);
		private static final VoxelShape NORTH_SOUTH = Block.box(5.0, 5.0, 0.0, 11.0, 11.0, 16.0);
		private static final VoxelShape EAST_WEST = Block.box(0.0, 5.0, 5.0, 16.0, 11.0, 11.0);

		public SwordBlock(BlockBehaviour.Properties properties, float damage) {
			super(properties, damage, 5);
			this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return this.defaultBlockState().setValue(FACING, context.getClickedFace());
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return switch (state.getValue(FACING).getAxis()) {
				case Y -> UP_DOWN;
				case Z -> NORTH_SOUTH;
				case X -> EAST_WEST;
			};
		}
	}

	/** A flat plate of spikes on the floor. Walk through it and it hurts. */
	public static class SpikeTrapBlock extends ContactBlock {
		private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 9.0, 16.0);

		public SpikeTrapBlock(BlockBehaviour.Properties properties, float damage) {
			super(properties, damage, -1);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}
	}

	// standing sword blocks (vanilla swords only): damage per hit, stronger each tier
	public static final Block WOODEN_SWORD_BLOCK = sword("wooden_sword_block", 2.0F);
	public static final Block STONE_SWORD_BLOCK = sword("stone_sword_block", 3.0F);
	public static final Block IRON_SWORD_BLOCK = sword("iron_sword_block", 4.0F);
	public static final Block GOLDEN_SWORD_BLOCK = sword("golden_sword_block", 3.0F);
	public static final Block DIAMOND_SWORD_BLOCK = sword("diamond_sword_block", 6.0F);
	public static final Block NETHERITE_SWORD_BLOCK = sword("netherite_sword_block", 8.0F);

	public static final Block SPIKE_TRAP = spikeTrap("spike_trap", 5.0F);

	// animated blocks, one per tier
	public static final Block GALAXY_BLOCK = registerSet("galaxy_block", 5);
	public static final Block VOID_BLOCK = registerSet("void_block", 6);
	public static final Block IMMORTAL_BLOCK = registerSet("immortal_block", 9);
	public static final Block GODLY_BLOCK = registerSet("godly_block", 15);

	// ores found in the End's outer islands
	public static final Block GALAXY_ORE = registerOre("galaxy_ore", 3);
	public static final Block VOID_ORE = registerOre("void_ore", 4);
	public static final Block IMMORTAL_ORE = registerOre("immortal_ore", 5);
	public static final Block GODLY_ORE = registerOre("godly_ore", 9);

	private ModBlocks() {
	}

	private static Block sword(String name, float damage) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ImmortalMod.id(name));
		Block block = new SwordBlock(BlockBehaviour.Properties.of().strength(4.0F, 8.0F).sound(SoundType.METAL).noOcclusion().setId(key), damage);
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	private static Block spikeTrap(String name, float damage) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ImmortalMod.id(name));
		Block block = new SpikeTrapBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().setId(key), damage);
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	private static Block registerSet(String name, int light) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ImmortalMod.id(name));
		Block block = new Block(BlockBehaviour.Properties.of().strength(5.0F, 12.0F).sound(SoundType.METAL).lightLevel(state -> light).setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	private static Block registerOre(String name, int light) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ImmortalMod.id(name));
		Block block = new Block(BlockBehaviour.Properties.of().strength(6.0F, 9.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().lightLevel(state -> light).setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	public static void init() {
	}
}
