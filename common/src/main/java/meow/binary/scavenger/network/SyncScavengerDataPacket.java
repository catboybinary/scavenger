package meow.binary.scavenger.network;

import it.hurts.shatterbyte.shatterlib.module.network.Packet;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public class SyncScavengerDataPacket extends Packet {
    public static Type<SyncScavengerDataPacket> TYPE = Packet.createType(Scavenger.MOD_ID, "sync_data");
    public static StreamCodec<RegistryFriendlyByteBuf, SyncScavengerDataPacket> STREAM_CODEC = Packet.createCodec(SyncScavengerDataPacket::write, SyncScavengerDataPacket::new);

    public ScavengerSavedData.GameType getGameType() {
        return gameType;
    }
    public Identifier getTargetId() {
        return targetId;
    }
    public Identifier getModifier() {
        return modifier;
    }
    public long getWinTimestamp() {
        return winTimestamp;
    }
    public long getWorldSeed() {
        return worldSeed;
    }

    ScavengerSavedData.GameType gameType;
    Identifier targetId;
    Identifier modifier;
    long winTimestamp;
    public boolean isWin;
    long worldSeed;

    public SyncScavengerDataPacket(RegistryFriendlyByteBuf buf) {
        super(buf);
        this.gameType = ScavengerSavedData.GameType.byName(buf.readUtf());
        this.targetId = buf.readIdentifier();
        this.modifier = buf.readIdentifier();
        this.winTimestamp = buf.readLong();
        this.isWin = buf.readBoolean();
        this.worldSeed = buf.readLong();
    }

    public SyncScavengerDataPacket(ScavengerSavedData.GameType gameType, Identifier targetId, Identifier modifier, long winTimestamp, boolean isWin, long worldSeed) {
        this.gameType = gameType;
        this.targetId = targetId;
        this.modifier = modifier;
        this.winTimestamp = winTimestamp;
        this.isWin = isWin;
        this.worldSeed = worldSeed;
    }

    @Override
    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(gameType.getSerializedName());
        buf.writeIdentifier(targetId);
        buf.writeIdentifier(modifier);
        buf.writeLong(winTimestamp);
        buf.writeBoolean(isWin);
        buf.writeLong(worldSeed);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
