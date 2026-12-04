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
package org.openhab.binding.hon.internal.handler;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.hon.internal.HonBindingConstants;
import org.openhab.binding.hon.internal.api.HonApiClient;
import org.openhab.binding.hon.internal.config.HonACConfiguration;
import org.openhab.binding.hon.internal.dto.HonACStateDTO;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.library.types.OnOffType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingStatusInfo;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.types.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link HonACHandler} handles communication with a specific Haier hOn Air Conditioner.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonACHandler extends BaseThingHandler {

    private static final long DEFAULT_REFRESH_INTERVAL_SECONDS = 300L;
    private static final int MAX_CONSECUTIVE_ERRORS = 3;

    private final Logger logger = LoggerFactory.getLogger(HonACHandler.class);
    private final Map<String, Object> lastKnownParameters = new HashMap<>();

    private @Nullable ScheduledFuture<?> pollJob;
    private int consecutiveErrors = 0;

    public HonACHandler(Thing thing) {
        super(thing);
    }

    @Override
    public void initialize() {
        logger.debug("Initializing hOn AC Handler for '{}'", getThing().getLabel());
        Bridge bridge = getBridge();
        if (bridge != null && bridge.getStatus() == ThingStatus.ONLINE) {
            startPolling();
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
        }
    }

    @Override
    public void bridgeStatusChanged(ThingStatusInfo bridgeStatusInfo) {
        if (bridgeStatusInfo.getStatus() == ThingStatus.ONLINE) {
            logger.debug("Bridge is now ONLINE, starting AC polling.");
            startPolling();
        } else {
            logger.debug("Bridge went OFFLINE, stopping AC polling.");
            stopPolling();
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
        }
    }

    private synchronized void startPolling() {
        stopPolling();
        pollJob = scheduler.scheduleWithFixedDelay(this::refreshStatus, 2L, DEFAULT_REFRESH_INTERVAL_SECONDS,
                TimeUnit.SECONDS);
    }

    private synchronized void stopPolling() {
        ScheduledFuture<?> job = pollJob;
        if (job != null) {
            job.cancel(true);
            pollJob = null;
        }
    }

    @Override
    public void dispose() {
        stopPolling();
        synchronized (lastKnownParameters) {
            lastKnownParameters.clear();
        }
        super.dispose();
    }

    public void refreshStatus() {
        HonBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_UNINITIALIZED);
            return;
        }

        HonApiClient apiClient = bridgeHandler.getApiClient();
        String serialNumber = getConfigAs(HonACConfiguration.class).serialNumber;
        if (apiClient == null || serialNumber == null || serialNumber.isBlank()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "API client or Serial Number missing.");
            return;
        }

        String macAddress = serialNumber.replace(':', '-');
        logger.debug("Refreshing status for AC {}", macAddress);
        HonACStateDTO state = apiClient.getDeviceState(macAddress);

        if (state != null && state.parameters != null) {
            consecutiveErrors = 0;
            updateStatus(ThingStatus.ONLINE);

            Map<String, Object> flatParams = state.getFlatParameters();
            synchronized (lastKnownParameters) {
                lastKnownParameters.clear();
                lastKnownParameters.putAll(flatParams);
            }

            String onOff = state.getOnOff();
            if (onOff != null) {
                updateState(HonBindingConstants.CHANNEL_POWER, "1".equals(onOff) ? OnOffType.ON : OnOffType.OFF);
            }

            String acMode = state.getAcMode();
            if (acMode != null) {
                updateState(HonBindingConstants.CHANNEL_MODE, new StringType(acMode));
            }

            String tempSel = state.getTempSel();
            if (tempSel != null) {
                try {
                    updateState(HonBindingConstants.CHANNEL_TARGET_TEMPERATURE,
                            new QuantityType<>(Double.parseDouble(tempSel), SIUnits.CELSIUS));
                } catch (NumberFormatException e) {
                    logger.warn("Could not parse target temperature value: {}", tempSel);
                }
            }

            String windSpeed = state.getWindSpeed();
            if (windSpeed != null) {
                updateState(HonBindingConstants.CHANNEL_FAN_SPEED, new StringType(windSpeed));
            }

            String tempAmb = state.getTempAmb();
            if (tempAmb != null) {
                try {
                    updateState(HonBindingConstants.CHANNEL_AMBIENT_TEMPERATURE,
                            new QuantityType<>(Double.parseDouble(tempAmb), SIUnits.CELSIUS));
                } catch (NumberFormatException e) {
                    logger.warn("Could not parse ambient temperature value: {}", tempAmb);
                }
            }

            String healthMode = state.getHealthMode();
            if (healthMode != null) {
                updateState(HonBindingConstants.CHANNEL_HEALTH_MODE,
                        "1".equals(healthMode) ? OnOffType.ON : OnOffType.OFF);
            }

            String windDirectionVertical = state.getWindDirectionVertical();
            if (windDirectionVertical != null) {
                updateState(HonBindingConstants.CHANNEL_WIND_DIRECTION_VERTICAL, new StringType(windDirectionVertical));
            }

            String windDirectionHorizontal = state.getWindDirectionHorizontal();
            if (windDirectionHorizontal != null) {
                updateState(HonBindingConstants.CHANNEL_WIND_DIRECTION_HORIZONTAL,
                        new StringType(windDirectionHorizontal));
            }

            String ecoMode = state.getEcoMode();
            if (ecoMode != null) {
                updateState(HonBindingConstants.CHANNEL_ECO_MODE, "1".equals(ecoMode) ? OnOffType.ON : OnOffType.OFF);
            }

            String rapidMode = state.getRapidMode();
            if (rapidMode != null) {
                updateState(HonBindingConstants.CHANNEL_RAPID_MODE,
                        "1".equals(rapidMode) ? OnOffType.ON : OnOffType.OFF);
            }
        } else {
            consecutiveErrors++;
            if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                        "Failed to fetch device state from API.");
            } else {
                logger.debug("Transient error fetching state for AC {} ({}/{})", macAddress, consecutiveErrors,
                        MAX_CONSECUTIVE_ERRORS);
            }
        }
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        scheduler.execute(() -> processCommand(channelUID, command));
    }

    private void processCommand(ChannelUID channelUID, Command command) {
        HonBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            logger.warn("Cannot handle command: Bridge handler is not available.");
            return;
        }

        HonApiClient apiClient = bridgeHandler.getApiClient();
        String serialNumber = getConfigAs(HonACConfiguration.class).serialNumber;
        if (apiClient == null || serialNumber == null || serialNumber.isBlank()) {
            logger.warn("Cannot handle command: API client or Serial Number is not available.");
            return;
        }

        String macAddress = serialNumber.replace(':', '-');
        Map<String, Object> newParameters = new HashMap<>();

        synchronized (lastKnownParameters) {
            if (lastKnownParameters.isEmpty()) {
                logger.warn("Cannot send command, current AC state is not yet loaded. Please wait for initial poll.");
                return;
            }
            newParameters.putAll(lastKnownParameters);
        }

        boolean commandProcessed = true;
        String channelId = channelUID.getId();

        switch (channelId) {
            case HonBindingConstants.CHANNEL_POWER:
                newParameters.put(HonBindingConstants.PARAM_ON_OFF, command == OnOffType.ON ? "1" : "0");
                break;
            case HonBindingConstants.CHANNEL_MODE:
                newParameters.put(HonBindingConstants.PARAM_MACH_MODE, command.toString());
                break;
            case HonBindingConstants.CHANNEL_TARGET_TEMPERATURE:
                if (command instanceof QuantityType<?> quantity) {
                    newParameters.put(HonBindingConstants.PARAM_TEMP_SEL, quantity.toUnit(SIUnits.CELSIUS).intValue());
                } else if (command instanceof DecimalType decimal) {
                    newParameters.put(HonBindingConstants.PARAM_TEMP_SEL, decimal.intValue());
                } else {
                    commandProcessed = false;
                }
                break;
            case HonBindingConstants.CHANNEL_FAN_SPEED:
                newParameters.put(HonBindingConstants.PARAM_WIND_SPEED, command.toString());
                break;
            case HonBindingConstants.CHANNEL_HEALTH_MODE:
                newParameters.put(HonBindingConstants.PARAM_HEALTH_MODE, command == OnOffType.ON ? "1" : "0");
                break;
            case HonBindingConstants.CHANNEL_WIND_DIRECTION_VERTICAL:
                newParameters.put(HonBindingConstants.PARAM_WIND_DIR_VERT, command.toString());
                break;
            case HonBindingConstants.CHANNEL_WIND_DIRECTION_HORIZONTAL:
                newParameters.put(HonBindingConstants.PARAM_WIND_DIR_HORIZ, command.toString());
                break;
            case HonBindingConstants.CHANNEL_ECO_MODE:
                newParameters.put(HonBindingConstants.PARAM_ECHO_STATUS, command == OnOffType.ON ? "1" : "0");
                break;
            case HonBindingConstants.CHANNEL_RAPID_MODE:
                newParameters.put(HonBindingConstants.PARAM_RAPID_MODE, command == OnOffType.ON ? "1" : "0");
                break;
            default:
                commandProcessed = false;
                logger.debug("Command for unhandled channel {} received: {}", channelId, command);
                break;
        }

        if (commandProcessed) {
            boolean sent = apiClient.sendCommand(macAddress, HonBindingConstants.COMMAND_START_PROGRAM,
                    HonBindingConstants.PROGRAM_AC_SIMPLE_START, newParameters);
            if (sent) {
                synchronized (lastKnownParameters) {
                    lastKnownParameters.putAll(newParameters);
                }
                scheduler.schedule(this::refreshStatus, 3L, TimeUnit.SECONDS);
            } else {
                logger.warn("Failed to send command to AC {}", macAddress);
            }
        }
    }

    private @Nullable HonBridgeHandler getBridgeHandler() {
        Bridge bridge = getBridge();
        if (bridge == null) {
            logger.warn("Bridge is not available.");
            return null;
        }
        if (bridge.getHandler() instanceof HonBridgeHandler handler) {
            return handler;
        }
        logger.warn("Required bridge handler is not of type HonBridgeHandler.");
        return null;
    }
}
