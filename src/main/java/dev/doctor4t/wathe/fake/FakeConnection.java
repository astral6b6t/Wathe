package dev.doctor4t.wathe.fake;

import net.minecraft.network.ClientConnection;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.NetworkState;
import net.minecraft.network.PacketCallbacks;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

public class FakeConnection extends ClientConnection {
    public FakeConnection() {
        super(NetworkSide.SERVERBOUND);
    }

    @Override
    public boolean isOpen() {
        return true;
    }

    @Override
    public void send(Packet<?> packet, @Nullable PacketCallbacks callbacks, boolean flush) {
    }

    @Override
    public <T extends PacketListener> void transitionInbound(NetworkState<T> state, T packetListener) {
    }

    @Override
    public void transitionOutbound(NetworkState<?> newState) {
    }

    @Override
    public void setInitialPacketListener(PacketListener packetListener) {
    }

    @Override
    public void flush() {
    }

    @Override
    public void tryDisableAutoRead() {
    }

    @Override
    public void handleDisconnection() {
    }

    @Override
    public void disconnect(Text disconnectReason) {
    }

    @Override
    public void disconnect(DisconnectionInfo disconnectionInfo) {
    }
}
