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

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.electroluxappliance.internal.ElectroluxApplianceConfiguration;
import org.openhab.binding.electroluxappliance.internal.api.ElectroluxGroupAPI;
import org.openhab.binding.electroluxappliance.internal.dto.ApplianceDTO;
import org.openhab.binding.electroluxappliance.internal.dto.ApplianceStateDTO;
import org.openhab.binding.electroluxappliance.internal.dto.OvenStateDTO;
import org.openhab.binding.electroluxappliance.internal.dto.ReportedDTO;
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
 * The {@link ElectroluxOvenHandler} is responsible for handling commands and updating the state of an Electrolux Oven.
 *
 * @author Roberto - Initial contribution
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
            return;
        }

        ElectroluxGroupAPI api = getElectroluxGroupAPI();
        if (api == null) {
            logger.warn("API client not available. Cannot send command for channel {}", channelUID.getId());
            return;
        }

        String applianceId = getConfigAs(ElectroluxApplianceConfiguration.class).getSerialNumber();
        String channelId = channelUID.getId();

        try {
            if (CHANNEL_OVEN_TARGET_TEMPERATURE.equals(channelId) && command instanceof QuantityType) {
                api.setOvenTemperature(applianceId, ((QuantityType<?>) command).doubleValue());
            } else if (CHANNEL_PROGRAM.equals(channelId) && command instanceof StringType) {
                api.setOvenProgram(applianceId, command.toString());
            } else if (CHANNEL_CAVITY_LIGHT.equals(channelId) && command instanceof OnOffType) {
                api.setOvenLight(applianceId, command == OnOffType.ON);
            } else if (CHANNEL_EXECUTE_COMMAND.equals(channelId) && command instanceof StringType) {
                api.executeOvenCommand(applianceId, command.toString());
            } else if (CHANNEL_TARGET_DURATION.equals(channelId) && command instanceof QuantityType) {
                api.setOvenDuration(applianceId, ((QuantityType<?>) command).intValue());
            } else if (CHANNEL_FOOD_PROBE_TEMPERATURE.equals(channelId) && command instanceof QuantityType) {
                api.setOvenFoodProbeTemperature(applianceId, ((QuantityType<?>) command).doubleValue());
            }
        } catch (Exception e) {
            logger.error("Failed to send command for channel {} to oven", channelId, e);
        }
    }

    @Override
    public void update(@Nullable ApplianceDTO dto) {
        logger.debug("OvenHandler update method called. DTO is: {}", dto);

        if (dto != null && "connected".equalsIgnoreCase(dto.getApplianceState().getConnectionState())) {
            updateStatus(ThingStatus.ONLINE);

            getThing().getChannels().stream().map(Channel::getUID).filter(this::isLinked).forEach(channelUID -> {
                State state = getValue(channelUID.getId(), dto);
                logger.trace("Updating channel {} with state {}", channelUID, state);
                updateState(channelUID, state);
            });
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                    "Appliance data (DTO) is null or not connected");
        }
    }

    private State getValue(String channelId, ApplianceDTO dto) {
        // Controlliamo che l'oggetto di stato esista e sia del tipo corretto (OvenStateDTO)
        ApplianceStateDTO applianceState = dto.getApplianceState();
        if (!(applianceState instanceof OvenStateDTO ovenState)) {
            return UnDefType.UNDEF;
        }

        if (ovenState.getProperties() == null || ovenState.getProperties().getReported() == null) {
            return UnDefType.UNDEF;
        }

        ReportedDTO state = ovenState.getProperties().getReported();

        switch (channelId) {
            case CHANNEL_APPLIANCE_STATE:
                return state.getApplianceState() == null ? UnDefType.NULL : new StringType(state.getApplianceState());
            case CHANNEL_DOOR_STATE:
                final @Nullable String doorState = state.getDoorState();
                logger.debug("Checking doorState. Value from DTO is: '{}'", doorState);
                if ("OPEN".equalsIgnoreCase(doorState)) {
                    return "OPEN".equals(doorState) ? OpenClosedType.OPEN : OpenClosedType.CLOSED;
                } else if ("CLOSED".equalsIgnoreCase(doorState)) {
                    return OpenClosedType.CLOSED;
                }
                return UnDefType.NULL;
            case CHANNEL_PROGRAM:
                return state.getProgram() == null ? UnDefType.NULL : new StringType(state.getProgram());
            case CHANNEL_OVEN_TARGET_TEMPERATURE:
                final @Nullable Double targetTemp = state.getTargetTemperatureC();
                if (targetTemp != null) {
                    return new QuantityType<>(targetTemp, SIUnits.CELSIUS);
                }
                return UnDefType.NULL;
            case CHANNEL_DISPLAY_TEMPERATURE:
                final @Nullable Double displayTemp = state.getDisplayTemperatureC();
                if (displayTemp != null) {
                    return new QuantityType<>(displayTemp, SIUnits.CELSIUS);
                }
                return UnDefType.NULL;
            case CHANNEL_CAVITY_LIGHT:
                return state.getCavityLight() == null ? UnDefType.NULL : OnOffType.from(state.getCavityLight());
            case CHANNEL_RUNNING_TIME:
                final @Nullable Integer runningTime = state.getRunningTime();
                if (runningTime != null) {
                    return new QuantityType<>(runningTime, Units.SECOND);
                }
                return UnDefType.NULL;
            case CHANNEL_TARGET_DURATION:
                final @Nullable Integer duration = state.getTargetDuration();
                if (duration != null) {
                    return new QuantityType<>(duration, Units.SECOND);
                }
                return UnDefType.NULL;
            case CHANNEL_FOOD_PROBE_TEMPERATURE:
                final @Nullable Double probeTemp = state.getTargetFoodProbeTemperatureC();
                if (probeTemp != null) {
                    return new QuantityType<>(probeTemp, SIUnits.CELSIUS);
                }
                return UnDefType.NULL;
            case CHANNEL_WATER_TANK:
                return state.getWaterTankEmpty() == null ? UnDefType.NULL : new StringType(state.getWaterTankEmpty());
            default:
                return UnDefType.UNDEF;
        }
    }

    @Override
    public Map<String, String> refreshProperties() {
        Map<String, String> properties = new HashMap<>();

        final Bridge bridge = getBridge();
        if (bridge != null && bridge.getHandler() instanceof ElectroluxApplianceBridgeHandler bridgeHandler) {
            ApplianceDTO dto = bridgeHandler.getElectroluxApplianceThings()
                    .get(getConfigAs(ElectroluxApplianceConfiguration.class).getSerialNumber());
            if (dto != null) {
                var applianceInfo = dto.getApplianceInfo().getApplianceInfo();

                properties.put(Thing.PROPERTY_VENDOR, applianceInfo.getBrand());
                properties.put(Thing.PROPERTY_MODEL_ID, applianceInfo.getModel());
                properties.put(Thing.PROPERTY_SERIAL_NUMBER, applianceInfo.getSerialNumber());

                if (dto.getProperties() != null && dto.getProperties().getReported() != null
                        && dto.getProperties().getReported().getNetworkInterface() != null) {

                    final @Nullable String swVersion = dto.getProperties().getReported().getNetworkInterface()
                            .getSwVersion();
                    if (swVersion != null) {
                        properties.put(Thing.PROPERTY_FIRMWARE_VERSION, swVersion);
                    }
                }
            }
        }
        return properties;
    }
}
