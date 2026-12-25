package dep;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;

public class DepClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("dep").executes(ctx -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    // открываем экран на следующем тике, иначе чат его закроет
                    mc.send(() -> mc.setScreen(new DepScreen()));
                    return 1;
                })));
    }
}
