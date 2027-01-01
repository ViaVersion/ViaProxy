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
package net.raphimc.viaproxy.saves.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.lenni0451.reflect.Classes;
import net.raphimc.viaproxy.ViaProxy;
import net.raphimc.viaproxy.plugins.ViaProxyPlugin;
import net.raphimc.viaproxy.saves.AbstractSave;
import net.raphimc.viaproxy.saves.impl.accounts.Account;
import net.raphimc.viaproxy.saves.impl.accounts.OfflineAccount;
import net.raphimc.viaproxy.util.logging.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class AccountsSave extends AbstractSave {

    private final List<Account> accounts = new ArrayList<>();

    public AccountsSave() {
        super("accountsV4");
    }

    @Override
    public void load(JsonElement jsonElement) throws Exception {
        final List<ClassLoader> classLoaders = new ArrayList<>();
        classLoaders.add(ViaProxy.class.getClassLoader());
        classLoaders.addAll(ViaProxy.getPluginManager().getPlugins().stream().map(ViaProxyPlugin::getClassLoader).toList());

        this.accounts.clear();
        for (JsonElement element : jsonElement.getAsJsonArray()) {
            try {
                final JsonObject jsonObject = element.getAsJsonObject();
                final String type = jsonObject.get("accountType").getAsString();
                final Class<?> clazz = Classes.find(type, true, classLoaders);

                final Account account = (Account) clazz.getConstructor(JsonObject.class).newInstance(jsonObject.deepCopy());
                this.accounts.add(account);
            } catch (Throwable e) {
                if (e instanceof ClassNotFoundException) {
                    Logger.LOGGER.warn("Account type {} is unavailable", e.getMessage());
                } else {
                    Logger.LOGGER.error("Failed to load account {}", this.accounts.size(), e);
                }
                this.accounts.add(new UnavailableAccount(element));
            }
        }
    }

    @Override
    public JsonElement save() {
        final JsonArray array = new JsonArray();
        for (Account account : this.accounts) {
            if (account instanceof UnavailableAccount unavailable) {
                array.add(unavailable.data);
                continue;
            }
            final JsonObject jsonObject = account.toJson();
            jsonObject.addProperty("accountType", account.getClass().getName());
            array.add(jsonObject);
        }
        return array;
    }

    public Account addAccount(final String username) {
        final Account account = new OfflineAccount(username);
        this.accounts.add(account);
        return account;
    }

    public Account addAccount(final Account account) {
        this.accounts.add(account);
        return account;
    }

    public Account addAccount(final int index, final Account account) {
        this.accounts.add(index, account);
        return account;
    }

    public void removeAccount(final Account account) {
        this.accounts.remove(account);
    }

    public List<Account> getAccounts() {
        return Collections.unmodifiableList(this.accounts);
    }

    private static final class UnavailableAccount extends Account {

        private final JsonElement data;

        private UnavailableAccount(final JsonElement data) {
            this.data = data;
        }

        @Override
        public JsonObject toJson() {
            return this.data.getAsJsonObject().deepCopy();
        }

        @Override
        public String getName() {
            throw new IllegalStateException("Cannot use an unavailable account");
        }

        @Override
        public UUID getUUID() {
            throw new IllegalStateException("Cannot use an unavailable account");
        }

        @Override
        public String getDisplayString() {
            return "Unavailable (Check installed plugins)";
        }

    }

}
