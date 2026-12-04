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

import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Data Transfer Object for an appliance registered in the hOn account.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonApplianceDTO {

    @SerializedName("macAddress")
    public @Nullable String macAddress;

    @SerializedName("applianceTypeName")
    public @Nullable String applianceTypeName;

    @SerializedName("nickName")
    public @Nullable String nickName;

    @SerializedName("online")
    public @Nullable Boolean online;

    @SerializedName("parameters")
    public @Nullable Map<String, Object> parameters;
}
