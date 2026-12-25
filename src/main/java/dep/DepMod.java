package dep;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

public class DepMod implements ModInitializer {
    public static final String MOD_ID = "dep";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(SpinC2S.ID, SpinC2S.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SpinC2S.ID,
                (payload, context) -> handleSpin(context.player(), payload));
    }

    private static void handleSpin(ServerPlayerEntity player, SpinC2S p) {
        Item prize = Registries.ITEM.get(p.prize());
        if (prize == Items.AIR || DepValues.isBanned(prize)) {
            player.sendMessage(Text.literal("Этот приз недоступен.").formatted(Formatting.RED), false);
            return;
        }

        ItemStack hand = player.getMainHandStack();
        if (hand.isEmpty()) {
            player.sendMessage(Text.literal("Возьми в руку предмет для ставки.").formatted(Formatting.RED), false);
            return;
        }

        int prizeCount = MathHelper.clamp(p.prizeCount(), 1, prize.getMaxCount());
        int stakeCount = MathHelper.clamp(p.stakeCount(), 1, hand.getCount());

        double chance = DepValues.chance(hand.getItem(), stakeCount, prize, prizeCount);
        Text stakeName = hand.getName();
        Text prizeName = prize.getName();

        // Ставка списывается в любом случае.
        hand.decrement(stakeCount);

        if (player.getRandom().nextDouble() < chance) {
            player.getInventory().offerOrDrop(new ItemStack(prize, prizeCount));
            player.sendMessage(Text.literal("🎉 Выигрыш! ").formatted(Formatting.GREEN)
                    .append(Text.literal(prizeCount + "x ").formatted(Formatting.YELLOW))
                    .append(prizeName)
                    .append(Text.literal(String.format(" (шанс был %.1f%%)", chance * 100)).formatted(Formatting.GRAY)), false);
        } else {
            player.sendMessage(Text.literal("Проигрыш. ").formatted(Formatting.RED)
                    .append(Text.literal("Потеряно " + stakeCount + "x ").formatted(Formatting.GRAY))
                    .append(stakeName)
                    .append(Text.literal(String.format(" (шанс был %.1f%%)", chance * 100)).formatted(Formatting.GRAY)), false);
        }
    }
}
