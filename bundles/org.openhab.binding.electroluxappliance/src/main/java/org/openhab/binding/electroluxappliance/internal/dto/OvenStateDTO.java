/*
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
package org.openhab.binding.electroluxappliance.internal.dto;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * The {@link OvenStateDTO} class defines the DTO for the Electrolux Ovens.
 *
 * @author R0b3rt0M - Initial contribution
 */
@NonNullByDefault
public class OvenStateDTO extends ApplianceStateDTO {

    private final Properties properties = new Properties();

    public Properties getProperties() {
        return properties;
    }

    /**
     * Represents the properties object in the JSON response.
     */
    public static class Properties {
        private final Reported reported = new Reported();

        public Reported getReported() {
            return reported;
        }
    }

    /**
     * Represents the reported state and telemetry data of the oven.
     */
    @SuppressWarnings({ "FieldCanBeLocal", "FieldMayBeFinal", "CanBeFinal" })
    public static class Reported {
        private final ApplianceInfo applianceInfo = new ApplianceInfo();
        private String program = "";
        private String applianceState = "";
        private String waterTankEmpty = "";
        private String foodProbeInsertionState = "";
        private String processPhase = "";
        private String connectivityState = "";
        private String remoteControl = "";
        private String doorState = "";
        private double targetTemperatureC;
        private double displayTemperatureC;
        private double targetFoodProbeTemperatureC;
        private int runningTime;
        private NetworkInterface networkInterface = new NetworkInterface();
        private boolean cavityLight;
        private int targetDuration;
        private int startTime;
        private final Object[] alerts = new Object[0];
        private @Nullable Double displayFoodProbeTemperatureC;
        private int timeToEnd;

        public ApplianceInfo getApplianceInfo() {
            return applianceInfo;
        }

        public String getDoorState() {
            return doorState;
        }

        public String getRemoteControl() {
            return remoteControl;
        }

        public double getTargetTemperatureC() {
            return targetTemperatureC;
        }

        public double getDisplayTemperatureC() {
            return displayTemperatureC;
        }

        public double getTargetFoodProbeTemperatureC() {
            return targetFoodProbeTemperatureC;
        }

        public int getRunningTime() {
            return runningTime;
        }

        public String getProgram() {
            return program;
        }

        public String getApplianceState() {
            return applianceState;
        }

        public NetworkInterface getNetworkInterface() {
            return networkInterface;
        }

        public String getFoodProbeInsertionState() {
            return foodProbeInsertionState;
        }

        public boolean isCavityLight() {
            return cavityLight;
        }

        public String getWaterTankEmpty() {
            return waterTankEmpty;
        }

        public int getTargetDuration() {
            return targetDuration;
        }

        public int getStartTime() {
            return startTime;
        }

        public String getConnectivityState() {
            return connectivityState;
        }

        public Object[] getAlerts() {
            return alerts;
        }

        public @Nullable Double getDisplayFoodProbeTemperatureC() {
            return displayFoodProbeTemperatureC;
        }

        public int getTimeToEnd() {
            return timeToEnd;
        }

        public String getProcessPhase() {
            return processPhase;
        }
    }

    /**
     * Represents the basic appliance information section within the reported state.
     */
    @SuppressWarnings({ "FieldCanBeLocal", "FieldMayBeFinal", "CanBeFinal" })
    public static class ApplianceInfo {
        private String applianceType = "";
        private String capabilityHash = "";

        public String getApplianceType() {
            return applianceType;
        }

        public String getCapabilityHash() {
            return capabilityHash;
        }
    }

    /**
     * Represents the network interface and connectivity details of the appliance.
     */
    @SuppressWarnings({ "FieldCanBeLocal", "FieldMayBeFinal", "CanBeFinal" })
    public static class NetworkInterface {
        private String swVersion = "";
        private String otaState = "";
        private String linkQualityIndicator = "";
        private String niuSwUpdateCurrentDescription = "";
        private String swAncAndRevision = "";

        public String getSwVersion() {
            return swVersion;
        }

        public String getOtaState() {
            return otaState;
        }

        public String getLinkQualityIndicator() {
            return linkQualityIndicator;
        }

        public String getNiuSwUpdateCurrentDescription() {
            return niuSwUpdateCurrentDescription;
        }

        public String getSwAncAndRevision() {
            return swAncAndRevision;
        }
    }
}
