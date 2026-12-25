package dep;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Клиент -> сервер: какой приз хочет игрок, сколько штук, и сколько предметов из руки ставит. */
public record SpinC2S(Identifier prize, int prizeCount, int stakeCount) implements CustomPayload {
    public static final CustomPayload.Id<SpinC2S> ID = new CustomPayload.Id<>(Identifier.of("dep", "spin"));

    public static final PacketCodec<RegistryByteBuf, SpinC2S> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, SpinC2S::prize,
            PacketCodecs.VAR_INT, SpinC2S::prizeCount,
            PacketCodecs.VAR_INT, SpinC2S::stakeCount,
            SpinC2S::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
