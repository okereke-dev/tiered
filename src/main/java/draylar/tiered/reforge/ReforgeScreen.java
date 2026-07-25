package draylar.tiered.reforge;

import java.util.*;

import draylar.tiered.Tiered;
import draylar.tiered.api.ModifierUtils;
import draylar.tiered.api.TieredItemTags;
import draylar.tiered.config.ConfigInit;
import draylar.tiered.network.TieredClientPacket;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.libz.api.Tab;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Repairable;

@Environment(EnvType.CLIENT)
public class ReforgeScreen extends AbstractContainerScreen<ReforgeScreenHandler> implements ContainerListener, Tab {

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("tiered", "textures/gui/reforging_screen.png");
    public ReforgeScreen.ReforgeButton reforgeButton;
    private ItemStack last;
    private List<Item> baseItems;

    public ReforgeScreen(ReforgeScreenHandler handler, Inventory playerInventory, Component title) {
        super(handler, playerInventory, title);
        this.titleLabelX = 60;
    }

    @Override
    protected void init() {
        super.init();
        ((ReforgeScreenHandler) this.menu).addSlotListener(this);

        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        this.reforgeButton = (ReforgeScreen.ReforgeButton) this.addRenderableWidget(new ReforgeScreen.ReforgeButton(i + 79, j + 56, (button) -> {
            if (button instanceof ReforgeScreen.ReforgeButton && !((ReforgeScreen.ReforgeButton) button).disabled)
                TieredClientPacket.writeC2SReforgePacket();
        }));
    }

    @Override
    public void removed() {
        super.removed();
        ((ReforgeScreenHandler) this.menu).removeSlotListener(this);
    }

    // render(GuiGraphics,...) -> extractRenderState(GuiGraphicsExtractor,...);
    // the hovered-slot tooltip that used to need an explicit renderTooltip(...)
    // call is now drawn automatically one layer up, by Screen's own final
    // extractRenderStateWithTooltipAndSubtitles wrapper - nothing to call here.
    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        if (this.isHovering(79, 56, 18, 18, (double) mouseX, (double) mouseY)) {
            ItemStack itemStack = this.getMenu().getSlot(1).getItem();
            if (itemStack == null || itemStack.isEmpty() || itemStack.is(TieredItemTags.MODIFIER_RESTRICTED)) {
                baseItems = Collections.emptyList();
            } else {
                if (itemStack != last) {
                    last = itemStack;
                    baseItems = new ArrayList<Item>();
                    List<Item> items = Tiered.REFORGE_DATA_LOADER.getReforgeBaseItems(itemStack.getItem());
                    if (!items.isEmpty()) {
                        baseItems.addAll(items);
                    } else {
                        // Tool tiers and armor materials no longer exist as
                        // separate concepts in 26.2 - both tools and armor now
                        // carry a generic Repairable component instead.
                        Repairable repairable = itemStack.get(DataComponents.REPAIRABLE);
                        if (repairable != null) {
                            for (Holder<Item> item : repairable.items()) {
                                baseItems.add(item.value());
                            }
                        } else {
                            for (Holder<Item> itemRegistryEntry : BuiltInRegistries.ITEM.getTagOrEmpty(TieredItemTags.REFORGE_BASE_ITEM)) {
                                baseItems.add(itemRegistryEntry.value());
                            }
                        }
                    }
                }
            }
            List<Component> tooltip = new ArrayList<Component>();
            if (!baseItems.isEmpty()) {
                ItemStack ingredient = this.getMenu().getSlot(0).getItem();
                if (ingredient != null && !ingredient.isEmpty() && baseItems.contains(ingredient.getItem())) {
                } else {
                    tooltip.add(Component.translatable("screen.tiered.reforge_ingredient"));
                    for (Item item : baseItems) {
                        tooltip.add(item.getName(item.getDefaultInstance()));
                    }
                }
            }
            if (itemStack.isDamageableItem() && itemStack.isDamaged()) {
                tooltip.add(Component.translatable("screen.tiered.reforge_damaged"));
            }
            if (!tooltip.isEmpty()) {
                context.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
            }
        }
        if (!ConfigInit.CONFIG.uniqueReforge && !this.getMenu().getSlot(1).getItem().isEmpty() && ModifierUtils.getAttributeId(this.getMenu().getSlot(1).getItem()) != null
                && ModifierUtils.getAttributeId(this.getMenu().getSlot(1).getItem()).getPath().contains("unique")) {
            // TEXTURE is a 256x256 atlas - blit's u/v args are normalized 0..1
            // texture coordinates (not raw pixel offsets like the old API).
            context.blit(TEXTURE, this.leftPos + 74, this.topPos + 29, this.leftPos + 74 + 28, this.topPos + 29 + 26, 0f, 28 / 256f, 166 / 256f, 192 / 256f);
        }
    }

    // renderBg(GuiGraphics, float, int, int) -> extractContents(GuiGraphicsExtractor, int, int, float)
    @Override
    public void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        context.blit(TEXTURE, i, j, i + this.imageWidth, j + this.imageHeight, 0f, this.imageWidth / 256f, 0f, this.imageHeight / 256f);
    }

    @Override
    public void dataChanged(AbstractContainerMenu handler, int property, int value) {
    }

    @Override
    public void slotChanged(AbstractContainerMenu handler, int slotId, ItemStack stack) {
    }

    @Override
    public Class<?> getParentScreenClass() {
        return AnvilScreen.class;
    }

    public class ReforgeButton extends Button {
        private boolean disabled;

        public ReforgeButton(int x, int y, Button.OnPress onPress) {
            super(x, y, 18, 18, CommonComponents.EMPTY, onPress, DEFAULT_NARRATION);
            this.disabled = true;
        }

        // renderWidget(GuiGraphics,...) -> extractContents(GuiGraphicsExtractor,...)
        // (AbstractButton's own abstract method - the RenderSystem blend/shader
        // calls that used to precede this draw are gone: the new pipeline-based
        // blit already encodes the correct blend/shader state per call.)
        @Override
        protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
            int j = 176;
            if (this.disabled) {
                j += this.width * 2;
            } else if (this.isHovered()) {
                j += this.width;
            }
            context.blit(TEXTURE, this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, j / 256f, (j + this.width) / 256f, 0f, this.height / 256f);
        }

        public void setDisabled(boolean disable) {
            this.disabled = disable;
        }

    }

}
