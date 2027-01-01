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
package net.raphimc.viaproxy.protocoltranslator.providers;

import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.protocols.v26_3to26_4.provider.ConnectionOptionsProvider;
import net.raphimc.netminecraft.constants.MCPipeline;
import net.raphimc.viaproxy.proxy.session.ProxyConnection;

import java.util.Objects;

public class ViaProxyConnectionOptionsProvider implements ConnectionOptionsProvider {

    @Override
    public void applyInbound(final UserConnection connection, final byte options, final int compressionThreshold) {
        if ((options & ENCRYPTION) != 0) {
            connection.getChannel().attr(MCPipeline.INBOUND_ENCRYPTION_ATTRIBUTE_KEY).set(Objects.requireNonNull(ProxyConnection.fromUserConnection(connection).getPendingEncryption(), "Encryption not initialized"));
        }
        if ((options & COMPRESSION) != 0) {
            if (compressionThreshold < 0) throw new IllegalStateException("Compression not initialized");
            connection.getChannel().attr(MCPipeline.INBOUND_COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(compressionThreshold);
        }
    }

    @Override
    public void applyOutbound(final UserConnection connection, final byte options, final int compressionThreshold) {
        if ((options & ENCRYPTION) != 0) {
            final ProxyConnection proxyConnection = ProxyConnection.fromUserConnection(connection);
            connection.getChannel().attr(MCPipeline.ENCRYPTION_ATTRIBUTE_KEY).set(Objects.requireNonNull(proxyConnection.getPendingEncryption(), "Encryption not initialized"));
            connection.getChannel().attr(MCPipeline.INBOUND_ENCRYPTION_ATTRIBUTE_KEY).set(null);
            proxyConnection.setPendingEncryption(null);
        }
        if ((options & COMPRESSION) != 0) {
            if (compressionThreshold < 0) throw new IllegalStateException("Compression not initialized");
            connection.getChannel().attr(MCPipeline.COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(compressionThreshold);
            connection.getChannel().attr(MCPipeline.INBOUND_COMPRESSION_THRESHOLD_ATTRIBUTE_KEY).set(null);
        }
    }

}
