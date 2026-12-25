package dep;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Rarity;

import java.util.Map;
import java.util.Set;

/** Ценность предметов и формула шанса. Всё настраивается тут. */
public final class DepValues {
    private DepValues() {}

    /** Максимальный и минимальный шанс, а также "комиссия казино". */
    public static final double MAX_CHANCE = 0.95;
    public static final double MIN_CHANCE = 0.01;
    public static final double HOUSE_FACTOR = 0.90;

    /** Предметы, которые нельзя выиграть (креатив-only и ломающие игру). */
    private static final Set<String> BANNED = Set.of(
            "command_block", "chain_command_block", "repeating_command_block", "command_block_minecart",
            "barrier", "light", "structure_block", "structure_void", "jigsaw", "debug_stick",
            "knowledge_book", "bedrock", "spawner", "trial_spawner", "vault", "end_portal_frame",
            "reinforced_deepslate", "petrified_oak_slab", "test_block", "test_instance_block",
            "written_book", "player_head"
    );

    /** Ценность за 1 штуку (в условных "очках"). Что не указано — считается по редкости. */
    private static final Map<String, Integer> OVERRIDES = Map.ofEntries(
            Map.entry("coal", 1), Map.entry("charcoal", 1), Map.entry("redstone", 1),
            Map.entry("copper_ingot", 1), Map.entry("lapis_lazuli", 2), Map.entry("quartz", 2),
            Map.entry("obsidian", 3), Map.entry("iron_ingot", 4), Map.entry("ender_pearl", 6),
            Map.entry("blaze_rod", 5), Map.entry("gold_ingot", 8), Map.entry("emerald", 12),
            Map.entry("diamond", 40), Map.entry("golden_apple", 40), Map.entry("shulker_shell", 40),
            Map.entry("echo_shard", 40), Map.entry("netherite_scrap", 60), Map.entry("ancient_debris", 80),
            Map.entry("iron_block", 36), Map.entry("gold_block", 72), Map.entry("emerald_block", 108),
            Map.entry("diamond_block", 360), Map.entry("netherite_ingot", 250),
            Map.entry("netherite_block", 2250), Map.entry("heart_of_the_sea", 200),
            Map.entry("trident", 250), Map.entry("totem_of_undying", 300), Map.entry("nether_star", 400),
            Map.entry("enchanted_golden_apple", 450), Map.entry("elytra", 500), Map.entry("beacon", 600),
            Map.entry("dragon_egg", 1500), Map.entry("dragon_head", 300), Map.entry("wither_skeleton_skull", 80)
    );

    public static boolean isBanned(Item item) {
        if (item == Items.AIR) return true;
        String path = Registries.ITEM.getId(item).getPath();
        return BANNED.contains(path) || path.endsWith("_spawn_egg");
    }

    public static int unitValue(Item item) {
        String path = Registries.ITEM.getId(item).getPath();
        Integer o = OVERRIDES.get(path);
        if (o != null) return o;
        if (path.endsWith("_nugget")) return 1;
        if (path.startsWith("netherite_")) return 250;
        if (path.startsWith("diamond_")) return 60;
        if (path.startsWith("golden_")) return 12;
        if (path.startsWith("iron_")) return 10;
        Rarity r = item.getDefaultStack().getRarity();
        return switch (r) {
            case COMMON -> 1;
            case UNCOMMON -> 6;
            case RARE -> 25;
            case EPIC -> 100;
        };
    }

    /** Шанс выигрыша: чем дороже приз относительно ставки — тем он ниже. */
    public static double chance(Item stakeItem, int stakeCount, Item prizeItem, int prizeCount) {
        double stake = (double) unitValue(stakeItem) * stakeCount;
        double prize = (double) unitValue(prizeItem) * prizeCount;
        if (prize <= 0) return MAX_CHANCE;
        double c = HOUSE_FACTOR * stake / prize;
        return Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, c));
    }
}
