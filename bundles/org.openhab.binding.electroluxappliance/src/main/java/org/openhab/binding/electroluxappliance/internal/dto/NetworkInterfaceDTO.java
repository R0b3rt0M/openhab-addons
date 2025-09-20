/*
 * Copyright (c) 2010-2025 Contributors to the openHAB project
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
package org.openhab.binding.electroluxappliance.internal.dto;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * The {@link NetworkInterfaceDTO} class is a DTO for the network interface properties.
 *
 * @author Roberto - Initial contribution
 */
@NonNullByDefault
public class NetworkInterfaceDTO {
    @SerializedName("swVersion")
    @Nullable
    private String swVersion;

    @Nullable
    public String getSwVersion() {
        return swVersion;
    }
}
