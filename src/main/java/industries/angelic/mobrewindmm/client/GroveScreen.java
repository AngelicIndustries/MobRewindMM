package industries.angelic.mobrewindmm.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.mobrewindmm.common.savanna.GroveTrade;

public final class GroveScreen extends GuiContainer {

    private final GroveTrade deal;
    private final ResourceLocation background;
    private GuiButton confirm;

    public GroveScreen(GroveTrade deal) {
        super(deal);
        this.deal = deal;
        String key = deal.chief ? deal.refill ? "umvuthi_replenish" : "umvuthi_trade" : "umvuthana";
        background = new ResourceLocation("mobrewindmm", "textures/gui/container/" + key + ".png");
    }

    @Override
    public void initGui() {
        super.initGui();
        confirm = new GuiButton(
            0,
            guiLeft + 115,
            guiTop + 52,
            56,
            20,
            I18n.format(deal.refill ? "mobrewindmm.refill" : "mobrewindmm.confirm"));
        if (deal.chief) buttonList.add(confirm);
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b == confirm && deal.funded()) mc.playerController.sendEnchantPacket(deal.windowId, 0);
    }

    private boolean over(int x, int y, int left, int top) {
        return x >= left && x < left + 16 && y >= top && y < top + 16;
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (!deal.chief && button == 0 && over(x - guiLeft, y - guiTop, 133, 54)) {
            actionPerformed(confirm);
            return;
        }
        super.mouseClicked(x, y, button);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int x, int y) {
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(background);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        confirm.enabled = deal.funded();
        GuiInventory.func_147046_a(
            guiLeft + 33,
            guiTop + (deal.chief ? 57 : 68),
            deal.chief ? 10 : 22,
            guiLeft + 33 - x,
            guiTop + 21 - y,
            deal.trader);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = deal.trader.getCommandSenderName();
        fontRendererObj.drawString(title, 116 - fontRendererObj.getStringWidth(title) / 2, 6, 0x404040);
        fontRendererObj.drawString(I18n.format("container.inventory"), 8, 72, 0x404040);
        icon(deal.price, deal.chief ? 68 : 80, 24, mouseX, mouseY);
        icon(deal.reward, deal.refill ? 106 : 134, 24, mouseX, mouseY);
        if (!deal.chief && deal.funded()) icon(deal.reward, 133, 54, mouseX, mouseY);
    }

    private void icon(ItemStack stack, int x, int y, int mouseX, int mouseY) {
        if (stack == null) return;
        itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), stack, x, y);
        itemRender.renderItemOverlayIntoGUI(fontRendererObj, mc.getTextureManager(), stack, x, y);
        if (over(mouseX - guiLeft, mouseY - guiTop, x, y)) renderToolTip(stack, mouseX - guiLeft, mouseY - guiTop);
    }
}
