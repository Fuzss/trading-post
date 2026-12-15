package fuzs.tradingpost.common.client.gui.screens.inventory;

import fuzs.puzzleslib.common.api.client.util.v1.SearchRegistryHelper;
import fuzs.puzzleslib.common.api.network.v4.MessageSender;
import fuzs.tradingpost.common.TradingPost;
import fuzs.tradingpost.common.client.TradingPostClient;
import fuzs.tradingpost.common.network.client.ServerboundClearSlotsMessage;
import fuzs.tradingpost.common.world.inventory.TradingPostMenu;
import fuzs.tradingpost.common.world.item.trading.TradingPostOffers;
import fuzs.tradingpost.common.world.level.block.entity.TradingPostBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.searchtree.SearchTree;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.Locale;
import java.util.Objects;

public class TradingPostScreen extends MerchantScreen {
    public static final Identifier MAGNIFYING_GLASS_LOCATION = TradingPost.id("container/villager/magnifying_glass");
    private static final Identifier CREATIVE_INVENTORY_LOCATION = Identifier.withDefaultNamespace(
            "textures/gui/container/creative_inventory/tab_item_search.png");
    public static final Component MERCHANT_UNAVAILABLE_COMPONENT = Component.translatable("trading_post.trader_gone");

    private EditBox searchBox;
    private boolean ignoreTextInput;

    public TradingPostScreen(MerchantMenu container, Inventory playerInventory, Component title) {
        super(container, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.tradesChanged();
        this.searchBox = new EditBox(this.font,
                this.leftPos + 13,
                this.topPos + 6,
                80,
                9,
                TradingPostBlockEntity.CONTAINER_COMPONENT);
        this.searchBox.setMaxLength(50);
        this.searchBox.setBordered(false);
        this.searchBox.setTextColor(CommonColors.WHITE);
        this.addWidget(this.searchBox);
    }

    @Override
    protected void repositionElements() {
        super.repositionElements();
        this.searchBox.setPosition(this.leftPos + 13, this.topPos + 6);
    }

    @Override
    public void resize(int width, int height) {
        String inputValue = this.searchBox.getValue();
        super.resize(width, height);
        this.searchBox.setValue(inputValue);
        if (!this.searchBox.getValue().isEmpty()) {
            this.refreshSearchResults();
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics) {
        Component title = this.getDisplayTitle();
        guiGraphics.text(this.font,
                title,
                (49 + this.imageWidth / 2 - this.font.width(title) / 2),
                6,
                CommonColors.DARK_GRAY,
                false);
        guiGraphics.text(this.font,
                this.playerInventoryTitle,
                this.inventoryLabelX,
                this.inventoryLabelY,
                CommonColors.DARK_GRAY,
                false);
    }

    private Component getDisplayTitle() {
        Component title = this.getMenu().getTraders().getDisplayName();
        if (title != null) {
            int traderLevel = this.menu.getTraderLevel();
            if (traderLevel > 0 && traderLevel <= 5 && this.menu.showProgressBar()) {
                return Component.translatable("merchant.title", title, Component.translatable("merchant.level." + traderLevel));
            } else {
                return title;
            }
        } else {
            return this.title;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        super.extractBackground(guiGraphics);
        guiGraphics.blit(GuiPipeline.TEXTURED,
                CREATIVE_INVENTORY_LOCATION,
                this.leftPos + 11,
                this.topPos + 4,
                80.0F,
                4.0F,
                90,
                12,
                256,
                256);
        this.searchBox.extractRenderState(guiGraphics);
        guiGraphics.blitSprite(GuiPipeline.TEXTURED,
                MAGNIFYING_GLASS_LOCATION,
                this.leftPos,
                this.topPos + 4,
                16,
                16);
    }

    @Override
    public void tradesChanged() {
        double scrollAmount = 0.0;
        if (this.tradeArea != null) {
            scrollAmount = this.tradeArea.getScrollAmount();
            this.tradeArea.visitWidgets(this::removeWidget);
        }

        LinearLayout layout = LinearLayout.vertical();
        MerchantOffers menuOffers = this.getMenu().getOffers();

        for (int i = 0; i < menuOffers.size(); i++) {
            int index = i;
            layout.addChild(new TradingPostOfferButton(this, menuOffers.get(i), button -> this.selectTrade(index)));
        }

        this.tradeArea = this.createScrollableLayout(layout);
        this.tradeArea.setScrollAmount(scrollAmount);
        if (this.selectedOfferIndex >= menuOffers.size()) {
            this.selectedOfferIndex = 0;
        }
    }

    @Override
    public void selectTrade(int index) {
        this.selectedOfferIndex = index;
        this.hasSelectedTrade = true;
        MerchantOffers offers = this.getMenu().getOffers();
        this.getMenu().setSelectionHint(index);
        this.getMenu().getTraders().setActiveOffer(index >= 0 && index < offers.size() ? offers.get(index) : null);
        this.getMenu().tryMoveItems(index);
        // get real index when sending to server
        this.minecraft.getConnection()
                .send(new ServerboundSelectTradePacket(offers instanceof TradingPostOffers tradingPostOffers ?
                        tradingPostOffers.getOrigShopItem(index) : index));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleClick) {
        if (this.searchBox.mouseClicked(mouseButtonEvent, doubleClick)) {
            this.setFocused(this.searchBox);
            return true;
        } else {
            return super.mouseClicked(mouseButtonEvent, doubleClick);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        this.ignoreTextInput = false;
        if (!this.searchBox.isFocused()) {
            if (this.minecraft.options.keyChat.matches(keyEvent)) {
                this.ignoreTextInput = true;
                this.setFocused(this.searchBox);
                return true;
            } else {
                return super.keyPressed(keyEvent);
            }
        } else {
            String lastSearch = this.searchBox.getValue().trim();
            if (this.searchBox.keyPressed(keyEvent)) {
                if (!Objects.equals(this.searchBox.getValue().trim(), lastSearch)) {
                    this.refreshSearchResults();
                }

                return true;
            } else {
                return super.keyPressed(keyEvent);
            }
        }
    }

    @Override
    public boolean charTyped(CharacterEvent characterEvent) {
        if (this.ignoreTextInput) {
            return false;
        } else {
            String lastSearch = this.searchBox.getValue().trim();
            if (this.searchBox.charTyped(characterEvent)) {
                if (!Objects.equals(this.searchBox.getValue().trim(), lastSearch)) {
                    this.refreshSearchResults();
                }

                return true;
            } else {
                return false;
            }
        }
    }

    @Override
    public boolean keyReleased(KeyEvent keyEvent) {
        this.ignoreTextInput = false;
        return super.keyReleased(keyEvent);
    }

    public void refreshSearchResults() {
        this.refreshSearchResults(true);
    }

    public void refreshSearchResults(boolean resetSelection) {
        if (!(this.getMenu().getOffers() instanceof TradingPostOffers offers)) {
            return;
        }

        String query = this.searchBox.getValue().trim();
        if (query.isEmpty()) {
            offers.clearFilter();
        } else {
            SearchTree<MerchantOffer> searchTree = SearchRegistryHelper.getSearchTree(TradingPostClient.MERCHANT_OFFERS_SEARCH_TREE);
            offers.setFilter(searchTree.search(query.toLowerCase(Locale.ROOT)));
        }

        this.tradesChanged();
        if (resetSelection) {
            this.tradeArea.setScrollAmount(0.0);
            this.selectedOfferIndex = 0;
            this.hasSelectedTrade = false;
            this.getMenu().setSelectionHint(-1);
            this.getMenu().getTraders().setActiveOffer(null);
            this.getMenu().clearPaymentSlots();
            MessageSender.broadcast(new ServerboundClearSlotsMessage());
        }
    }

    @Override
    public TradingPostMenu getMenu() {
        return (TradingPostMenu) super.getMenu();
    }

    private static class TradingPostOfferButton extends MerchantScreen.TradeOfferButton {
        private final TradingPostScreen screen;
        private final MerchantOffer offer;

        TradingPostOfferButton(TradingPostScreen screen, MerchantOffer offer, Button.OnPress onPress) {
            screen.super(offer, onPress);
            this.screen = screen;
            this.offer = offer;
        }

        private boolean isOfferAvailable() {
            return this.screen.getMenu().getTraders().checkOffer(this.offer);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            boolean available = this.isOfferAvailable();
            this.active = available;
            this.extractDefaultSprite(graphics);
            this.extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
            ItemStack baseCostA = this.offer.getBaseCostA();
            ItemStack costA = this.offer.getCostA();
            ItemStack costB = this.offer.getCostB();
            ItemStack result = this.offer.getResult();
            int decorHeight = this.getY() + 1;
            int sellItem1X = this.getX() + 5;
            this.extractButtonArrows(graphics, decorHeight);
            if (!available) {
                graphics.fill(this.getX(),
                        this.getY(),
                        this.getX() + 88,
                        this.getY() + 20,
                        ARGB.color(0x30, CommonColors.RED));
                graphics.fill(this.getX(),
                        this.getY(),
                        this.getX() + 88,
                        this.getY() + 20,
                        ARGB.color(0x30, CommonColors.WHITE));
            }

            this.extractAndDecorateCostA(graphics, costA, baseCostA, sellItem1X, decorHeight);
            if (!costB.isEmpty()) {
                graphics.fakeItem(costB, this.getX() + 35, decorHeight);
                graphics.itemDecorations(this.screen.font, costB, this.getX() + 35, decorHeight);
            }

            graphics.fakeItem(result, this.getX() + 68, decorHeight);
            graphics.itemDecorations(this.screen.font, result, this.getX() + 68, decorHeight);
            this.extractTooltip(graphics);
        }

        @Override
        public void extractTooltip(GuiGraphicsExtractor graphics) {
            if (!this.isOfferAvailable()) {
                if (this.isHovered()) {
                    graphics.setTooltipForNextFrame(this.screen.font,
                            MERCHANT_UNAVAILABLE_COMPONENT,
                            graphics.mouseX(),
                            graphics.mouseY());
                }
            } else {
                super.extractTooltip(graphics);
            }
        }
    }
}
