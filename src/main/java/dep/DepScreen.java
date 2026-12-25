package dep;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DepScreen extends Screen {
    private static final int COLS = 9, ROWS = 4, CELL = 20, PER_PAGE = COLS * ROWS;

    private final List<Item> all = new ArrayList<>();
    private List<Item> filtered = new ArrayList<>();
    private final List<ButtonWidget> cells = new ArrayList<>();

    private TextFieldWidget search;
    private String query = "";
    private int page = 0;

    private Item prize = null;
    private int prizeCount = 1;
    private int stakeCount = 1;

    private int left, gridTop;

    public DepScreen() {
        super(Text.literal("Деп"));
        Registries.ITEM.stream()
                .filter(i -> i != Items.AIR && !DepValues.isBanned(i))
                .sorted(Comparator.comparing(i -> Registries.ITEM.getId(i).getPath()))
                .forEach(all::add);
        applyFilter();
    }

    private void applyFilter() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        filtered = new ArrayList<>();
        for (Item i : all) {
            if (q.isEmpty()
                    || Registries.ITEM.getId(i).getPath().contains(q)
                    || i.getName().getString().toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(i);
            }
        }
        int maxPage = Math.max(0, (filtered.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
    }

    private int maxPage() {
        return Math.max(0, (filtered.size() - 1) / PER_PAGE);
    }

    @Override
    protected void init() {
        cells.clear();
        left = width / 2 - COLS * CELL / 2;
        gridTop = 40;
        int right = left + COLS * CELL;

        search = new TextFieldWidget(textRenderer, left, 16, COLS * CELL, 18, Text.literal("Поиск"));
        search.setText(query);
        search.setPlaceholder(Text.literal("Поиск предмета..."));
        search.setChangedListener(s -> {
            query = s;
            page = 0;
            applyFilter();
            refreshCells();
        });
        addDrawableChild(search);

        for (int i = 0; i < PER_PAGE; i++) {
            final int slot = i;
            int x = left + (i % COLS) * CELL;
            int y = gridTop + (i / COLS) * CELL;
            ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> {
                int idx = page * PER_PAGE + slot;
                if (idx < filtered.size()) {
                    prize = filtered.get(idx);
                    prizeCount = Math.min(prizeCount, prize.getMaxCount());
                }
            }).dimensions(x, y, CELL, CELL).build();
            cells.add(b);
            addDrawableChild(b);
        }

        int pageY = gridTop + ROWS * CELL + 4;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            if (page > 0) { page--; refreshCells(); }
        }).dimensions(left, pageY, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            if (page < maxPage()) { page++; refreshCells(); }
        }).dimensions(right - 20, pageY, 20, 20).build());

        int prizeY = pageY + 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            prizeCount = Math.max(1, prizeCount - step());
        }).dimensions(right - 42, prizeY, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            int max = prize == null ? 64 : prize.getMaxCount();
            prizeCount = Math.min(max, prizeCount + step());
        }).dimensions(right - 20, prizeY, 20, 20).build());

        int stakeY = prizeY + 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            stakeCount = Math.max(1, stakeCount - step());
        }).dimensions(right - 42, stakeY, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            stakeCount = Math.min(handStack().getCount(), stakeCount + step());
        }).dimensions(right - 20, stakeY, 20, 20).build());

        int spinY = stakeY + 42;
        addDrawableChild(ButtonWidget.builder(Text.literal("Крутить!"), b -> spin())
                .dimensions(width / 2 - 50, spinY, 100, 20).build());

        refreshCells();
    }

    private static int step() {
        return Screen.hasShiftDown() ? 8 : 1;
    }

    private ItemStack handStack() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandStack();
    }

    private void refreshCells() {
        for (int i = 0; i < cells.size(); i++) {
            ButtonWidget b = cells.get(i);
            int idx = page * PER_PAGE + i;
            if (idx < filtered.size()) {
                b.visible = true;
                b.setTooltip(Tooltip.of(filtered.get(idx).getName()));
            } else {
                b.visible = false;
                b.setTooltip(null);
            }
        }
    }

    private void spin() {
        ItemStack hand = handStack();
        if (prize == null || hand.isEmpty()) return;
        int sc = Math.max(1, Math.min(stakeCount, hand.getCount()));
        ClientPlayNetworking.send(new SpinC2S(Registries.ITEM.getId(prize), prizeCount, sc));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // иконки предметов и подсветка выбранного
        for (int i = 0; i < cells.size(); i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= filtered.size()) continue;
            ButtonWidget b = cells.get(i);
            Item item = filtered.get(idx);
            if (item == prize) {
                ctx.fill(b.getX(), b.getY(), b.getX() + CELL, b.getY() + CELL, 0x6600FF00);
            }
            ctx.drawItem(new ItemStack(item), b.getX() + 2, b.getY() + 2);
        }

        int right = left + COLS * CELL;
        int pageY = gridTop + ROWS * CELL + 4;
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Стр. " + (page + 1) + " / " + (maxPage() + 1) + "  (найдено: " + filtered.size() + ")"),
                width / 2, pageY + 6, 0xFFAAAAAA);

        int prizeY = pageY + 28;
        if (prize != null) {
            ctx.drawItem(new ItemStack(prize), left, prizeY + 2);
            ctx.drawTextWithShadow(textRenderer,
                    Text.literal("Приз: ").append(prize.getName()).append(" x" + prizeCount),
                    left + 22, prizeY + 6, 0xFFFFFF55);
        } else {
            ctx.drawTextWithShadow(textRenderer, Text.literal("Выбери приз из списка"), left, prizeY + 6, 0xFFFF5555);
        }

        int stakeY = prizeY + 24;
        ItemStack hand = handStack();
        int sc = hand.isEmpty() ? 0 : Math.max(1, Math.min(stakeCount, hand.getCount()));
        if (!hand.isEmpty()) {
            ctx.drawItem(hand, left, stakeY + 2);
            ctx.drawTextWithShadow(textRenderer,
                    Text.literal("Ставка: ").append(hand.getName()).append(" x" + sc),
                    left + 22, stakeY + 6, 0xFF55FF55);
        } else {
            ctx.drawTextWithShadow(textRenderer, Text.literal("Возьми в руку предмет для ставки"),
                    left, stakeY + 6, 0xFFFF5555);
        }

        if (prize != null && !hand.isEmpty()) {
            double c = DepValues.chance(hand.getItem(), sc, prize, prizeCount);
            int color = c >= 0.5 ? 0xFF55FF55 : (c >= 0.2 ? 0xFFFFFF55 : 0xFFFF5555);
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.literal(String.format("Шанс выигрыша: %.1f%%", c * 100)),
                    width / 2, stakeY + 28, color);
        }

        ctx.drawTextWithShadow(textRenderer, Text.literal("Shift = шаг 8"), right - 62, 4, 0xFF777777);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
