/*
 * This file is part of ViaProxy - https://github.com/RaphiMC/ViaProxy
 * Copyright (C) 2021-2027 RK_01/RaphiMC and contributors
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package net.raphimc.viaproxy.proxy.packethandler;

import com.viaversion.viaversion.util.Key;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import net.raphimc.netminecraft.packet.Packet;
import net.raphimc.netminecraft.packet.PacketTypes;
import net.raphimc.netminecraft.packet.impl.common.S2CCustomPayloadPacket;
import net.raphimc.viaproxy.proxy.session.ProxyConnection;
import net.raphimc.viaproxy.util.AddressUtil;
import net.raphimc.viaproxy.util.logging.Logger;

import java.net.InetSocketAddress;
import java.util.List;

public class SimpleVoiceChatPacketHandler extends PacketHandler {

    private static final String SECRET_CHANNEL = "voicechat:secret";

    public SimpleVoiceChatPacketHandler(ProxyConnection proxyConnection) {
        super(proxyConnection);
    }

    @Override
    public boolean handleP2S(Packet packet, List<ChannelFutureListener> listeners) throws Exception {
        if (packet instanceof S2CCustomPayloadPacket customPayloadPacket) {
            if (Key.namespaced(customPayloadPacket.channel).equals(SECRET_CHANNEL)) {
                final ByteBuf data = Unpooled.wrappedBuffer(customPayloadPacket.data);
                try {
                    final ByteBuf newData = Unpooled.buffer();
                    PacketTypes.writeUuid(newData, PacketTypes.readUuid(data)); // secret
                    final int port = data.readInt(); // port
                    newData.writeInt(port);
                    PacketTypes.writeUuid(newData, PacketTypes.readUuid(data)); // player uuid
                    newData.writeByte(data.readByte()); // codec
                    newData.writeInt(data.readInt()); // mtu size
                    newData.writeDouble(data.readDouble()); // voice chat distance
                    newData.writeInt(data.readInt()); // keep alive
                    newData.writeBoolean(data.readBoolean()); // groups enabled
                    final String voiceHost = PacketTypes.readString(data, Short.MAX_VALUE); // voice host
                    if (voiceHost.isEmpty()) {
                        if (this.proxyConnection.getServerAddress() instanceof InetSocketAddress serverAddress) {
                            final String newVoiceHost = AddressUtil.toString(new InetSocketAddress(serverAddress.getAddress(), port));
                            PacketTypes.writeString(newData, newVoiceHost);
                            Logger.u_info("session", this.proxyConnection, "Redirecting Simple Voice Chat to " + newVoiceHost);
                        } else {
                            throw new IllegalArgumentException("Server address must be an InetSocketAddress");
                        }
                    } else {
                        PacketTypes.writeString(newData, voiceHost);
                    }
                    newData.writeBytes(data);
                    customPayloadPacket.data = ByteBufUtil.getBytes(newData);
                } catch (Throwable e) {
                    Logger.LOGGER.error("Failed to handle Simple Voice Chat packet", e);
                }
            }
        }

        return super.handleP2S(packet, listeners);
    }

}
