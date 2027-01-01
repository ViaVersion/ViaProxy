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
package net.raphimc.viaproxy.proxy.util;

import com.google.common.cache.CacheBuilder;
import com.viaversion.viabackwards.protocol.v1_20_5to1_20_3.storage.CookieStorage;
import io.netty.channel.Channel;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Map;

public class TransferDataHolder {

    private static final Map<InetAddress, InetSocketAddress> TEMP_REDIRECTS = CacheBuilder.newBuilder().expireAfterWrite(Duration.of(1, ChronoUnit.MINUTES)).<InetAddress, InetSocketAddress>build().asMap();
    private static final Map<InetAddress, CookieStorage> COOKIE_STORAGES = CacheBuilder.newBuilder().expireAfterWrite(Duration.of(1, ChronoUnit.MINUTES)).<InetAddress, CookieStorage>build().asMap();

    public static void addTempRedirect(final Channel channel, final InetSocketAddress redirect) {
        TEMP_REDIRECTS.put(getChannelAddress(channel), redirect);
    }

    public static void addCookieStorage(final Channel channel, final CookieStorage cookieStorage) {
        COOKIE_STORAGES.put(getChannelAddress(channel), cookieStorage);
    }

    public static InetSocketAddress removeTempRedirect(final Channel channel) {
        return TEMP_REDIRECTS.remove(getChannelAddress(channel));
    }

    public static CookieStorage removeCookieStorage(final Channel channel) {
        return COOKIE_STORAGES.remove(getChannelAddress(channel));
    }

    public static boolean hasTempRedirect(final Channel channel) {
        return TEMP_REDIRECTS.containsKey(getChannelAddress(channel));
    }

    public static boolean hasCookieStorage(final Channel channel) {
        return COOKIE_STORAGES.containsKey(getChannelAddress(channel));
    }

    private static InetAddress getChannelAddress(final Channel channel) {
        return ((InetSocketAddress) channel.remoteAddress()).getAddress();
    }

}
