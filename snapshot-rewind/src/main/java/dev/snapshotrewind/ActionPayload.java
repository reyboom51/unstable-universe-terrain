package dev.snapshotrewind;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sent by the client when a snapshot key is pressed. */
public record ActionPayload(Action action) implements CustomPacketPayload {
	public enum Action { SAVE, REWIND, TOGGLE_AUTO }

	public static final Type<ActionPayload> TYPE = new Type<>(SnapshotRewind.id("action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal),
			ActionPayload::action, ActionPayload::new);

	@Override
	public Type<ActionPayload> type() {
		return TYPE;
	}
}
