package com.reborn.thaumictinkerer.client.gui;

import com.reborn.thaumictinkerer.container.ContainerOsmoticEnchanter;
import com.reborn.thaumictinkerer.enchant.EnchantCosts;
import com.reborn.thaumictinkerer.network.MessageEnchanterAction;
import com.reborn.thaumictinkerer.network.MessageEnchanterState;
import com.reborn.thaumictinkerer.network.ModNetwork;
import com.reborn.thaumictinkerer.tiles.TileEnchanter;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Osmotic Enchanter screen drawn in the plain vanilla container style: grey
 * panels, bevelled slots, the standard player inventory and hotbar below, and
 * the enchantment picker / vis bills in the upper half.
 */
@SideOnly(Side.CLIENT)
public class GuiOsmoticEnchanter extends GuiContainer {

    private static final int ROWS = 8;
    private static final int LIST_X = 104;
    private static final int LIST_Y = 22;
    private static final int ROW_H = 12;
    private static final int CHOSEN_X = 220;
    private static final int CHOSEN_Y = 22;
    private static final int CHOSEN_H = 17;
    private static final int CHOSEN_ROWS = 6;

    /* vanilla palette */
    private static final int PANEL = 0xFFC6C6C6;
    private static final int BEVEL_LIGHT = 0xFFFFFFFF;
    private static final int BEVEL_DARK = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int SLOT_BG = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF373737;
    private static final int LABEL = 0xFF404040;
    private static final int TEXT = 0xFF303030;
    private static final int FADED = 0xFF707070;

    private static MessageEnchanterState state;

    private final BlockPos gatePos;
    private final TileEnchanter tile;
    private int page;
    /** The chosen column pages separately (up to 16 enchantments). */
    private int chosenPage;

    public GuiOsmoticEnchanter(EntityPlayer player, TileEnchanter tile) {
        super(new ContainerOsmoticEnchanter(player, tile));
        this.tile = tile;
        this.gatePos = tile.getPos();
        if (state != null && !gatePos.equals(state.getPos())) {
            state = null;
        }
        this.xSize = 316;
        this.ySize = 266;
    }

    public static void accept(MessageEnchanterState message) {
        state = message;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.currentScreen instanceof GuiOsmoticEnchanter) {
            ((GuiOsmoticEnchanter) mc.currentScreen).rebuild();
        }
    }

    /**
     * The screen is larger than a standard container (316x266), so on small
     * displays or coarse GUI scales it ran off the screen. The whole screen is
     * drawn in a virtual resolution that always fits, then scaled down.
     */
    private float fitScale = 1.0F;

    @Override
    public void setWorldAndResolution(net.minecraft.client.Minecraft mc, int width, int height) {
        net.minecraft.client.gui.ScaledResolution real = new net.minecraft.client.gui.ScaledResolution(mc);
        float sx = real.getScaledWidth() / (float) xSize;
        float sy = real.getScaledHeight() / (float) ySize;
        fitScale = Math.max(0.45F, Math.min(1.0F, Math.min(sx, sy) / 1.08F));
        super.setWorldAndResolution(mc,
                (int) (real.getScaledWidth() / fitScale),
                (int) (real.getScaledHeight() / fitScale));
    }

    @Override
    public void initGui() {
        super.initGui();
        rebuild();
        send(MessageEnchanterAction.SYNC, 0, 0);
    }

    private void rebuild() {
        int size = available().size();
        int pages = Math.max(1, (size + ROWS - 1) / ROWS);
        if (page >= pages) {
            page = pages - 1;
        }
        if (chosenPage >= chosenPages()) {
            chosenPage = chosenPages() - 1;
        }
        buttonList.clear();
        boolean working = state != null && state.isWorking();
        GuiButton start = new GuiButton(0, guiLeft + 10, guiTop + 92, 80, 20,
                I18n.format("ttmisc.enchanter.start"));
        start.enabled = !working;
        buttonList.add(start);
        GuiButton cancel = new GuiButton(1, guiLeft + 10, guiTop + 114, 80, 20,
                I18n.format("ttmisc.enchanter.stop"));
        cancel.enabled = working;
        buttonList.add(cancel);
        GuiButton prev = new GuiButton(2, guiLeft + LIST_X + 2, guiTop + 124, 18, 12, "<");
        prev.enabled = page > 0;
        buttonList.add(prev);
        GuiButton next = new GuiButton(3, guiLeft + LIST_X + 92, guiTop + 124, 18, 12, ">");
        next.enabled = (page + 1) * ROWS < available().size();
        buttonList.add(next);
        // chosen-column pager
        GuiButton cprev = new GuiButton(4, guiLeft + CHOSEN_X + 3, guiTop + 124, 18, 12, "<");
        cprev.enabled = chosenPage > 0;
        buttonList.add(cprev);
        GuiButton cnext = new GuiButton(5, guiLeft + CHOSEN_X + 65, guiTop + 124, 18, 12, ">");
        cnext.enabled = (chosenPage + 1) * CHOSEN_ROWS < chosenCount();
        buttonList.add(cnext);
    }

    private int chosenCount() {
        return state == null ? 0 : Math.min(state.getIds().length, TileEnchanter.MAX_CHOSEN);
    }

    private int chosenPages() {
        return Math.max(1, (chosenCount() + CHOSEN_ROWS - 1) / CHOSEN_ROWS);
    }

    private void send(int action, int a, int b) {
        ModNetwork.INSTANCE.sendToServer(new MessageEnchanterAction(gatePos, action, a, b));
    }

    private ItemStack item() {
        return inventorySlots.getSlot(TileEnchanter.SLOT_ITEM).getStack();
    }

    private List<Integer> chosen() {
        List<Integer> out = new ArrayList<>();
        if (state != null) {
            for (int id : state.getIds()) {
                out.add(id);
            }
        }
        return out;
    }

    private List<Enchantment> available() {
        return EnchantCosts.available(item(), chosen());
    }

    /** Localised enchantment name (modded names included). */
    private static String nameOf(Enchantment enchantment) {
        String key = enchantment.getName();
        String translated = I18n.format(key);
        return (translated == null || translated.isEmpty() || translated.equals(key))
                ? key : translated;
    }

    /** Localised aspect name via our own keys, then Thaumcraft's, then the tag. */
    private static String aspectName(Aspect aspect) {
        String key = "tt.aspect." + aspect.getTag();
        String translated = I18n.format(key);
        if (translated != null && !translated.isEmpty() && !translated.equals(key)) {
            return translated;
        }
        for (String candidate : new String[]{"tc.aspect." + aspect.getTag(),
                "aspect." + aspect.getTag()}) {
            translated = I18n.format(candidate);
            if (translated != null && !translated.isEmpty() && !translated.equals(candidate)) {
                return translated;
            }
        }
        return aspect.getName();
    }

    /* ------------------------------------------------------------------ buttons */

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 0:
                send(MessageEnchanterAction.START, 0, 0);
                break;
            case 1:
                send(MessageEnchanterAction.CANCEL, 0, 0);
                break;
            case 2:
                if (page > 0) {
                    page--;
                    rebuild();
                }
                break;
            case 3:
                if ((page + 1) * ROWS < available().size()) {
                    page++;
                    rebuild();
                }
                break;
            case 4:
                if (chosenPage > 0) {
                    chosenPage--;
                    rebuild();
                }
                break;
            case 5:
                if ((chosenPage + 1) * CHOSEN_ROWS < chosenCount()) {
                    chosenPage++;
                    rebuild();
                }
                break;
            default:
                break;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop;
        if (mouseButton > 1) {
            return;
        }
        // Right-clicking a chosen row removes it (absolute index across pages).
        if (mouseButton == 1 && x >= CHOSEN_X && x <= CHOSEN_X + 86 && y >= CHOSEN_Y) {
            int row = (y - CHOSEN_Y) / CHOSEN_H;
            int index = chosenPage * CHOSEN_ROWS + row;
            if (state != null && index >= 0 && index < state.getIds().length) {
                send(MessageEnchanterAction.REMOVE, index, 0);
            }
        }
        if (mouseButton != 0) {
            return;
        }
        // Enchantment list rows.
        if (x >= LIST_X + 2 && x <= LIST_X + 110 && y >= LIST_Y && y < LIST_Y + ROWS * ROW_H) {
            int row = (y - LIST_Y) / ROW_H;
            List<Enchantment> list = available();
            int index = page * ROWS + row;
            if (index >= 0 && index < list.size()) {
                send(MessageEnchanterAction.ADD, Enchantment.getEnchantmentID(list.get(index)), 0);
            }
            return;
        }
        // Selection rows: level down / up / remove (absolute index across pages).
        if (x >= CHOSEN_X && x <= CHOSEN_X + 86 && y >= CHOSEN_Y
                && y < CHOSEN_Y + CHOSEN_ROWS * CHOSEN_H) {
            int row = (y - CHOSEN_Y) / CHOSEN_H;
            int index = chosenPage * CHOSEN_ROWS + row;
            if (state == null || index >= state.getIds().length) {
                return;
            }
            if (x >= CHOSEN_X + 64 && x < CHOSEN_X + 75) {
                send(MessageEnchanterAction.LEVEL, index, -1);
            } else if (x >= CHOSEN_X + 76 && x <= CHOSEN_X + 87) {
                send(MessageEnchanterAction.LEVEL, index, 1);
            }
        }
    }

    /** Mouse wheel pages the list under the cursor. */
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = org.lwjgl.input.Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mx = org.lwjgl.input.Mouse.getEventX() * this.width / this.mc.displayWidth;
        int my = this.height - org.lwjgl.input.Mouse.getEventY() * this.height
                / this.mc.displayHeight - 1;
        int x = mx - guiLeft;
        int y = my - guiTop;
        boolean up = wheel > 0;
        if (x >= LIST_X && x <= LIST_X + 110 && y >= LIST_Y && y <= LIST_Y + ROWS * ROW_H) {
            if (up && page > 0) {
                page--;
                rebuild();
            } else if (!up && (page + 1) * ROWS < available().size()) {
                page++;
                rebuild();
            }
        } else if (x >= CHOSEN_X && x <= CHOSEN_X + 86 && y >= CHOSEN_Y
                && y <= CHOSEN_Y + CHOSEN_ROWS * CHOSEN_H) {
            if (up && chosenPage > 0) {
                chosenPage--;
                rebuild();
            } else if (!up && (chosenPage + 1) * CHOSEN_ROWS < chosenCount()) {
                chosenPage++;
                rebuild();
            }
        }
    }

    /* ------------------------------------------------------------------ drawing */

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int left = guiLeft;
        int top = guiTop;

        // one grey panel with the classic vanilla bevel, like every container
        panel(left, top, xSize, ySize);

        // slot wells: item, wand, and the whole player inventory + hotbar
        well(left + 24, top + 24);
        well(left + 24, top + 58);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                well(left + 8 + col * 18, top + 180 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            well(left + 8 + col * 18, top + 240);
        }
    }

    /** The classic grey container panel: black outline, light/dark bevels. */
    private void panel(int x, int y, int w, int h) {
        drawRect(x - 1, y - 1, x + w + 1, y + h + 1, OUTLINE);
        drawRect(x, y, x + w, y + h, PANEL);
        drawRect(x, y, x + w, y + 1, BEVEL_LIGHT);
        drawRect(x, y + h - 1, x + w, y + h, BEVEL_DARK);
        drawRect(x, y, x + 1, y + h, BEVEL_LIGHT);
        drawRect(x + w - 1, y, x + w, y + h, BEVEL_DARK);
    }

    /** A vanilla-style 18x18 slot well with the sunken bevel. */
    private void well(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, SLOT_INNER);
        drawRect(x, y, x + 16, y + 16, SLOT_BG);
        drawRect(x, y, x + 16, y + 1, SLOT_INNER);
        drawRect(x, y, x + 1, y + 16, SLOT_INNER);
        drawRect(x, y + 15, x + 16, y + 16, BEVEL_LIGHT);
        drawRect(x + 15, y, x + 16, y + 16, BEVEL_LIGHT);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("ttmisc.enchanter.title"), 8, 6, LABEL);
        fontRenderer.drawString(I18n.format("ttmisc.enchanter.item"), 44, 26, FADED);
        fontRenderer.drawString(I18n.format("ttmisc.enchanter.wand"), 44, 60, FADED);

        // available enchantments
        List<Enchantment> list = available();
        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            if (index >= list.size()) {
                break;
            }
            Enchantment enchantment = list.get(index);
            int y = LIST_Y + row * ROW_H;
            drawRect(LIST_X + 2, y, LIST_X + 110, y + ROW_H - 1, 0xFFD8D0C0);
            fontRenderer.drawString(trim(nameOf(enchantment), 104), LIST_X + 4, y + 2, TEXT);
        }
        if (list.isEmpty()) {
            fontRenderer.drawString(I18n.format("ttmisc.enchanter.noEnchants"), LIST_X + 6,
                    LIST_Y + 6, FADED);
        }

        // chosen list (paged)
        if (state != null) {
            int count = chosenCount();
            int startRow = chosenPage * CHOSEN_ROWS;
            int shown = Math.min(CHOSEN_ROWS, count - startRow);
            for (int row = 0; row < shown; row++) {
                int index = startRow + row;
                Enchantment enchantment = Enchantment.getEnchantmentByID(state.getIds()[index]);
                if (enchantment == null) {
                    continue;
                }
                int y = CHOSEN_Y + row * CHOSEN_H;
                fontRenderer.drawString(trim(nameOf(enchantment), 44), CHOSEN_X + 3, y + 2, TEXT);
                String level = I18n.format("enchantment.level." + state.getLevels()[index]);
                fontRenderer.drawString(level, CHOSEN_X + 50, y + 2, 0xFF8B3000);
                button(CHOSEN_X + 64, y + 4, "-", 0);
                button(CHOSEN_X + 76, y + 4, "+", 0);
            }
            if (count == 0) {
                fontRenderer.drawString(I18n.format("ttmisc.enchanter.empty"), CHOSEN_X + 4,
                        CHOSEN_Y + 4, FADED);
            }
        }

        // aspect bill
        for (int i = 0; i < 6; i++) {
            Aspect aspect = EnchantCosts.PRIMALS[i];
            int col = i % 3;
            int row = i / 3;
            int bx = 104 + col * 68;
            int by = 140 + row * 20;
            int total = state == null ? 0 : state.getTotal()[i];
            int current = state == null ? 0 : state.getCurrent()[i];
            fontRenderer.drawString(aspectName(aspect), bx, by, LABEL);
            drawRect(bx, by + 10, bx + 62, by + 14, 0xFF8B8B8B);
            if (total > 0) {
                int filled = Math.min(62, (int) (62L * current / total));
                drawRect(bx, by + 10, bx + filled, by + 14, 0xFF000000 | (aspect.getColor() & 0xFFFFFF));
            }
            if (total > 0) {
                String label = current + "/" + total + "vis";
                fontRenderer.drawString(label, bx + 62 - fontRenderer.getStringWidth(label),
                        by + 1, LABEL);
            }
        }

        drawStatus();
        fontRenderer.drawString(I18n.format("container.inventory"), 8, ySize - 96 + 2, LABEL);
    }

    private void drawStatus() {
        int x = 10;
        int y = 142;
        int width = 86;
        List<String> lines = new ArrayList<>();
        int colour = LABEL;
        if (state == null) {
            lines.add(I18n.format("ttmisc.enchanter.syncing"));
        } else if (!state.isPillarsOk()) {
            colour = 0xFFA02020;
            lines.addAll(wrap(I18n.format("ttmisc.enchanter.pillars"), width));
        } else if (state.isWorking()) {
            colour = 0xFF208020;
            lines.addAll(wrap(I18n.format("ttmisc.enchanter.running"), width));
        } else if (item().isEmpty()) {
            lines.addAll(wrap(I18n.format("ttmisc.enchanter.needItem"), width));
        } else if (item().isItemEnchanted()) {
            lines.addAll(wrap(I18n.format("ttmisc.enchanter.alreadyEnchanted"), width));
        } else if (state.getIds().length == 0) {
            lines.addAll(wrap(I18n.format("ttmisc.enchanter.needEnchant"), width));
        } else {
            colour = 0xFF208020;
            lines.addAll(wrap(I18n.format("ttmisc.enchanter.ready"), width));
        }
        for (int i = 0; i < lines.size() && i < 2; i++) {
            fontRenderer.drawString(lines.get(i), x, y + i * 10, colour);
        }
    }

    private void button(int x, int y, String label, int colour) {
        drawRect(x, y, x + 11, y + 11, SLOT_BG);
        drawRect(x + 1, y + 1, x + 10, y + 10, PANEL);
        fontRenderer.drawString(label, x + (11 - fontRenderer.getStringWidth(label)) / 2, y + 1,
                colour == 0 ? 0xFF8B3000 : colour);
    }

    private String trim(String text, int width) {
        if (fontRenderer.getStringWidth(text) <= width) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (fontRenderer.getStringWidth(out.toString() + c + "...") > width) {
                break;
            }
            out.append(c);
        }
        return out + "...";
    }

    /** Greedy wrap that works per character, so Chinese text breaks as well. */
    private List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (fontRenderer.getStringWidth(line.toString() + c) > width && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder();
            }
            line.append(c);
        }
        if (line.length() > 0) {
            out.add(line.toString());
        }
        return out;
    }

    /* ------------------------------------------------------------------ tooltips */

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // drawScreen receives real-resolution mouse coordinates (the game loop
        // computes them from the actual ScaledResolution), so convert by hand
        // and draw everything inside the fit scale.
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.scale(fitScale, fitScale, 1.0F);
        float vx = mouseX / fitScale;
        float vy = mouseY / fitScale;
        super.drawScreen((int) vx, (int) vy, partialTicks);
        // Forge 1.12.2 GuiContainer.drawScreen never renders slot tooltips on
        // its own (each concrete GUI calls renderHoveredToolTip itself).
        renderHoveredToolTip((int) vx, (int) vy);
        int x = (int) vx - guiLeft;
        int y = (int) vy - guiTop;
        if (x >= LIST_X + 2 && x <= LIST_X + 110 && y >= LIST_Y && y < LIST_Y + ROWS * ROW_H) {
            int row = (y - LIST_Y) / ROW_H;
            List<Enchantment> list = available();
            int index = page * ROWS + row;
            if (index >= 0 && index < list.size()) {
                gameEnchantTooltip(list.get(index), (int) vx, (int) vy);
            }
        }
        for (int i = 0; i < 6; i++) {
            int col = i % 3;
            int row = i / 3;
            int bx = 104 + col * 68;
            int by = 140 + row * 20;
            if (x >= bx && x <= bx + 62 && y >= by && y <= by + 14
                    && state != null && state.getTotal()[i] > 0) {
                List<String> lines = new ArrayList<>();
                lines.add(aspectName(EnchantCosts.PRIMALS[i]));
                lines.add(TextFormatting.GRAY + "" + state.getCurrent()[i] + " / "
                        + state.getTotal()[i]);
                drawHoveringText(lines, (int) vx, (int) vy);
            }
        }
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void gameEnchantTooltip(Enchantment enchantment, int mouseX, int mouseY) {
        List<String> lines = new ArrayList<>();
        lines.add(TextFormatting.GOLD + nameOf(enchantment));
        if (enchantment.getMaxLevel() > 1) {
            lines.add(TextFormatting.GRAY + I18n.format("ttmisc.enchanter.levels",
                    EnchantCosts.minLevel(enchantment), EnchantCosts.maxLevel(enchantment)));
        }
        for (int level = EnchantCosts.minLevel(enchantment);
             level <= EnchantCosts.maxLevel(enchantment); level++) {
            StringBuilder cost = new StringBuilder();
            Aspect[] aspects = EnchantCosts.PRIMALS;
            thaumcraft.api.aspects.AspectList price = EnchantCosts.cost(enchantment, level);
            for (Aspect aspect : aspects) {
                int amount = price.getAmount(aspect);
                if (amount > 0) {
                    if (cost.length() > 0) {
                        cost.append(TextFormatting.GRAY).append(", ");
                    }
                    cost.append(aspectName(aspect)).append(' ').append(amount);
                }
            }
            lines.add(TextFormatting.AQUA + "Lv" + level + " " + TextFormatting.RESET
                    + TextFormatting.WHITE + cost);
        }
        lines.add(TextFormatting.DARK_GRAY + I18n.format("ttmisc.enchanter.clickAdd"));
        drawHoveringText(lines, mouseX, mouseY);
    }
}
