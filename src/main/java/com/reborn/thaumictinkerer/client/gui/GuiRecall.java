package com.reborn.thaumictinkerer.client.gui;

import com.reborn.thaumictinkerer.items.ItemSkyPearl;
import com.reborn.thaumictinkerer.network.MessageRecallOps;
import com.reborn.thaumictinkerer.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DimensionType;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.io.IOException;

/**
 * Destination bookkeeping screen, shared by the Celestial Recall focus and the
 * Celestial Pearl. Left: up to ten recorded gates; left-click a row to select
 * it (highlighted with a gradient border). Right: teleport / delete / to-top /
 * up / down / to-bottom buttons; every button is greyed out while nothing is
 * selected.
 */
public class GuiRecall extends GuiScreen {

    public enum Mode { FOCUS, PEARL }

    private static final int ROW = 22;
    private static final int BUTTONS = 7;

    public final Mode mode;
    private final EnumHand hand;

    private int selected = -1;
    private final GuiButton[] buttons = new GuiButton[BUTTONS];

    public GuiRecall() {
        this(Mode.FOCUS, EnumHand.MAIN_HAND);
    }

    public GuiRecall(Mode mode, EnumHand hand) {
        this.mode = mode;
        this.hand = hand;
    }

    @Override
    public void initGui() {
        String[] keys = {"ttgui.recall.tp", "ttgui.recall.del", "ttgui.recall.top",
                "ttgui.recall.up", "ttgui.recall.down", "ttgui.recall.bottom",
                "ttgui.recall.note"};
        for (int i = 0; i < BUTTONS; i++) {
            buttons[i] = new GuiButton(i, width - 108, 24 + i * 24, 100, 20,
                    I18n.format(keys[i]));
            this.buttonList.add(buttons[i]);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        String title = I18n.format(mode == Mode.PEARL
                ? "ttgui.recall.pearlTitle" : "ttgui.recall.title");
        drawCenteredString(fontRenderer, title, (width - 120) / 2, 8, 0xFFFFFF);
        drawString(fontRenderer, I18n.format("ttgui.recall.hint"), 10, height - 14, 0x999999);

        NBTTagList slots = readSlots();
        if (selected >= slots.tagCount()) {
            selected = -1;
        }
        for (int row = 0; row < ItemSkyPearl.MAX_GATES; row++) {
            int y = 24 + row * ROW;
            String label;
            if (row < slots.tagCount()) {
                NBTTagCompound tag = slots.getCompoundTagAt(row);
                int dim = tag.getInteger("Dim");
                int bx = tag.hasKey("GX") ? tag.getInteger("GX")
                        : MathHelper.floor(tag.getDouble("X"));
                int by = tag.hasKey("GY") ? tag.getInteger("GY")
                        : MathHelper.floor(tag.getDouble("Y")) - 1;
                int bz = tag.hasKey("GZ") ? tag.getInteger("GZ")
                        : MathHelper.floor(tag.getDouble("Z"));
                String note = tag.hasKey("Note") ? tag.getString("Note") : "";
                label = String.format("%d. %s %d,%d,%d%s", row + 1, dimName(dim),
                        bx, by, bz, note.isEmpty() ? "" : " " + note);
            } else {
                label = String.format("%d. --", row + 1);
            }
            if (row == selected) {
                // Gradient border around the selected row.
                int x0 = 8;
                int x1 = width - 120;
                int y0 = y - 3;
                int y1 = y + 14;
                drawGradientRect(x0, y0, x1, y1, 0x507FD9FF, 0x107FD9FF);
                drawGradientRect(x0, y0, x1, y0 + 1, 0xE07FD9FF, 0x607FD9FF);
                drawGradientRect(x0, y1 - 1, x1, y1, 0x607FD9FF, 0xE07FD9FF);
                drawGradientRect(x0, y0, x0 + 1, y1, 0xE07FD9FF, 0x607FD9FF);
                drawGradientRect(x1 - 1, y0, x1, y1, 0x607FD9FF, 0xE07FD9FF);
            }
            drawString(fontRenderer, label, 12, y, row == selected ? 0xFFFFFF : 0xE0E0E0);
        }

        for (GuiButton button : buttons) {
            button.enabled = selected >= 0 && selected < slots.tagCount();
        }

        // A pearl that used up its charges is gone; close the book.
        if (mode == Mode.PEARL && pearlStack().isEmpty()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        NBTTagList slots = readSlots();
        if (mouseButton == 0) {
            for (int row = 0; row < slots.tagCount(); row++) {
                int y = 24 + row * ROW;
                if (mouseX >= 8 && mouseX < width - 120 && mouseY >= y - 3 && mouseY < y + 14) {
                    selected = row;
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (selected < 0) {
            return;
        }
        if (button.id == 6) {
            mc.displayGuiScreen(new GuiRecallNote(mode, hand, selected));
            return;
        }
        byte op;
        switch (button.id) {
            case 0:
                op = MessageRecallOps.OP_TELEPORT;
                break;
            case 1:
                op = MessageRecallOps.OP_DELETE;
                break;
            case 2:
                op = MessageRecallOps.OP_TOP;
                break;
            case 3:
                op = MessageRecallOps.OP_UP;
                break;
            case 4:
                op = MessageRecallOps.OP_DOWN;
                break;
            default:
                op = MessageRecallOps.OP_BOTTOM;
                break;
        }
        ModNetwork.INSTANCE.sendToServer(new MessageRecallOps(op, selected, mode == Mode.PEARL));
        if (op == MessageRecallOps.OP_DELETE) {
            selected = -1;
        }
    }

    /** Localized dimension names; unknown dimensions fall back to the provider. */
    public static String dimName(int dim) {
        String key;
        if (dim == 0) {
            key = "ttgui.dim.overworld";
        } else if (dim == -1) {
            key = "ttgui.dim.nether";
        } else if (dim == 1) {
            key = "ttgui.dim.end";
        } else {
            try {
                return DimensionType.getById(dim).getName();
            } catch (IllegalArgumentException e) {
                return "#" + dim;
            }
        }
        return I18n.format(key);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1 || mc.gameSettings.keyBindInventory.isActiveAndMatches(keyCode)) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private ItemStack pearlStack() {
        if (mode != Mode.PEARL) {
            return ItemStack.EMPTY;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack held = mc.player.getHeldItem(hand);
        if (!held.isEmpty() && held.getItem() instanceof ItemSkyPearl) {
            return held;
        }
        return ItemStack.EMPTY;
    }

    private NBTTagList readSlots() {
        if (mode == Mode.PEARL) {
            ItemStack pearl = pearlStack();
            if (!pearl.isEmpty()) {
                NBTTagList out = new NBTTagList();
                for (NBTTagCompound gate : ItemSkyPearl.gates(pearl)) {
                    out.appendTag(gate);
                }
                return out;
            }
            return new NBTTagList();
        }
        ItemStack wand = Minecraft.getMinecraft().player.getHeldItemMainhand();
        if (!wand.isEmpty() && wand.getItem() instanceof ItemWandCasting) {
            ItemStack focus = ((ItemWandCasting) wand.getItem()).getFocusItem(wand);
            if (!focus.isEmpty() && focus.hasTagCompound()) {
                return focus.getTagCompound().getTagList("RecallSlots", 10);
            }
        }
        return new NBTTagList();
    }
}
