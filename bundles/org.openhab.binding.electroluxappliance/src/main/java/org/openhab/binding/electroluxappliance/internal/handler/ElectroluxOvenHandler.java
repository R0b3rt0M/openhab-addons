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
package org.openhab.binding.electroluxappliance.internal.handler;

import static org.openhab.binding.electroluxappliance.internal.ElectroluxApplianceBindingConstants.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.electroluxappliance.internal.api.ElectroluxGroupAPI;
import org.openhab.binding.electroluxappliance.internal.dto.ApplianceDTO;
import org.openhab.binding.electroluxappliance.internal.dto.OvenStateDTO;
import org.openhab.core.i18n.LocaleProvider;
import org.openhab.core.i18n.TranslationProvider;
import org.openhab.core.library.types.OnOffType;
import org.openhab.core.library.types.OpenClosedType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.library.unit.Units;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Channel;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.State;
import org.openhab.core.types.UnDefType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link OvenStateDTO} class defines the DTO for the Electrolux Ovens.
 *
 * @author R0b3rt0M - Initial contribution
 */

@NonNullByDefault
public class ElectroluxOvenHandler extends ElectroluxApplianceHandler {

    private final Logger logger = LoggerFactory.getLogger(ElectroluxOvenHandler.class);

    public ElectroluxOvenHandler(Thing thing, TranslationProvider translationProvider, LocaleProvider localeProvider) {
        super(thing, translationProvider, localeProvider);
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        if (command instanceof RefreshType) {
            super.handleCommand(channelUID, command);
            return;
        }

        final Bridge bridge = getBridge();
        if (bridge == null || !(bridge.getHandler() instanceof ElectroluxApplianceBridgeHandler bridgeHandler)) {
            logger.warn("Bridge handler is not available, cannot send command for channel {}", channelUID);
            return;
        }

        final @Nullable String serialNumber = (String) getThing().getConfiguration().get(PROPERTY_SERIAL_NUMBER);
        if (serialNumber == null || serialNumber.isBlank()) {
            logger.warn("Appliance serial number is missing in thing configuration. Cannot send command.");
            return;
        }

        final @Nullable ApplianceDTO dto = bridgeHandler.getElectroluxApplianceThings().get(serialNumber);
        if (dto == null) {
            logger.warn("Could not find appliance data for serial number {}. Cannot send command.", serialNumber);
            return;
        }
        final String applianceId = dto.getApplianceId();

        final @Nullable ElectroluxGroupAPI api = bridgeHandler.getElectroluxDeltaAPI();
        if (api == null) {
            logger.warn("API client not available. Cannot send command for channel {}", channelUID);
            return;
        }

        String channelId = channelUID.getId();
        logger.debug("Executing command {} for appliance {} on channel {}", command, applianceId, channelId);

        try {
            switch (channelId) {
                case "targetTemperature":
                    if (command instanceof QuantityType<?> qty) {
                        var convertedQty = qty.toUnit(SIUnits.CELSIUS);
                        if (convertedQty != null) {
                            api.setOvenTemperature(applianceId, convertedQty.toBigDecimal().doubleValue());
                        }
                    }
                    break;
                case CHANNEL_OVEN_PROGRAM:
                    if (command instanceof StringType) {
                        api.setOvenProgram(applianceId, command.toString());
                    }
                    break;
                case CHANNEL_OVEN_CAVITY_LIGHT:
                    if (command instanceof OnOffType) {
                        api.setOvenLight(applianceId, command == OnOffType.ON);
                    }
                    break;
                case CHANNEL_OVEN_EXECUTE_COMMAND:
                    if (command instanceof StringType) {
                        api.executeOvenCommand(applianceId, command.toString());
                    }
                    break;
                case CHANNEL_OVEN_TARGET_DURATION:
                    if (command instanceof QuantityType<?> qty) {
                        var convertedQty = qty.toUnit(Units.SECOND);
                        if (convertedQty != null) {
                            api.setOvenDuration(applianceId, convertedQty.toBigDecimal().intValue());
                        }
                    }
                    break;
                case CHANNEL_OVEN_TARGET_FOOD_PROBE_TEMPERATURE:
                    if (command instanceof QuantityType<?> qty) {
                        var convertedQty = qty.toUnit(SIUnits.CELSIUS);
                        if (convertedQty != null) {
                            api.setOvenFoodProbeTemperature(applianceId, convertedQty.toBigDecimal().doubleValue());
                        }
                    }
                    break;
            }
        } catch (Exception e) {
            logger.error("Failed to send command for channel {} to oven {}", channelId, applianceId, e);
        }
    }

    @Override
    public void update(@Nullable ApplianceDTO dto) {
        if (dto != null) {
            getThing().getChannels().stream().map(Channel::getUID).filter(this::isLinked).forEach(channelUID -> {
                State state = getValue(channelUID.getId(), dto);
                if (state != null) {
                    updateState(channelUID, state);
                }
            });
            if ("Connected".equalsIgnoreCase(dto.getApplianceState().getConnectionState())) {
                updateStatus(ThingStatus.ONLINE);
            } else {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                        getLocalizedText("error.electroluxappliance.appliance-not-connected"));
            }
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                    getLocalizedText("error.electroluxappliance.dto-is-null"));
        }
    }

    private @Nullable State getValue(String channelId, ApplianceDTO dto) {
        if (!(dto.getApplianceState() instanceof OvenStateDTO ovenState)) {
            logger.trace("DTO state is not an instance of OvenStateDTO for appliance {}",
                    dto.getApplianceInfo().getApplianceInfo().getSerialNumber());
            return null;
        }
        OvenStateDTO.Reported reported = ovenState.getProperties().getReported();

        return switch (channelId) {
            case "applianceState" -> new StringType(reported.getApplianceState());
            case "doorState" -> {
                String doorState = reported.getDoorState();
                yield "OPEN".equalsIgnoreCase(doorState) ? OpenClosedType.OPEN : OpenClosedType.CLOSED;
            }
            case "targetTemperature" -> new QuantityType<>(reported.getTargetTemperatureC(), SIUnits.CELSIUS);
            case "displayTemperature" -> new QuantityType<>(reported.getDisplayTemperatureC(), SIUnits.CELSIUS);
            case "remoteControl" -> new StringType(reported.getRemoteControl());
            case "timeToEnd" -> new QuantityType<>(reported.getTimeToEnd(), Units.SECOND);
            case "processPhase" -> new StringType(reported.getProcessPhase());
            case "alerts" -> new StringType(
                    Arrays.stream(reported.getAlerts()).map(Object::toString).collect(Collectors.joining(", ")));
            case CHANNEL_OVEN_PROGRAM -> new StringType(reported.getProgram());
            case CHANNEL_OVEN_CAVITY_LIGHT -> OnOffType.from(reported.isCavityLight());
            case CHANNEL_OVEN_RUNNING_TIME -> new QuantityType<>(reported.getRunningTime(), Units.SECOND);
            case CHANNEL_OVEN_TARGET_DURATION -> new QuantityType<>(reported.getTargetDuration(), Units.SECOND);
            case CHANNEL_OVEN_TARGET_FOOD_PROBE_TEMPERATURE ->
                new QuantityType<>(reported.getTargetFoodProbeTemperatureC(), SIUnits.CELSIUS);
            case CHANNEL_OVEN_FOOD_PROBE_STATE -> new StringType(reported.getFoodProbeInsertionState());
            case CHANNEL_OVEN_WATER_TANK -> new StringType(reported.getWaterTankEmpty());
            case CHANNEL_OVEN_DISPLAY_FOOD_PROBE_TEMPERATURE -> {
                // Data for displayFoodProbeTemperatureC is not provided by the current API response.
                final @Nullable Double temp = reported.getDisplayFoodProbeTemperatureC();
                yield temp != null ? new QuantityType<>(temp, SIUnits.CELSIUS) : UnDefType.UNDEF;
            }
            case CHANNEL_OVEN_EXECUTE_COMMAND -> null; // Command-only channel
            default -> UnDefType.UNDEF;
        };
    }

    @Override
    public Map<String, String> refreshProperties() {
        Map<String, String> properties = new HashMap<>();
        final Bridge bridge = getBridge();
        if (bridge != null && bridge.getHandler() instanceof ElectroluxApplianceBridgeHandler bridgeHandler) {
            final @Nullable String serialNumber = (String) getThing().getConfiguration().get(PROPERTY_SERIAL_NUMBER);
            ApplianceDTO dto = bridgeHandler.getElectroluxApplianceThings().get(serialNumber);
            if (dto != null) {
                var applianceInfo = dto.getApplianceInfo().getApplianceInfo();
                properties.put(Thing.PROPERTY_VENDOR, applianceInfo.getBrand());
                properties.put(PROPERTY_DEVICE, applianceInfo.getDeviceType());
                properties.put(Thing.PROPERTY_MODEL_ID, applianceInfo.getModel());
                properties.put(Thing.PROPERTY_SERIAL_NUMBER, applianceInfo.getSerialNumber());

                if (dto.getApplianceState() instanceof OvenStateDTO ovenState) {
                    properties.put(Thing.PROPERTY_FIRMWARE_VERSION,
                            ovenState.getProperties().getReported().getNetworkInterface().getSwVersion());
                }
            }
        }
        return properties;
    }
}
