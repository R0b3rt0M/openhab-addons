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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.hon.internal.HonBindingConstants;
import org.openhab.binding.hon.internal.api.HonApiClient;
import org.openhab.binding.hon.internal.config.HonACConfiguration;
import org.openhab.binding.hon.internal.dto.HonACStateDTO;
import org.openhab.core.library.types.OnOffType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusInfo;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.ThingHandlerCallback;

/**
 * Unit tests and regression tests for {@link HonACHandler}.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonACHandlerTest {

    private final Thing thing = mock(Thing.class);
    private final Bridge bridge = mock(Bridge.class);
    private final HonBridgeHandler bridgeHandler = mock(HonBridgeHandler.class);
    private final HonApiClient apiClient = mock(HonApiClient.class);
    private final ThingHandlerCallback callback = mock(ThingHandlerCallback.class);

    private final ThingUID thingUID = new ThingUID("hon:air-conditioner:bridge:ac1");
    private final ThingUID bridgeUID = new ThingUID("hon:account:bridge");

    private @Nullable HonACHandler handler;

    @BeforeEach
    public void setUp() {
        when(thing.getUID()).thenReturn(thingUID);
        when(thing.getBridgeUID()).thenReturn(bridgeUID);
        when(bridge.getUID()).thenReturn(bridgeUID);
        when(bridge.getHandler()).thenReturn(bridgeHandler);
        when(bridge.getStatus()).thenReturn(ThingStatus.ONLINE);
        when(bridgeHandler.getApiClient()).thenReturn(apiClient);

        HonACConfiguration config = new HonACConfiguration();
        config.serialNumber = "AA-BB-CC-DD-EE-FF";
        when(thing.getConfiguration()).thenReturn(
                new org.openhab.core.config.core.Configuration(Map.of("serialNumber", "AA-BB-CC-DD-EE-FF")));

        handler = new HonACHandler(thing) {
            @Override
            public @Nullable Bridge getBridge() {
                return bridge;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T getConfigAs(Class<T> configurationClass) {
                if (configurationClass == HonACConfiguration.class) {
                    HonACConfiguration cfg = new HonACConfiguration();
                    cfg.serialNumber = "AA-BB-CC-DD-EE-FF";
                    return (T) cfg;
                }
                return super.getConfigAs(configurationClass);
            }
        };
        handler.setCallback(callback);
    }

    @AfterEach
    public void tearDown() {
        HonACHandler h = handler;
        if (h != null) {
            h.dispose();
        }
    }

    /**
     * REGRESSION TEST for BUG P0.1:
     * Asserts that on initial refresh (when lastKnownParameters is empty),
     * the handler does NOT return early, but populates parameters and updates channels.
     */
    @Test
    public void testInitialRefreshPopulatesStateAndChannels() {
        HonACHandler h = handler;
        assertNotNull(h);

        HonACStateDTO stateDTO = new HonACStateDTO();
        Map<String, Object> params = new HashMap<>();

        Map<String, Object> onOffMap = new HashMap<>();
        onOffMap.put("parNewVal", "1");
        params.put("onOffStatus", onOffMap);

        Map<String, Object> tempSelMap = new HashMap<>();
        tempSelMap.put("parNewVal", "21");
        params.put("tempSel", tempSelMap);

        params.put("machMode", "1");
        params.put("windSpeed", "2");

        stateDTO.parameters = params;

        when(apiClient.getDeviceState("AA-BB-CC-DD-EE-FF")).thenReturn(stateDTO);

        // Execute refresh
        h.refreshStatus();

        // Verify status became ONLINE
        verify(callback, atLeastOnce()).statusUpdated(eq(thing),
                argThat(info -> info.getStatus() == ThingStatus.ONLINE));

        // Verify channels were updated
        verify(callback).stateUpdated(eq(new ChannelUID(thingUID, HonBindingConstants.CHANNEL_POWER)),
                eq(OnOffType.ON));
        verify(callback).stateUpdated(eq(new ChannelUID(thingUID, HonBindingConstants.CHANNEL_TARGET_TEMPERATURE)),
                eq(new QuantityType<>(21.0, SIUnits.CELSIUS)));
    }

    @Test
    public void testBridgeOfflineStopsPollingAndSetsStatus() {
        HonACHandler h = handler;
        assertNotNull(h);

        h.bridgeStatusChanged(
                new ThingStatusInfo(ThingStatus.OFFLINE, org.openhab.core.thing.ThingStatusDetail.NONE, null));

        verify(callback, atLeastOnce()).statusUpdated(eq(thing), argThat(info -> info.getStatus() == ThingStatus.OFFLINE
                && info.getStatusDetail() == org.openhab.core.thing.ThingStatusDetail.BRIDGE_OFFLINE));
    }
}
