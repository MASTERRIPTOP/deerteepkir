package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Two envelopes carry everything the computers say: what it is about, and the rest as a tag. */
public final class Wire {
    public record Ask(String op, CompoundTag t) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(MonolithF35B.id("os_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of((b, p) -> { b.writeUtf(p.op, 16); ByteBufCodecs.COMPOUND_TAG.encode(b, p.t); }, b -> new Ask(b.readUtf(16), ByteBufCodecs.COMPOUND_TAG.decode(b)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record Tell(String op, CompoundTag t) implements CustomPacketPayload {
        public static final Type<Tell> TYPE = new Type<>(MonolithF35B.id("os_tell"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tell> CODEC = StreamCodec.of((b, p) -> { b.writeUtf(p.op, 16); ByteBufCodecs.COMPOUND_TAG.encode(b, p.t); }, b -> new Tell(b.readUtf(16), ByteBufCodecs.TRUSTED_COMPOUND_TAG.decode(b)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    private Wire() { }
}
