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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import net.raphimc.viaproxy.saves.AbstractSave;

import javax.swing.*;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class UISave extends AbstractSave {

    private final Map<String, String> values = new HashMap<>();

    public UISave() {
        super("ui");
    }

    @Override
    public void load(JsonElement jsonElement) {
        this.values.clear();
        jsonElement.getAsJsonObject().asMap().forEach((key, value) -> this.values.put(key, value.getAsString()));
    }

    @Override
    public JsonElement save() {
        final JsonObject jsonObject = new JsonObject();
        this.values.forEach(jsonObject::addProperty);
        return jsonObject;
    }

    public void put(final String key, final String value) {
        this.values.put(key, value);
    }

    public String get(final String key) {
        return this.values.get(key);
    }

    public void loadTextField(final String key, final JTextField textField) {
        this.loadValue(key, value -> {
            if (value != null) textField.setText(value);
        });
    }

    public void loadComboBox(final String key, final JComboBox<?> comboBox) {
        this.loadValue(key, value -> {
            final int index = Integer.parseInt(value);
            if (index >= 0 && index < comboBox.getItemCount()) comboBox.setSelectedIndex(index);
        });
    }

    public void loadComboBoxProtocolVersion(final String key, final JComboBox<ProtocolVersion> comboBox) {
        this.loadValue(key, value -> {
            final ProtocolVersion version = ProtocolVersion.getClosest(value);
            if (version != null) comboBox.setSelectedItem(version);
        });
    }

    public void loadSpinner(final String key, final JSpinner spinner) {
        this.loadValue(key, value -> {
            final Integer number = Integer.valueOf(value);
            if (spinner.getModel() instanceof SpinnerNumberModel model) {
                final Comparable<Integer> minimum = (Comparable<Integer>) model.getMinimum();
                final Comparable<Integer> maximum = (Comparable<Integer>) model.getMaximum();
                if (minimum.compareTo(number) > 0 || maximum.compareTo(number) < 0) return;
            }
            spinner.setValue(number);
        });
    }

    public void loadCheckBox(final String key, final JCheckBox checkBox) {
        this.loadValue(key, value -> checkBox.setSelected(Boolean.parseBoolean(value)));
    }

    private void loadValue(final String key, final Consumer<String> setter) {
        if (this.values.containsKey(key)) {
            try {
                setter.accept(this.values.get(key));
            } catch (Throwable ignored) {
            }
        }
    }

}
