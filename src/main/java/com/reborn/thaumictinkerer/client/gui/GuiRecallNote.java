package com.reborn.thaumictinkerer.client.gui;

import com.reborn.thaumictinkerer.network.MessageRecallOps;
import com.reborn.thaumictinkerer.network.ModNetwork;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumHand;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/**
 * Note editor for one recorded Celestial destination. Confirms with Enter or
 * the button; an empty note clears it. The note is appended to the coordinate
 * line in the book ("主世界 0,1,1 我的基地").
 */
public class GuiRecallNote extends GuiScreen {

    private final GuiRecall.Mode mode;
    private final EnumHand hand;
    private final int index;
    private GuiTextField field;
    private GuiButton confirm;

    public GuiRecallNote(GuiRecall.Mode mode, EnumHand hand, int index) {
        this.mode = mode;
        this.hand = hand;
        this.index = index;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        field = new GuiTextField(0, fontRenderer, width / 2 - 100, height / 2 - 12, 200, 18);
        field.setFocused(true);
        field.setMaxStringLength(32);
        confirm = new GuiButton(0, width / 2 - 50, height / 2 + 16, 100, 20,
                I18n.format("ttgui.recall.noteConfirm"));
        this.buttonList.add(confirm);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format("ttgui.recall.noteTitle"),
                width / 2, height / 2 - 30, 0xFFFFFF);
        field.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        field.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(new GuiRecall(mode, hand));
            return;
        }
        field.textboxKeyTyped(typedChar, keyCode);
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            confirmNote();
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            confirmNote();
        }
    }

    private void confirmNote() {
        ModNetwork.INSTANCE.sendToServer(new MessageRecallOps(
                MessageRecallOps.OP_RENOTE, index, mode == GuiRecall.Mode.PEARL,
                field.getText().trim()));
        mc.displayGuiScreen(new GuiRecall(mode, hand));
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
