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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.hon.internal.config.HonBridgeConfiguration;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.ThingHandlerCallback;

/**
 * Unit tests for {@link HonBridgeHandler}.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonBridgeHandlerTest {

    private final Bridge bridge = mock(Bridge.class);
    private final HttpClientFactory httpClientFactory = mock(HttpClientFactory.class);
    private final HttpClient httpClient = mock(HttpClient.class);
    private final ThingHandlerCallback callback = mock(ThingHandlerCallback.class);
    private final ThingUID bridgeUID = new ThingUID("hon:account:bridge");

    private @Nullable HonBridgeHandler handler;

    @BeforeEach
    public void setUp() {
        when(bridge.getUID()).thenReturn(bridgeUID);
        when(httpClientFactory.getCommonHttpClient()).thenReturn(httpClient);
    }

    @AfterEach
    public void tearDown() {
        HonBridgeHandler h = handler;
        if (h != null) {
            h.dispose();
        }
    }

    @Test
    public void testMissingCredentialsSetsConfigurationError() {
        HonBridgeHandler h = new HonBridgeHandler(bridge, httpClientFactory) {
            @Override
            @SuppressWarnings("unchecked")
            public <T> T getConfigAs(Class<T> configurationClass) {
                HonBridgeConfiguration cfg = new HonBridgeConfiguration();
                cfg.username = null;
                cfg.password = null;
                return (T) cfg;
            }
        };
        handler = h;
        h.setCallback(callback);

        h.initialize();

        verify(callback).statusUpdated(eq(bridge), argThat(info -> info.getStatus() == ThingStatus.OFFLINE
                && info.getStatusDetail() == ThingStatusDetail.CONFIGURATION_ERROR));
    }

    @Test
    public void testDisposeCleansUpResources() {
        HonBridgeHandler h = new HonBridgeHandler(bridge, httpClientFactory) {
            @Override
            @SuppressWarnings("unchecked")
            public <T> T getConfigAs(Class<T> configurationClass) {
                HonBridgeConfiguration cfg = new HonBridgeConfiguration();
                cfg.username = "user@example.com";
                cfg.password = "secret";
                return (T) cfg;
            }
        };
        handler = h;
        h.setCallback(callback);

        h.initialize();
        assertNotNull(h.getApiClient());

        h.dispose();
        assertNull(h.getApiClient());
    }
}
