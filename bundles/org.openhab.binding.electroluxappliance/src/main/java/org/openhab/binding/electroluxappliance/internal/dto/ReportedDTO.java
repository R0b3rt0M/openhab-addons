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
 * The {@link ReportedDTO} class is a DTO for reported appliance properties, specific to the oven.
 *
 * @author Roberto - Initial contribution
 */
@NonNullByDefault
public class ReportedDTO {

    @SerializedName("targetTemperatureC")
    @Nullable
    private Double targetTemperatureC;

    @SerializedName("displayTemperatureC")
    @Nullable
    private Double displayTemperatureC;

    @SerializedName("program")
    @Nullable
    private String program;

    @SerializedName("applianceState")
    @Nullable
    private String applianceState;

    @SerializedName("cavityLight")
    @Nullable
    private Boolean cavityLight;

    @SerializedName("doorState")
    @Nullable
    private String doorState;

    @SerializedName("targetDuration")
    @Nullable
    private Integer targetDuration;

    @SerializedName("runningTime")
    @Nullable
    private Integer runningTime;

    @SerializedName("targetFoodProbeTemperatureC")
    @Nullable
    private Double targetFoodProbeTemperatureC;

    @SerializedName("waterTankEmpty")
    @Nullable
    private String waterTankEmpty;

    @SerializedName("networkInterface")
    @Nullable
    private NetworkInterfaceDTO networkInterface;

    @Nullable
    public Double getTargetTemperatureC() {
        return targetTemperatureC;
    }

    @Nullable
    public Double getDisplayTemperatureC() {
        return displayTemperatureC;
    }

    @Nullable
    public String getProgram() {
        return program;
    }

    @Nullable
    public String getApplianceState() {
        return applianceState;
    }

    @Nullable
    public Boolean getCavityLight() {
        return cavityLight;
    }

    @Nullable
    public String getDoorState() {
        return doorState;
    }

    @Nullable
    public Integer getTargetDuration() {
        return targetDuration;
    }

    @Nullable
    public Integer getRunningTime() {
        return runningTime;
    }

    @Nullable
    public Double getTargetFoodProbeTemperatureC() {
        return targetFoodProbeTemperatureC;
    }

    @Nullable
    public String getWaterTankEmpty() {
        return waterTankEmpty;
    }

    @Nullable
    public NetworkInterfaceDTO getNetworkInterface() {
        return networkInterface;
    }
}
