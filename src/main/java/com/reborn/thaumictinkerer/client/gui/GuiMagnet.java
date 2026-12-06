package com.reborn.thaumictinkerer.client.gui;

import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.client.ClientAreaHighlight;
import com.reborn.thaumictinkerer.container.ContainerMagnet;
import com.reborn.thaumictinkerer.network.MessageMagnetConfig;
import com.reborn.thaumictinkerer.network.ModNetwork;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Magnet tuning screen (both attractors). Corporeal magnet: nine item filter
 * slots, white/blacklist, a no-filtering toggle. Mob magnet: the 吸取全部
 * switch — when off, nine soul mould slots take over and every mould's NBT
 * acts as a white/blacklist entry. Both share the range steppers, the suction
 * stepper, the show/hide-range film toggle and the run toggle.
 *
 * <p>246x248 is taller than a standard container, so it extends
 * {@link GuiFittedContainer} and shrinks to fit short windows instead of being
 * centred off the top of the screen.
 */
@SideOnly(Side.CLIENT)
public class GuiMagnet extends GuiFittedContainer {

    /* vanilla palette, same as the osmotic enchanter screen */
    private static final int PANEL = 0xFFC6C6C6;
    private static final int BEVEL_LIGHT = 0xFFFFFFFF;
    private static final int BEVEL_DARK = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int SLOT_BG = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF373737;
    private static final int DARK = 0xFF404040;

    private static final int RIGHT_X = 124;

    private static final int BTN_BLACKLIST = 2;
    private static final int BTN_X_MINUS = 3;
    private static final int BTN_X_PLUS = 4;
    private static final int BTN_Y_MINUS = 5;
    private static final int BTN_Y_PLUS = 6;
    private static final int BTN_Z_MINUS = 7;
    private static final int BTN_Z_PLUS = 8;
    private static final int BTN_S_MINUS = 9;
    private static final int BTN_S_PLUS = 10;
    private static final int BTN_SHOW = 11;
    private static final int BTN_TOGGLE = 12;
    private static final int BTN_ALL = 15;
    private static final int BTN_NO_FILTER = 16;

    private final TileDevice magnet;
    private final BlockPos pos;
    private final boolean mobMagnet;

    /** Local edit state, sent wholesale after every change. */
    private int rangeX, rangeY, rangeZ, suction;
    private boolean blacklist;
    private boolean noItemFilter;
    /** Mob magnet: false while "attract all" is on (mould slots hidden). */
    private boolean slotMode;
    /** Kinetic magnet: the range film is currently visible. */
    private boolean areaShown;
    private GuiButton whitelistButton;
    private GuiButton showButton;

    public GuiMagnet(EntityPlayer player, TileDevice magnet) {
        super(new ContainerMagnet(player, magnet));
        this.magnet = magnet;
        this.pos = magnet.getPos();
        this.mobMagnet = magnet.getKind() == BlockDevice.Kind.MOB_MAGNET;
        this.xSize = 246;
        this.ySize = 248;
        rangeX = magnet.getRangeX();
        rangeY = magnet.getRangeY();
        rangeZ = magnet.getRangeZ();
        suction = magnet.getSuction();
        blacklist = magnet.isBlacklist();
        noItemFilter = magnet.isNoItemFilter();
        slotMode = mobMagnet && !magnet.isMobFilterAll();
        areaShown = ClientAreaHighlight.isShown(pos); // keep button in sync with the film
    }

    private AxisAlignedBB currentBox() {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.5D;
        double cz = pos.getZ() + 0.5D;
        return new AxisAlignedBB(
                cx - rangeX / 2.0D, cy - rangeY / 2.0D, cz - rangeZ / 2.0D,
                cx + rangeX / 2.0D, cy + rangeY / 2.0D, cz + rangeZ / 2.0D);
    }

    @Override
    public void initGui() {
        super.initGui();
        if (mobMagnet) {
            whitelistButton = new GuiButton(BTN_BLACKLIST, guiLeft + 8, guiTop + 88,
                    104, 16, modeLabel());
            whitelistButton.visible = slotMode;
            buttonList.add(whitelistButton);
            buttonList.add(new GuiButton(BTN_ALL, guiLeft + 8, guiTop + 146, 104, 16, ""));
        } else {
            whitelistButton = new GuiButton(BTN_BLACKLIST, guiLeft + 8, guiTop + 88,
                    104, 16, modeLabel());
            whitelistButton.visible = !noItemFilter;
            buttonList.add(whitelistButton);
            buttonList.add(new GuiButton(BTN_NO_FILTER, guiLeft + 8, guiTop + 108,
                    104, 16, filterToggleLabel()));
        }
        // range steppers: X / Y / Z rows, then suction
        int[] ids = {BTN_X_MINUS, BTN_X_PLUS, BTN_Y_MINUS, BTN_Y_PLUS,
                BTN_Z_MINUS, BTN_Z_PLUS, BTN_S_MINUS, BTN_S_PLUS};
        for (int row = 0; row < ids.length / 2; row++) {
            boolean suctionRow = ids[row * 2] == BTN_S_MINUS;
            int y = guiTop + 30 + row * 20 + (suctionRow ? 12 : 0);
            buttonList.add(new GuiButton(ids[row * 2], guiLeft + RIGHT_X + 26, y, 22, 16, "-"));
            buttonList.add(new GuiButton(ids[row * 2 + 1], guiLeft + RIGHT_X + 66, y, 22, 16, "+"));
        }
        showButton = new GuiButton(BTN_SHOW, guiLeft + RIGHT_X, guiTop + 124, 114, 16,
                I18n.format(areaShown ? "ttmisc.magnet.hideRange" : "ttmisc.magnet.showArea"));
        buttonList.add(showButton);
        buttonList.add(new GuiButton(BTN_TOGGLE, guiLeft + RIGHT_X, guiTop + 144, 114, 16,
                ""));
    }

    private String modeLabel() {
        return I18n.format(blacklist ? "ttmisc.magnet.blacklist" : "ttmisc.magnet.whitelist");
    }

    private String filterToggleLabel() {
        return I18n.format(noItemFilter ? "ttmisc.magnet.filterOff" : "ttmisc.magnet.filterOn");
    }

    private void sendConfig() {
        ModNetwork.INSTANCE.sendToServer(new MessageMagnetConfig(
                pos, rangeX, rangeY, rangeZ, suction, 0, blacklist, noItemFilter,
                java.util.Collections.emptySet(), java.util.Collections.emptySet()));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case BTN_BLACKLIST:
                blacklist = !blacklist;
                button.displayString = modeLabel();
                break;
            case BTN_ALL:
                // switch between "attract everything" and the soul mould filter
                slotMode = !slotMode;
                if (!slotMode) {
                    blacklist = false;
                }
                ModNetwork.INSTANCE.sendToServer(new MessageMagnetConfig(pos,
                        MessageMagnetConfig.OP_MOB_ALL));
                if (whitelistButton != null) {
                    whitelistButton.visible = slotMode;
                }
                return;
            case BTN_NO_FILTER:
                noItemFilter = !noItemFilter;
                button.displayString = filterToggleLabel();
                if (whitelistButton != null) {
                    whitelistButton.visible = !noItemFilter;
                }
                break;
            case BTN_X_MINUS:
                rangeX = Math.max(1, rangeX - 1);
                break;
            case BTN_X_PLUS:
                rangeX = Math.min(TileDevice.MAGNET_RANGE_MAX, rangeX + 1);
                break;
            case BTN_Y_MINUS:
                rangeY = Math.max(1, rangeY - 1);
                break;
            case BTN_Y_PLUS:
                rangeY = Math.min(TileDevice.MAGNET_RANGE_MAX, rangeY + 1);
                break;
            case BTN_Z_MINUS:
                rangeZ = Math.max(1, rangeZ - 1);
                break;
            case BTN_Z_PLUS:
                rangeZ = Math.min(TileDevice.MAGNET_RANGE_MAX, rangeZ + 1);
                break;
            case BTN_S_MINUS:
                suction = Math.max(1, suction - 1);
                break;
            case BTN_S_PLUS:
                suction = Math.min(TileDevice.SUCTION_MAX, suction + 1);
                break;
            case BTN_SHOW:
                // toggle: the film stays until "hide range" is pressed again
                areaShown = !areaShown;
                showButton.displayString = I18n.format(areaShown
                        ? "ttmisc.magnet.hideRange" : "ttmisc.magnet.showArea");
                if (areaShown) {
                    ClientAreaHighlight.show(pos, currentBox());
                } else {
                    ClientAreaHighlight.hide(pos);
                }
                return;
            case BTN_TOGGLE:
                ModNetwork.INSTANCE.sendToServer(new MessageMagnetConfig(
                        pos, MessageMagnetConfig.OP_TOGGLE));
                return;
            default:
                return;
        }
        if (areaShown) {
            ClientAreaHighlight.show(pos, currentBox()); // film follows the steppers
        }
        sendConfig();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Refresh the captions first, then let the fitted base class do the
        // single (possibly downscaled) draw pass.
        updateCaptions();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** Keeps the dynamic button labels in sync with the local edit state. */
    private void updateCaptions() {
        for (GuiButton button : buttonList) {
            if (button.id == BTN_BLACKLIST) {
                button.displayString = modeLabel();
            } else if (button.id == BTN_ALL) {
                button.displayString = I18n.format("ttmisc.magnet.all",
                        I18n.format(slotMode
                                ? "ttmisc.magnet.off" : "ttmisc.magnet.on"));
            } else if (button.id == BTN_NO_FILTER) {
                button.displayString = filterToggleLabel();
            } else if (button.id == BTN_TOGGLE) {
                button.displayString = I18n.format(magnet.isActive()
                        ? "ttmisc.magnet.attract" : "ttmisc.magnet.repel");
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        panel(guiLeft, guiTop, xSize, ySize);
        if (mobMagnet) {
            if (slotMode) {
                for (int i = 0; i < ContainerMagnet.FILTER_COUNT; i++) {
                    int sx = guiLeft + 12 + (i % 3) * 18;
                    int sy = guiTop + 28 + (i / 3) * 18;
                    well(sx, sy);
                }
            } else {
                // 吸取全部：开 hides the mould slots entirely
                drawRect(guiLeft + 10, guiTop + 26, guiLeft + 67, guiTop + 83, PANEL);
                drawRect(guiLeft + 11, guiTop + 27, guiLeft + 66, guiTop + 82, PANEL);
            }
        } else {
            if (!noItemFilter) {
                for (int i = 0; i < ContainerMagnet.FILTER_COUNT; i++) {
                    int sx = guiLeft + 12 + (i % 3) * 18;
                    int sy = guiTop + 28 + (i / 3) * 18;
                    well(sx, sy);
                }
            } else {
                // the filter slots and their contents are hidden entirely
                drawRect(guiLeft + 10, guiTop + 26, guiLeft + 67, guiTop + 83, PANEL);
                drawRect(guiLeft + 11, guiTop + 27, guiLeft + 66, guiTop + 82, PANEL);
            }
        }
        // player inventory + hotbar wells
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                well(guiLeft + 42 + col * 18, guiTop + 166 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            well(guiLeft + 42 + col * 18, guiTop + 224);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format(
                "tile.thaumictinkererreborn." + magnet.getKind().id + ".name"), 8, 8, DARK);

        if (mobMagnet) {
            if (slotMode) {
                fontRenderer.drawString(I18n.format("ttmisc.magnet.mould"), 12, 19, DARK);
                fontRenderer.drawString(I18n.format("ttmisc.magnet.mouldHint"),
                        12, 108, 0xFF707070);
            }
        } else {
            fontRenderer.drawString(I18n.format("ttmisc.magnet.itemFilter"), 12, 19, DARK);
            if (!noItemFilter) {
                fontRenderer.drawString(I18n.format("ttmisc.magnet.itemHint"),
                        12, 130, 0xFF707070);
            }
        }

        // right column labels and values
        fontRenderer.drawString(I18n.format("ttmisc.magnet.range"), RIGHT_X, 20, DARK);
        String[] axes = {"X", "Y", "Z"};
        int[] vals = {rangeX, rangeY, rangeZ};
        for (int i = 0; i < 3; i++) {
            int y = 30 + i * 20;
            fontRenderer.drawString(axes[i], RIGHT_X + 2, y + 4, DARK);
            String value = String.valueOf(vals[i]);
            fontRenderer.drawString(value, RIGHT_X + 57 - fontRenderer.getStringWidth(value) / 2,
                    y + 4, DARK);
        }
        fontRenderer.drawString(I18n.format("ttmisc.magnet.suction"), RIGHT_X, 92, DARK);
        fontRenderer.drawString(String.valueOf(suction),
                RIGHT_X + 57 - fontRenderer.getStringWidth(String.valueOf(suction)) / 2,
                106, DARK);
    }

    private void panel(int x, int y, int w, int h) {
        drawRect(x - 1, y - 1, x + w + 1, y + h + 1, OUTLINE);
        drawRect(x, y, x + w, y + h, PANEL);
        drawRect(x, y, x + w, y + 1, BEVEL_LIGHT);
        drawRect(x, y + h - 1, x + w, y + h, BEVEL_DARK);
        drawRect(x, y, x + 1, y + h, BEVEL_LIGHT);
        drawRect(x + w - 1, y, x + w, y + h, BEVEL_DARK);
    }

    private void well(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, SLOT_INNER);
        drawRect(x, y, x + 16, y + 16, SLOT_BG);
        drawRect(x, y, x + 16, y + 1, SLOT_INNER);
        drawRect(x, y, x + 1, y + 16, SLOT_INNER);
        drawRect(x, y + 15, x + 16, y + 16, BEVEL_LIGHT);
        drawRect(x + 15, y, x + 16, y + 16, BEVEL_LIGHT);
    }
}
