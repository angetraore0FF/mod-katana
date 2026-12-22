package fr.ange.modkatana;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : la transformation commence, la caméra doit passer de face. */
public record TransformationPayload() implements CustomPacketPayload {
    public static final TransformationPayload INSTANCE = new TransformationPayload();
    public static final Type<TransformationPayload> TYPE = new Type<>(ModKatana.id("transformation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransformationPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
