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
package org.openhab.binding.hon.internal.api;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.openhab.binding.hon.internal.dto.HonACStateDTO;

/**
 * Unit tests for {@link HonApiClient} and state extraction.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonApiClientTest {

    @Test
    public void testFlatParametersExtraction() {
        HonACStateDTO stateDTO = new HonACStateDTO();
        Map<String, Object> params = new HashMap<>();

        Map<String, Object> onOffNested = new HashMap<>();
        onOffNested.put("parNewVal", "1");
        onOffNested.put("lastUpdate", "2026-09-08T00:00:00Z");
        params.put("onOffStatus", onOffNested);

        Map<String, Object> tempSelNested = new HashMap<>();
        tempSelNested.put("parNewVal", "24");
        params.put("tempSel", tempSelNested);

        params.put("machMode", "1");

        stateDTO.parameters = params;

        Map<String, Object> flatParams = stateDTO.getFlatParameters();
        assertEquals("1", flatParams.get("onOffStatus"));
        assertEquals("24", flatParams.get("tempSel"));
        assertEquals("1", flatParams.get("machMode"));

        assertEquals("1", stateDTO.getOnOff());
        assertEquals("24", stateDTO.getTempSel());
        assertEquals("1", stateDTO.getAcMode());
    }

    @Test
    public void testFlatParametersEmptyWhenNull() {
        HonACStateDTO stateDTO = new HonACStateDTO();
        stateDTO.parameters = null;

        Map<String, Object> flatParams = stateDTO.getFlatParameters();
        assertNotNull(flatParams);
        assertTrue(flatParams.isEmpty());
        assertNull(stateDTO.getOnOff());
    }
}
