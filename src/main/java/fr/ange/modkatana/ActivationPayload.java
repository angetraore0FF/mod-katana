package fr.ange.modkatana;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client vers serveur : touche du médaillon. */
public record ActivationPayload() implements CustomPacketPayload {
    public static final ActivationPayload INSTANCE = new ActivationPayload();
    public static final Type<ActivationPayload> TYPE = new Type<>(ModKatana.id("activation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActivationPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
