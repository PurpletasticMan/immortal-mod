// Immortal & Godly - a Minecraft mod by PurpletasticMan
package com.immortalmod;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Two creative tabs:
 *  - "Galaxy, Void, Immortal & Godly": every tier item, tier blocks and ores, and the wand, shield and orb
 *  - "Special Purple Items": everything else (golden food, sword blocks, spike trap, bedrock pickaxe, hearts, the hero chestplate, ...)
 * New items go into the right tab automatically. Rename the tabs in the language file (itemGroup.immortal.*).
 */
public final class ModTab {
	public static final ResourceKey<CreativeModeTab> TIERS = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ImmortalMod.id("tiers"));
	public static final ResourceKey<CreativeModeTab> EXTRAS = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ImmortalMod.id("extras"));

	private ModTab() {
	}

	private static boolean isTierItem(Item item) {
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();
		boolean tierName = path.startsWith("galaxy_") || path.startsWith("void_") || path.startsWith("immortal_") || path.startsWith("godly_");
		boolean magic = path.equals("starfall_wand") || path.equals("celestial_shield") || path.equals("gravity_orb");
		return tierName || magic;
	}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TIERS, FabricCreativeModeTab.builder()
				.icon(() -> new ItemStack(ModItems.GODLY_SWORD))
				.title(Component.translatable("itemGroup.immortal.tiers"))
				.build());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, EXTRAS, FabricCreativeModeTab.builder()
				.icon(() -> new ItemStack(ModItems.STARFALL_WAND))
				.title(Component.translatable("itemGroup.immortal.extras"))
				.build());
		CreativeModeTabEvents.modifyOutputEvent(TIERS).register(entries -> {
			for (Item item : ModItems.ALL) {
				if (isTierItem(item)) {
					entries.accept(item);
				}
			}
		});
		CreativeModeTabEvents.modifyOutputEvent(EXTRAS).register(entries -> {
			for (Item item : ModItems.ALL) {
				if (!isTierItem(item)) {
					entries.accept(item);
				}
			}
		});
	}
}
