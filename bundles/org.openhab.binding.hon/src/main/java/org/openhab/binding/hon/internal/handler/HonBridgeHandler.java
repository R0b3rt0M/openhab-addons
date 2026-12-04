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

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.openhab.binding.hon.internal.api.HonApiClient;
import org.openhab.binding.hon.internal.config.HonBridgeConfiguration;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.types.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link HonBridgeHandler} represents the hOn cloud account bridge.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonBridgeHandler extends BaseBridgeHandler {

    private static final long AUTH_REFRESH_INTERVAL_MINUTES = 50L;

    private final Logger logger = LoggerFactory.getLogger(HonBridgeHandler.class);
    private final HttpClient httpClient;
    private @Nullable HonApiClient apiClient;
    private @Nullable ScheduledFuture<?> authJob;

    public HonBridgeHandler(Bridge bridge, HttpClientFactory httpClientFactory) {
        super(bridge);
        this.httpClient = httpClientFactory.getCommonHttpClient();
    }

    @Override
    public void initialize() {
        logger.debug("Initializing hOn Bridge Handler for '{}'", getThing().getUID());
        HonBridgeConfiguration config = getConfigAs(HonBridgeConfiguration.class);
        String username = config.username;
        String password = config.password;

        if (username != null && !username.isBlank() && password != null && !password.isBlank()) {
            HonApiClient client = new HonApiClient(username, password, httpClient);
            this.apiClient = client;

            authJob = scheduler.scheduleWithFixedDelay(() -> {
                try {
                    if (client.authenticate()) {
                        updateStatus(ThingStatus.ONLINE);
                        logger.debug("hOn Bridge is ONLINE.");
                    } else {
                        updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                                "hOn authentication failed.");
                    }
                } catch (Exception e) {
                    logger.warn("Exception during bridge authentication task: {}", e.getMessage());
                    updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR, e.getMessage());
                }
            }, 0L, AUTH_REFRESH_INTERVAL_MINUTES, TimeUnit.MINUTES);
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "Username and password are required.");
        }
    }

    @Override
    public void dispose() {
        ScheduledFuture<?> job = authJob;
        if (job != null) {
            job.cancel(true);
            authJob = null;
        }
        apiClient = null;
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // Bridge currently has no controllable channels
    }

    public @Nullable HonApiClient getApiClient() {
        return apiClient;
    }
}
