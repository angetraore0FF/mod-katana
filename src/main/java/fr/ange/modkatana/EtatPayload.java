package fr.ange.modkatana;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : voie (0 aucune, 1 chevalier, 2 katana) et jauges. */
public record EtatPayload(int voie, int mana, int cosmos) implements CustomPacketPayload {
    public static final Type<EtatPayload> TYPE = new Type<>(ModKatana.id("etat"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EtatPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EtatPayload::voie,
            ByteBufCodecs.VAR_INT, EtatPayload::mana,
            ByteBufCodecs.VAR_INT, EtatPayload::cosmos,
            EtatPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
