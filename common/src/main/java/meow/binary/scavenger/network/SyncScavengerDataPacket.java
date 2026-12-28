package meow.binary.scavenger.network;

import it.hurts.shatterbyte.shatterlib.module.network.Packet;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.data.AdvancementEntry;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class SyncScavengerDataPacket extends Packet {
    public static Type<SyncScavengerDataPacket> TYPE = Packet.createType(Scavenger.MOD_ID, "sync_data");
    public static StreamCodec<RegistryFriendlyByteBuf, SyncScavengerDataPacket> STREAM_CODEC = Packet.createCodec(SyncScavengerDataPacket::write, SyncScavengerDataPacket::new);

    public ScavengerSavedData.GameType getGameType() {
        return gameType;
    }
    public Identifier getTargetId() {
        return targetId;
    }
    public AdvancementEntry getAdvancement() {
        return advancement;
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
    public int getAdvancementTotal() {
        return advancementTotal;
    }

    ScavengerSavedData.GameType gameType;
    Identifier targetId;
    AdvancementEntry advancement;
    Identifier modifier;
    long winTimestamp;
    public boolean isWin;
    long worldSeed;
    int advancementTotal;

    public SyncScavengerDataPacket(RegistryFriendlyByteBuf buf) {
        super(buf);
        this.gameType = ScavengerSavedData.GameType.byName(buf.readUtf());
        this.targetId = buf.readIdentifier();
        this.modifier = buf.readIdentifier();
        this.winTimestamp = buf.readLong();
        this.isWin = buf.readBoolean();
        this.worldSeed = buf.readLong();
        this.advancement = new AdvancementEntry(
                buf.readIdentifier(),
                AdvancementType.STREAM_CODEC.decode(buf),
                ComponentSerialization.STREAM_CODEC.decode(buf),
                ComponentSerialization.STREAM_CODEC.decode(buf),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)
        );
        this.advancementTotal = buf.readVarInt();
    }

    public SyncScavengerDataPacket(ScavengerSavedData.GameType gameType, Identifier targetId, Identifier modifier,
                                   long winTimestamp, boolean isWin, long worldSeed, AdvancementEntry advancement,
                                   int advancementTotal) {
        this.gameType = gameType;
        this.targetId = targetId;
        this.modifier = modifier;
        this.winTimestamp = winTimestamp;
        this.isWin = isWin;
        this.worldSeed = worldSeed;
        this.advancement = advancement;
        this.advancementTotal = advancementTotal;
    }

    @Override
    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(gameType.getSerializedName());
        buf.writeIdentifier(targetId);
        buf.writeIdentifier(modifier);
        buf.writeLong(winTimestamp);
        buf.writeBoolean(isWin);
        buf.writeLong(worldSeed);
        buf.writeIdentifier(advancement.id());
        AdvancementType.STREAM_CODEC.encode(buf, advancement.type());
        ComponentSerialization.STREAM_CODEC.encode(buf, advancement.name());
        ComponentSerialization.STREAM_CODEC.encode(buf, advancement.description());
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, advancement.icon());
        buf.writeVarInt(advancementTotal);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
