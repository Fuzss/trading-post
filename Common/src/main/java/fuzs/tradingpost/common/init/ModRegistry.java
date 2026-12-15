package fuzs.tradingpost.common.init;

import fuzs.puzzleslib.common.api.init.v4.registrar.RegistryManager;
import fuzs.tradingpost.common.TradingPost;
import fuzs.tradingpost.common.world.inventory.TradingPostMenu;
import fuzs.tradingpost.common.world.level.block.TradingPostBlock;
import fuzs.tradingpost.common.world.level.block.entity.TradingPostBlockEntity;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public class ModRegistry {
    static final RegistryManager REGISTRIES = RegistryManager.from(TradingPost.MOD_ID);
    public static final Holder.Reference<Block> TRADING_POST_BLOCK = REGISTRIES.registerBlock("trading_post",
            TradingPostBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(BlockSoundSets.WOOD)
                    .ignitedByLava());
    public static final Holder.Reference<Item> TRADING_POST_ITEM = REGISTRIES.registerBlockItem(TRADING_POST_BLOCK,
            () -> new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final Holder.Reference<BlockEntityType<TradingPostBlockEntity>> TRADING_POST_BLOCK_ENTITY_TYPE = REGISTRIES.registerBlockEntityType(
            "trading_post",
            TradingPostBlockEntity::new,
            TRADING_POST_BLOCK);
    public static final Holder.Reference<MenuType<TradingPostMenu>> TRADING_POST_MENU_TYPE = REGISTRIES.registerMenuType(
            "trading_post",
            TradingPostMenu::new);

    public static void bootstrap() {
        // NO-OP
    }
}
