package com.reborn.thaumictinkerer.client;

import com.reborn.thaumictinkerer.handler.KamiArmor;
import com.reborn.thaumictinkerer.network.MessageArmorToggle;
import com.reborn.thaumictinkerer.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

/**
 * Armour keys: NUM1..NUM4 toggle the cowl, robe, leggings and boots individually;
 * U switches every worn piece on when none is on, and off otherwise (so a mixed
 * set is switched off first).
 */
@SideOnly(Side.CLIENT)
public class ClientKeyHandler {

    public static final KeyBinding[] PIECE_KEYS = {
            new KeyBinding("key.thaumictinkererreborn.num1", Keyboard.KEY_NUMPAD1,
                    "key.categories.thaumictinkererreborn"),
            new KeyBinding("key.thaumictinkererreborn.num2", Keyboard.KEY_NUMPAD2,
                    "key.categories.thaumictinkererreborn"),
            new KeyBinding("key.thaumictinkererreborn.num3", Keyboard.KEY_NUMPAD3,
                    "key.categories.thaumictinkererreborn"),
            new KeyBinding("key.thaumictinkererreborn.num4", Keyboard.KEY_NUMPAD4,
                    "key.categories.thaumictinkererreborn")
    };

    public static final KeyBinding TOGGLE_ALL = new KeyBinding(
            "key.thaumictinkererreborn.toggle_armor", Keyboard.KEY_U,
            "key.categories.thaumictinkererreborn");

    /** One key for every awakened tool: cycles the mode of whatever is held. */
    public static final KeyBinding TOOL_MODE = new KeyBinding(
            "key.thaumictinkererreborn.tool_mode", Keyboard.KEY_V,
            "key.categories.thaumictinkererreborn");

    /** XP Talisman absorption toggle (汇魔护身符开启/关闭). */
    public static final KeyBinding XP_TALISMAN = new KeyBinding(
            "key.thaumictinkererreborn.xp_talisman", Keyboard.KEY_M,
            "key.categories.thaumictinkererreborn");

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null || mc.currentScreen != null) {
            return;
        }
        for (int i = 0; i < PIECE_KEYS.length; i++) {
            if (PIECE_KEYS[i].isPressed()) {
                EntityEquipmentSlot slot = KamiArmor.slotFor(i);
                if (slot != null && !KamiArmor.piece(player, slot).isEmpty()) {
                    ModNetwork.INSTANCE.sendToServer(new MessageArmorToggle(i));
                }
                return;
            }
        }
        if (TOOL_MODE.isPressed()) {
            ModNetwork.INSTANCE.sendToServer(new com.reborn.thaumictinkerer.network.MessageToolMode());
            return;
        }
        if (XP_TALISMAN.isPressed()) {
            ModNetwork.INSTANCE.sendToServer(
                    new com.reborn.thaumictinkerer.network.MessageTalismanAction(
                            com.reborn.thaumictinkerer.network.MessageTalismanAction.OP_TOGGLE));
            return;
        }
        if (TOGGLE_ALL.isPressed() && wearingAwakened(player)) {
            ModNetwork.INSTANCE.sendToServer(new MessageArmorToggle(MessageArmorToggle.ALL));
            return;
        }
        // Recall focus: shift + use + digit key jumps to that bound slot.
        if (player.isSneaking() && mc.gameSettings.keyBindUseItem.isKeyDown()) {
            int key = Keyboard.getEventKey();
            int index = -1;
            if (key >= Keyboard.KEY_1 && key <= Keyboard.KEY_9) {
                index = key - Keyboard.KEY_1;
            } else if (key == Keyboard.KEY_0) {
                index = 9;
            } else if (key >= Keyboard.KEY_NUMPAD1 && key <= Keyboard.KEY_NUMPAD9) {
                index = key - Keyboard.KEY_NUMPAD1;
            } else if (key == Keyboard.KEY_NUMPAD0) {
                index = 9;
            }
            if (index >= 0) {
                com.reborn.thaumictinkerer.items.foci.ItemFocusRecall.teleportTo(player, index);
            }
        }
    }

    /** Client-only: empty hand + shift + right-click air while wearing the
     * XP Talisman pours its storage back into the player. */
    @SubscribeEvent
    public void onRightClickEmpty(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickEmpty event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null || !player.isSneaking()
                || !player.getHeldItemMainhand().isEmpty()) {
            return;
        }
        if (!com.reborn.thaumictinkerer.items.baubles.ItemBaubleReborn.findWorn(
                player, com.reborn.thaumictinkerer.items.baubles.ItemBaubleReborn.Kind.XP).isEmpty()) {
            ModNetwork.INSTANCE.sendToServer(
                    new com.reborn.thaumictinkerer.network.MessageTalismanAction(
                            com.reborn.thaumictinkerer.network.MessageTalismanAction.OP_EXTRACT));
        }
    }

    public static boolean wearingAwakened(EntityPlayer player) {
        for (EntityEquipmentSlot slot : KamiArmor.SLOTS) {
            if (!KamiArmor.piece(player, slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
