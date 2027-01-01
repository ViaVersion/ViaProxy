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
import com.viaversion.viaversion.protocols.v26_3to26_4.crypto.SessionKeys26_4;
import com.viaversion.viaversion.protocols.v26_3to26_4.provider.KeyExchangeProvider;
import net.raphimc.netminecraft.netty.crypto.AESEncryption;
import net.raphimc.viaproxy.proxy.external_interface.ExternalInterface;
import net.raphimc.viaproxy.proxy.session.ProxyConnection;

import javax.crypto.Cipher;
import java.security.GeneralSecurityException;

public class ViaProxyKeyExchangeProvider implements KeyExchangeProvider {

    @Override
    public void handleKeyExchange(final UserConnection connection, final KeyExchange keyExchange) {
        final ProxyConnection proxyConnection = ProxyConnection.fromUserConnection(connection);
        final SessionKeys26_4 sessionKeys = keyExchange.sessionKeys();
        if (keyExchange.shouldAuthenticate()) {
            ExternalInterface.joinServer(sessionKeys.authenticationDigest(), proxyConnection);
        }
        try {
            proxyConnection.setPendingEncryption(new AESEncryption(sessionKeys.clientboundCipher(Cipher.DECRYPT_MODE), sessionKeys.serverboundCipher(Cipher.ENCRYPT_MODE)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to set up encryption", e);
        }
        keyExchange.sendResponse();
    }

}
