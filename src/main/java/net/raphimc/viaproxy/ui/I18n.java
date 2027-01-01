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
package net.raphimc.viaproxy.ui;

import com.google.common.collect.ImmutableMap;
import net.raphimc.viaproxy.ViaProxy;
import net.raphimc.viaproxy.util.FileSystemUtil;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

public class I18n {

    private static final String DEFAULT_LOCALE = "en_US";
    private static final Map<String, Properties> LOCALES;
    private static String currentLocale;

    static {
        if (ViaProxy.getSaveManager() == null) {
            throw new IllegalStateException("ViaProxy is not yet initialized");
        }

        final ImmutableMap.Builder<String, Properties> locales = ImmutableMap.builder();
        try {
            for (Map.Entry<Path, byte[]> entry : FileSystemUtil.getFilesInDirectory("assets/viaproxy/language").entrySet()) {
                final Properties properties = new Properties();
                properties.load(new StringReader(new String(entry.getValue(), StandardCharsets.UTF_8)));
                if (properties.isEmpty()) continue;
                locales.put(entry.getKey().getFileName().toString().replace(".properties", ""), properties);
            }
        } catch (Throwable e) {
            throw new RuntimeException("Failed to load translations", e);
        }
        LOCALES = locales.orderEntriesByValue(Comparator.comparing(properties -> properties.getProperty("language.name"))).build();

        currentLocale = ViaProxy.getSaveManager().uiSave.get("locale");
        if (currentLocale == null || !LOCALES.containsKey(currentLocale)) {
            final String languagePrefix = Locale.getDefault().getLanguage() + '_';
            final String systemLocale = languagePrefix + Locale.getDefault().getCountry();
            if (LOCALES.containsKey(systemLocale)) {
                currentLocale = systemLocale;
            } else {
                currentLocale = LOCALES.keySet().stream().filter(key -> key.startsWith(languagePrefix)).findFirst().orElse(currentLocale);
            }
        }

        final int totalTranslation = LOCALES.get(DEFAULT_LOCALE).size();
        for (Properties properties : LOCALES.values()) {
            final int translated = properties.size();
            final float percentage = (float) translated / totalTranslation * 100;
            properties.put("language.completion", (int) Math.floor(percentage) + "%");
        }
    }

    public static String get(final String key) {
        return getSpecific(currentLocale, key);
    }

    public static String get(final String key, String... args) {
        return String.format(getSpecific(currentLocale, key), (Object[]) args);
    }

    public static String getSpecific(final String locale, final String key) {
        final Properties defaults = LOCALES.get(DEFAULT_LOCALE);
        final String value = LOCALES.getOrDefault(locale, defaults).getProperty(key);
        return value != null ? value : defaults.getProperty(key, "Missing translation for key: " + key);
    }

    public static String getCurrentLocale() {
        return currentLocale;
    }

    public static void setLocale(final String locale) {
        if (ViaProxy.getSaveManager() == null) {
            throw new IllegalStateException("ViaProxy is not yet initialized");
        }

        currentLocale = locale;
        ViaProxy.getSaveManager().uiSave.put("locale", locale);
        ViaProxy.getSaveManager().save();
    }

    public static Collection<String> getAvailableLocales() {
        return LOCALES.keySet();
    }

}
