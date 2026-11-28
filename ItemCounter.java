package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

public class ItemCounter extends HudModule {
    private final Setting totem = bool("totem", "Totems", true);
    private final Setting crystal = bool("crystal", "End crystals", true);
    private final Setting pearl = bool("pearl", "Ender pearls", true);
    private final Setting gapple = bool("gapple", "Golden apples", true);
    private final Setting xp = bool("xp", "XP bottles", false);
    private final Setting arrow = bool("arrow", "Arrows", false);

    private final Item[] items = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE, Items.ARROW};
    private final ItemStack[] stacks = new ItemStack[6];

    public ItemCounter() {
        super("itemcounter", "Item Counter", "Counts key items in your inventory.", 10000, 240);
        enabled = true;
        w = 50;
        h = 20;
        for (int i = 0; i < items.length; i++) stacks[i] = new ItemStack(items[i]);
    }

    @Override
    public void draw(DrawContext c, float td) {
        Setting[] fl = {totem, crystal, pearl, gapple, xp, arrow};
        var inv = mc().player.getInventory();
        int[] cnt = new int[6];
        int rows = 0;
        for (int i = 0; i < 6; i++) {
            if (!fl[i].b) continue;
            cnt[i] = inv.count(items[i]);
            if (cnt[i] > 0) rows++;
        }
        if (rows == 0) return;
        w = 52;
        h = 6 + rows * 18;
        Modules.style.panel(c, x, y, w, h);
        int r = 0;
        for (int i = 0; i < 6; i++) {
            if (!fl[i].b || cnt[i] <= 0) continue;
            int ly = y + 4 + r * 18;
            c.drawItem(stacks[i], x + 5, ly);
            String s = "x" + cnt[i];
            Modules.style.text(c, s, x + 25, ly + 4, cnt[i] <= 2 ? 0xFFFF6B6B : 0xFFFFFFFF);
            r++;
        }
    }
}
