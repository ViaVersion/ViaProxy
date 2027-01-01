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

import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.protocols.v26_3to26_4.provider.ConnectionOptionsProvider;
import io.netty.channel.ChannelFutureListener;
import net.raphimc.netminecraft.constants.MCPipeline;
import net.raphimc.netminecraft.packet.Packet;
import net.raphimc.netminecraft.packet.impl.login.C2SLoginAcknowledgedPacket;
import net.raphimc.netminecraft.packet.impl.login.S2CLoginCompressionPacket;
import net.raphimc.netminecraft.packet.impl.login.S2CLoginGameProfilePacket;
import net.raphimc.netminecraft.packet.impl.play.S2CPlaySetCompressionPacket;
import net.raphimc.viaproxy.ViaProxy;
import net.raphimc.viaproxy.proxy.session.ProxyConnection;
import net.raphimc.viaproxy.proxy.util.ChannelUtil;

import java.util.List;

public class CompressionPacketHandler extends PacketHandler {

    private int serverCompressionThreshold = -1;
    private int clientCompressionThreshold = -1;
    private byte serverOptions;

    public CompressionPacketHandler(ProxyConnection proxyConnection) {
        super(proxyConnection);
    }

    public int getServerCompressionThreshold() {
        return this.serverCompressionThreshold;
    }

    @Override
    public boolean handleC2P(Packet packet, List<ChannelFutureListener> listeners) {
        if (packet instanceof C2SLoginAcknowledgedPacket && this.proxyConnection.getClientVersion().newerThanOrEqualTo(ProtocolVersion.v26_4)) {
            this.proxyConnection.getC2P().attr(MCPipeline.COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(this.clientCompressionThreshold);
            if (this.serverOptions != 0) {
                final ConnectionOptionsProvider provider = Via.getManager().getProviders().get(ConnectionOptionsProvider.class);
                listeners.add(f -> {
                    if (f.isSuccess()) {
                        provider.applyOutbound(this.proxyConnection.getUserConnection(), this.serverOptions, this.serverCompressionThreshold);
                        this.serverOptions = 0;
                    }
                });
            }
        }
        return true;
    }

    @Override
    public boolean handleP2S(Packet packet, List<ChannelFutureListener> listeners) {
        if (packet instanceof S2CPlaySetCompressionPacket setCompressionPacket) {
            this.proxyConnection.getChannel().attr(MCPipeline.COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(setCompressionPacket.compressionThreshold);
            return false;
        } else if (packet instanceof S2CLoginGameProfilePacket loginGameProfilePacket) {
            if (this.proxyConnection.getClientVersion().newerThanOrEqualTo(ProtocolVersion.v26_4)) {
                this.serverOptions = loginGameProfilePacket.options;
                Via.getManager().getProviders().get(ConnectionOptionsProvider.class).applyInbound(this.proxyConnection.getUserConnection(), this.serverOptions, this.serverCompressionThreshold);
                this.clientCompressionThreshold = ViaProxy.getConfig().getFrontend().getCompressionThreshold();
                loginGameProfilePacket.options = 0;
                if (this.clientCompressionThreshold >= 0) {
                    this.proxyConnection.getC2P().writeAndFlush(new S2CLoginCompressionPacket(this.clientCompressionThreshold)).addListener(ChannelFutureListener.FIRE_EXCEPTION_ON_FAILURE);
                    loginGameProfilePacket.options = ConnectionOptionsProvider.COMPRESSION;
                }
                return true;
            }
            if (this.proxyConnection.getClientVersion().newerThanOrEqualTo(ProtocolVersion.v1_8)) {
                final int compressionThreshold = ViaProxy.getConfig().getFrontend().getCompressionThreshold();
                if (compressionThreshold > -1 && this.proxyConnection.getC2P().attr(MCPipeline.COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).get() == -1) {
                    ChannelUtil.disableAutoRead(this.proxyConnection.getChannel());
                    this.proxyConnection.getC2P().writeAndFlush(new S2CLoginCompressionPacket(compressionThreshold)).addListeners(ChannelFutureListener.FIRE_EXCEPTION_ON_FAILURE, (ChannelFutureListener) f -> {
                        if (f.isSuccess()) {
                            this.proxyConnection.getC2P().attr(MCPipeline.COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(compressionThreshold);
                            ChannelUtil.restoreAutoRead(this.proxyConnection.getChannel());
                        }
                    });
                }
            }
        } else if (packet instanceof S2CLoginCompressionPacket loginCompressionPacket) {
            if (this.proxyConnection.getClientVersion().newerThanOrEqualTo(ProtocolVersion.v26_4)) {
                this.serverCompressionThreshold = loginCompressionPacket.compressionThreshold;
                return false;
            }
            this.proxyConnection.getChannel().attr(MCPipeline.COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(loginCompressionPacket.compressionThreshold);
            return false;
        }

        return true;
    }

}
