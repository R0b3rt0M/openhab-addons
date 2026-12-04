/**
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.hon.internal.dto;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.hon.internal.HonBindingConstants;

/**
 * Data Transfer Object for hOn Air Conditioner device state.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonACStateDTO {

    public @Nullable Map<String, Object> parameters;

    public @Nullable String getParamAsString(String key) {
        if (this.parameters == null) {
            return null;
        }
        Object value = this.parameters.get(key);
        if (value instanceof Map<?, ?> paramObject) {
            Object parNewVal = paramObject.get("parNewVal");
            return parNewVal != null ? String.valueOf(parNewVal) : null;
        } else {
            return value != null ? String.valueOf(value) : null;
        }
    }

    /**
     * Extracts a flat map of parameters, unwrapping any nested `parNewVal` objects.
     *
     * @return an unmodifiable flat map of parameter key-value pairs
     */
    public Map<String, Object> getFlatParameters() {
        if (this.parameters == null || this.parameters.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> flatMap = new HashMap<>();
        for (Map.Entry<String, Object> entry : this.parameters.entrySet()) {
            Object val = entry.getValue();
            if (val instanceof Map<?, ?> mapVal) {
                Object parNewVal = mapVal.get("parNewVal");
                if (parNewVal != null) {
                    flatMap.put(entry.getKey(), parNewVal);
                }
            } else if (val != null) {
                flatMap.put(entry.getKey(), val);
            }
        }
        return Collections.unmodifiableMap(flatMap);
    }

    public @Nullable String getOnOff() {
        return getParamAsString(HonBindingConstants.PARAM_ON_OFF);
    }

    public @Nullable String getAcMode() {
        return getParamAsString(HonBindingConstants.PARAM_MACH_MODE);
    }

    public @Nullable String getTempSel() {
        return getParamAsString(HonBindingConstants.PARAM_TEMP_SEL);
    }

    public @Nullable String getWindSpeed() {
        return getParamAsString(HonBindingConstants.PARAM_WIND_SPEED);
    }

    public @Nullable String getTempAmb() {
        return getParamAsString(HonBindingConstants.PARAM_TEMP_INDOOR);
    }

    public @Nullable String getHealthMode() {
        return getParamAsString(HonBindingConstants.PARAM_HEALTH_MODE);
    }

    public @Nullable String getWindDirectionVertical() {
        return getParamAsString(HonBindingConstants.PARAM_WIND_DIR_VERT);
    }

    public @Nullable String getWindDirectionHorizontal() {
        return getParamAsString(HonBindingConstants.PARAM_WIND_DIR_HORIZ);
    }

    public @Nullable String getEcoMode() {
        return getParamAsString(HonBindingConstants.PARAM_ECHO_STATUS);
    }

    public @Nullable String getRapidMode() {
        return getParamAsString(HonBindingConstants.PARAM_RAPID_MODE);
    }
}
