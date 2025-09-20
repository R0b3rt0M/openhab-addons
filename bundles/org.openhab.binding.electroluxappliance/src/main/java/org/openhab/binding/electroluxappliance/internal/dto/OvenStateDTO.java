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
 * The {@link OvenStateDTO} class defines the DTO for the Electrolux Oven State.
 *
 * @author Roberto - Initial contribution
 */
@NonNullByDefault
public class OvenStateDTO extends ApplianceStateDTO {

    @SerializedName("properties")
    @Nullable
    private PropertiesDTO properties;

    @Nullable
    public PropertiesDTO getProperties() {
        return properties;
    }
}
