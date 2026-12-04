package net.minecraft.network.play.server;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;

public class S20PacketEntityProperties implements Packet<INetHandlerPlayClient>
{
    private int entityId;
    private final List<S20PacketEntityProperties.Snapshot> snapshots = Lists.newArrayList();

    public S20PacketEntityProperties()
    {
    }

    public S20PacketEntityProperties(int entityIdIn, Collection<IAttributeInstance> collection)
    {
        this.entityId = entityIdIn;

        for (IAttributeInstance attributeInstance : collection)
        {
            this.snapshots
            .add(
                new S20PacketEntityProperties.Snapshot(
                    attributeInstance.getAttribute().getAttributeUnlocalizedName(), attributeInstance.getBaseValue(), attributeInstance.getModifiers()
                )
            );
        }
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        this.entityId = buf.readVarIntFromBuffer();
        int snapshotCount = buf.readInt();

        for (int index = 0; index < snapshotCount; index++)
        {
            String string = buf.readStringFromBuffer(64);
            double attributeBaseValue = buf.readDouble();
            List<AttributeModifier> list = Lists.newArrayList();
            int modifierCount = buf.readVarIntFromBuffer();

            for (int modifierIndex = 0; modifierIndex < modifierCount; modifierIndex++)
            {
                UUID uuid = buf.readUuid();
                list.add(new AttributeModifier(uuid, "Unknown synced attribute modifier", buf.readDouble(), buf.readByte()));
            }

            this.snapshots.add(new S20PacketEntityProperties.Snapshot(string, attributeBaseValue, list));
        }
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeVarIntToBuffer(this.entityId);
        buf.writeInt(this.snapshots.size());

        for (S20PacketEntityProperties.Snapshot s20packetentityproperties$snapshot : this.snapshots)
        {
            buf.writeString(s20packetentityproperties$snapshot.getName());
            buf.writeDouble(s20packetentityproperties$snapshot.getBaseValue());
            buf.writeVarIntToBuffer(s20packetentityproperties$snapshot.getModifiers().size());

            for (AttributeModifier attributeModifier : s20packetentityproperties$snapshot.getModifiers())
            {
                buf.writeUuid(attributeModifier.getID());
                buf.writeDouble(attributeModifier.getAmount());
                buf.writeByte(attributeModifier.getOperation());
            }
        }
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handleEntityProperties(this);
    }

    public int getEntityId()
    {
        return this.entityId;
    }

    public List<S20PacketEntityProperties.Snapshot> getSnapshots()
    {
        return this.snapshots;
    }

    public class Snapshot
    {
        private final String name;
        private final double baseValue;
        private final Collection<AttributeModifier> modifiers;

        public Snapshot(String name, double baseValue, Collection<AttributeModifier> collection)
        {
            this.name = name;
            this.baseValue = baseValue;
            this.modifiers = collection;
        }

        public String getName()
        {
            return this.name;
        }

        public double getBaseValue()
        {
            return this.baseValue;
        }

        public Collection<AttributeModifier> getModifiers()
        {
            return this.modifiers;
        }
    }
}
