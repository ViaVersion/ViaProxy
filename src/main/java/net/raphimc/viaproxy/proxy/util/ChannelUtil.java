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

import io.netty.channel.Channel;
import io.netty.util.Attribute;
import io.netty.util.AttributeKey;

import java.util.Stack;

public class ChannelUtil {

    private static final AttributeKey<Stack<Boolean>> LAST_AUTO_READ = AttributeKey.valueOf("last-auto-read");

    public static void disableAutoRead(final Channel channel) {
        final Attribute<Stack<Boolean>> lastAutoRead = channel.attr(LAST_AUTO_READ);
        // A write listener on the other channel's event loop can restore auto read concurrently.
        synchronized (lastAutoRead) {
            if (lastAutoRead.get() == null) {
                lastAutoRead.set(new Stack<>());
            }
            lastAutoRead.get().push(channel.config().isAutoRead());
            channel.config().setAutoRead(false);
        }
    }

    public static void restoreAutoRead(final Channel channel) {
        final Attribute<Stack<Boolean>> lastAutoRead = channel.attr(LAST_AUTO_READ);
        synchronized (lastAutoRead) {
            if (lastAutoRead.get() == null) {
                throw new IllegalStateException("Tried to restore auto read, but it was never disabled");
            }
            if (channel.config().isAutoRead()) {
                throw new IllegalStateException("Race condition detected: Auto read has been enabled somewhere else");
            }
            channel.config().setAutoRead(lastAutoRead.get().pop());
        }
    }

}
