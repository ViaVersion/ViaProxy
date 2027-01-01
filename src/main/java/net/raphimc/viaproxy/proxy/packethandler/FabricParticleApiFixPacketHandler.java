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

import com.google.common.collect.Lists;
import com.viaversion.viaversion.util.Key;
import io.netty.channel.ChannelFutureListener;
import net.raphimc.netminecraft.packet.Packet;
import net.raphimc.netminecraft.packet.impl.common.C2SCustomPayloadPacket;
import net.raphimc.viaproxy.proxy.session.ProxyConnection;

import java.nio.charset.StandardCharsets;
import java.util.List;

// See https://github.com/ViaVersion/ViaFabric/issues/428
public class FabricParticleApiFixPacketHandler extends PacketHandler {

    private static final String REGISTER_CHANNEL = "minecraft:register";
    private static final String UNREGISTER_CHANNEL = "minecraft:unregister";

    public FabricParticleApiFixPacketHandler(ProxyConnection proxyConnection) {
        super(proxyConnection);
    }

    @Override
    public boolean handleC2P(Packet packet, List<ChannelFutureListener> listeners) throws Exception {
        if (packet instanceof C2SCustomPayloadPacket customPayloadPacket) {
            final String channel = Key.namespaced(customPayloadPacket.channel);
            if (channel.equals(REGISTER_CHANNEL) || channel.equals(UNREGISTER_CHANNEL)) {
                final List<String> channels = Lists.newArrayList(new String(customPayloadPacket.data, StandardCharsets.UTF_8).split("\0"));
                if (channels.remove("fabric:extended_block_state_particle_effect_sync") | channels.remove("fabric:extended_block_particle_option_sync")) {
                    if (!channels.isEmpty()) {
                        customPayloadPacket.data = String.join("\0", channels).getBytes(StandardCharsets.UTF_8);
                    } else {
                        return false; // Cancel packet
                    }
                }
            }
        }

        return super.handleC2P(packet, listeners);
    }

}
