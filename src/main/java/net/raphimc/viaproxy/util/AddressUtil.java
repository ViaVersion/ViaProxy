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
package net.raphimc.viaproxy.util;

import com.google.common.net.HostAndPort;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import io.netty.channel.unix.DomainSocketAddress;
import net.lenni0451.mcping.ServerAddress;
import net.lenni0451.reflect.stream.RStream;
import net.raphimc.netminecraft.util.MinecraftServerAddress;
import net.raphimc.vialegacy.api.LegacyProtocolVersion;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;

public class AddressUtil {

    private static final List<AddressHandler> HANDLERS = new ArrayList<>();

    public static void registerAddressHandler(final AddressHandler handler) {
        HANDLERS.add(handler);
    }

    public static SocketAddress parse(final String serverAddress, final ProtocolVersion version) {
        for (AddressHandler handler : HANDLERS) {
            final SocketAddress address = handler.parse(serverAddress, version);
            if (address != null) {
                return address;
            }
        }
        if (serverAddress.startsWith("file://") || serverAddress.startsWith("unix://")) { // Unix Socket
            return new DomainSocketAddress(serverAddress.substring(serverAddress.indexOf("://") + 3));
        } else { // IP Address
            final HostAndPort hostAndPort = HostAndPort.fromString(serverAddress).withDefaultPort(ServerAddress.DEFAULT_JAVA_PORT);
            if (hostAndPort.getHost().isBlank()) {
                throw new IllegalArgumentException("Server address cannot be blank");
            }

            if (version == null || version.olderThan(LegacyProtocolVersion.r1_3_1tor1_3_2)) {
                return new InetSocketAddress(hostAndPort.getHost(), hostAndPort.getPort());
            } else {
                return MinecraftServerAddress.ofResolved(hostAndPort.getHost(), hostAndPort.getPort());
            }
        }
    }

    public static String toString(final SocketAddress address) {
        for (AddressHandler handler : HANDLERS) {
            final String result = handler.format(address);
            if (result != null) {
                return result;
            }
        }
        if (address instanceof DomainSocketAddress domainSocketAddress) {
            return "unix://" + domainSocketAddress.path();
        } else if (address instanceof InetSocketAddress inetSocketAddress) {
            return HostAndPort.fromParts(inetSocketAddress.getHostString(), inetSocketAddress.getPort()).toString();
        } else {
            return address.toString();
        }
    }

    /**
     * Converts the netty domain socket address to a Java 16 unix domain socket address if possible
     *
     * @param address The netty domain socket address
     * @return The Java 16 unix domain socket address or the original address if it is not a domain socket address
     */
    public static SocketAddress toJ16UnixSocketAddress(final SocketAddress address) {
        try {
            if (address instanceof DomainSocketAddress domainSocketAddress) {
                return RStream.of("java.net.UnixDomainSocketAddress").methods().by("of", String.class).invokeArgs(domainSocketAddress.path());
            }
        } catch (Throwable ignored) {
        }

        return address;
    }

}
