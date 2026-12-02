package com.reborn.thaumictinkerer.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Matching engine behind the creative-inventory search (see
 * {@code MixinGuiContainerCreative}). Vanilla only matches the localized
 * display name; this adds:
 * <ul>
 * <li><b>Chinese</b> -- display name contains the query (as vanilla does);</li>
 * <li><b>English</b> -- this mod's en_us lang entries and the registry name;</li>
 * <li><b>Pinyin</b> -- full pinyin ("lingbao") and initials ("lb") of the
 * Chinese name, driven by {@code assets/thaumictinkererreborn/lang/pinyin.json}
 * which gen_lang.py generates from the zh translations.</li>
 * </ul>
 */
@SideOnly(Side.CLIENT)
public final class CreativeSearch {

    /** Char -> pinyin syllable, loaded once from the generated JSON. */
    private static Map<String, String> PINYIN = null;
    /** Registry name path -> English item name, from our own en_us.lang. */
    private static Map<String, String> ENGLISH = null;
    /** Display name -> (full pinyin, initials); computed lazily, cached. */
    private static final Map<String, String[]> PINYIN_CACHE = new HashMap<>();

    private CreativeSearch() {
    }

    /**
     * Replacement for vanilla's {@code ISearchTree.search} inside
     * {@code GuiContainerCreative.updateCreativeSearch}. The query arrives
     * already lower-cased by vanilla.
     */
    public static List<ItemStack> filter(String query) {
        String q = query.trim();
        String qNoSpace = q.replace(" ", "");
        List<ItemStack> out = new ArrayList<>();
        if (qNoSpace.isEmpty()) {
            return out;
        }
        ensureLoaded();
        for (Item item : Item.REGISTRY) {
            if (item == null || item.getCreativeTab() == null) {
                continue;
            }
            NonNullList<ItemStack> items = NonNullList.create();
            item.getSubItems(CreativeTabs.SEARCH, items);
            for (ItemStack stack : items) {
                if (matches(stack, item, q, qNoSpace)) {
                    out.add(stack);
                }
            }
        }
        out.sort(Comparator.comparing(s -> s.getDisplayName().toLowerCase(Locale.ROOT)));
        return out;
    }

    private static boolean matches(ItemStack stack, Item item, String q, String qNoSpace) {
        String name = stack.getDisplayName().toLowerCase(Locale.ROOT);
        if (name.contains(q)) {
            return true;                                    // Chinese (and any localized name)
        }
        ResourceLocation id = item.getRegistryName();
        if (id != null && id.getPath().contains(qNoSpace)) {
            return true;                                    // registry name
        }
        String en = ENGLISH.get(id == null ? "" : id.getPath());
        if (en != null && en.toLowerCase(Locale.ROOT).contains(qNoSpace)) {
            return true;                                    // English name of our items
        }
        String[] py = pinyinOf(name);
        return py[0].contains(qNoSpace) || py[1].contains(qNoSpace);   // pinyin / initials
    }

    /** Returns {full pinyin concat, initials concat} for a display name (cached). */
    private static String[] pinyinOf(String name) {
        String[] cached = PINYIN_CACHE.get(name);
        if (cached != null) {
            return cached;
        }
        StringBuilder full = new StringBuilder();
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            String py = PINYIN.get(name.substring(i, i + 1));
            if (py != null) {
                full.append(py);
                initials.append(py.charAt(0));
            }
        }
        String[] result = {full.toString(), initials.toString()};
        if (PINYIN_CACHE.size() > 4096) {
            PINYIN_CACHE.clear();
        }
        PINYIN_CACHE.put(name, result);
        return result;
    }

    private static void ensureLoaded() {
        if (PINYIN != null) {
            return;
        }
        PINYIN = new HashMap<>();
        ENGLISH = new HashMap<>();
        Gson gson = new Gson();
        try (InputStream in = CreativeSearch.class.getResourceAsStream(
                "/assets/thaumictinkererreborn/lang/pinyin.json")) {
            if (in != null) {
                PINYIN = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                        new TypeToken<Map<String, String>>() { }.getType());
            }
        } catch (Exception ignored) {
            PINYIN = new HashMap<>();
        }
        // English names for this mod's items, straight from the packed en_us.lang.
        try (InputStream in = CreativeSearch.class.getResourceAsStream(
                "/assets/thaumictinkererreborn/lang/en_us.lang")) {
            if (in != null) {
                StringBuilder sb = new StringBuilder();
                byte[] buffer = new byte[4096];
                int read;
                while ((read = in.read(buffer)) >= 0) {
                    sb.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
                }
                for (String line : sb.toString().split("\n")) {
                    int eq = line.indexOf('=');
                    if (eq <= 0) {
                        continue;
                    }
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();
                    // item.<registry path>.name
                    if (key.startsWith("item.") && key.endsWith(".name") && !value.isEmpty()) {
                        ENGLISH.put(key.substring(5, key.length() - 5), value);
                    }
                }
            }
        } catch (Exception ignored) {
            ENGLISH = new HashMap<>();
        }
    }
}
