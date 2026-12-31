package live.irisyle.roleplaytools.registry;

import dev.architectury.registry.registries.DeferredRegister;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Central registration hub for all game objects added by Jemma's Roleplay Tools.
 *
 * <p>Uses Architectury's {@link DeferredRegister} so items, blocks, and creative tabs register
 * cleanly on both Fabric and NeoForge without duplicating loader-specific registration code.
 */
public final class ModRegistries {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(RoleplayToolsConstants.MOD_ID, Registries.BLOCK);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(RoleplayToolsConstants.MOD_ID, Registries.ITEM);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(RoleplayToolsConstants.MOD_ID, Registries.CREATIVE_MODE_TAB);

    private ModRegistries() {
        // Utility class
    }

    /**
     * Registers all deferred registries with the active mod loader. Must be called once during
     * common mod initialization.
     */
    public static void registerAll() {
        BLOCKS.register();
        ITEMS.register();
        CREATIVE_TABS.register();
    }
}
