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

import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.ContentResponse;
import org.eclipse.jetty.client.api.Request;
import org.eclipse.jetty.client.util.StringContentProvider;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.http.HttpMethod;
import org.eclipse.jetty.http.HttpStatus;
import org.openhab.binding.hon.internal.dto.HonACStateDTO;
import org.openhab.binding.hon.internal.dto.HonApplianceDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

/**
 * REST and CIAM HTTP client for communicating with Haier hOn cloud services.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonApiClient {

    private static final String CIAM_AUTHORIZE_URL = "https://api-iot.he.services/ciam/authorize";
    private static final String CIAM_TOKEN_URL = "https://api-iot.he.services/ciam/token";
    private static final String APPLIANCE_URL = "https://api-iot.he.services/commands/v1/appliance";
    private static final String CONTEXT_URL = "https://api-iot.he.services/commands/v1/context";
    private static final String SEND_URL = "https://api-iot.he.services/commands/v1/send";

    private static final String CODE_CHALLENGE = "TnIEIZksPeyOUFx9VpvqsDBgudeP_4H9TII2ULZTSds";
    private static final String CODE_VERIFIER = "BvoTOlEFyF9YL72fPWuxBk9wsO3nU2i5t7iFPtdaTLw9uMuFKMpxnupuYjfhsSOBV2KK2Fxtsdmtya4v9RXQ96UK06uQxsKCvJYrw6shwlkDBG9jRy52JWhpuQAHwBEJ";

    private static final int AUTH_TIMEOUT_SECONDS = 15;
    private static final int REQUEST_TIMEOUT_SECONDS = 10;

    private final Logger logger = LoggerFactory.getLogger(HonApiClient.class);
    private final Gson gson = new Gson();
    private final String username;
    private final String password;
    private final HttpClient httpClient;
    private final String mobileId;

    private final Object authLock = new Object();
    private volatile String cognitoToken = "";
    private volatile String idToken = "";

    public HonApiClient(String username, String password, HttpClient httpClient) {
        this.username = username;
        this.password = password;
        this.httpClient = httpClient;
        this.mobileId = UUID.nameUUIDFromBytes(username.getBytes(StandardCharsets.UTF_8)).toString().replace("-", "")
                .substring(0, 16);
    }

    /**
     * Authenticates against the hOn CIAM service to acquire Cognito tokens.
     * Thread-safe and protected against concurrent re-authentication calls.
     *
     * @return true if authentication succeeded, false otherwise
     */
    public boolean authenticate() {
        synchronized (authLock) {
            logger.debug("Starting hOn CIAM 2-step authentication for user '{}'", username);
            try {
                String sessionId = getSessionId();
                if (sessionId.isEmpty()) {
                    logger.warn("Step 1 (ciam/authorize) failed to retrieve a session ID.");
                    return false;
                }
                if (!exchangeSessionForTokens(sessionId)) {
                    logger.warn("Step 2 (ciam/token) failed to exchange session for Cognito tokens.");
                    return false;
                }
                logger.debug("hOn authentication successful.");
                return true;
            } catch (Exception e) {
                logger.warn("Exception during hOn authentication: {}", e.getMessage());
                return false;
            }
        }
    }

    public boolean isAuthenticated() {
        return !cognitoToken.isEmpty() && !idToken.isEmpty();
    }

    private String getSessionId() throws Exception {
        String encodedUsername = URLEncoder.encode(username, StandardCharsets.UTF_8);
        String encodedPassword = URLEncoder.encode(password, StandardCharsets.UTF_8);
        String url = String.format("%s?username=%s&password=%s&code_challenge=%s", CIAM_AUTHORIZE_URL, encodedUsername,
                encodedPassword, CODE_CHALLENGE);

        Request request = httpClient.newRequest(url).method(HttpMethod.GET).timeout(AUTH_TIMEOUT_SECONDS,
                TimeUnit.SECONDS);
        ContentResponse response = request.send();

        if (response.getStatus() != HttpStatus.OK_200) {
            logger.warn("Failed to get session_id. HTTP Status: {}", response.getStatus());
            return "";
        }

        String responseBody = response.getContentAsString();
        JsonElement root = JsonParser.parseString(responseBody);
        if (root.isJsonObject() && root.getAsJsonObject().has("session_id")) {
            return root.getAsJsonObject().get("session_id").getAsString();
        }
        return "";
    }

    private boolean exchangeSessionForTokens(String sessionId) throws Exception {
        JsonObject payload = new JsonObject();
        payload.addProperty("session_id", sessionId);
        payload.addProperty("code_verifier", CODE_VERIFIER);

        Request request = httpClient.newRequest(CIAM_TOKEN_URL).method(HttpMethod.POST)
                .header(HttpHeader.CONTENT_TYPE, "application/json").timeout(AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .content(new StringContentProvider(gson.toJson(payload), StandardCharsets.UTF_8));
        ContentResponse response = request.send();

        if (response.getStatus() != HttpStatus.OK_200) {
            logger.warn("Failed to exchange session for tokens. HTTP Status: {}", response.getStatus());
            return false;
        }

        String responseBody = response.getContentAsString();
        JsonElement root = JsonParser.parseString(responseBody);
        if (root.isJsonObject() && root.getAsJsonObject().has("tokens")) {
            JsonObject tokens = root.getAsJsonObject().getAsJsonObject("tokens");
            if (tokens.has("cognito_token") && tokens.has("id_token")) {
                this.cognitoToken = tokens.get("cognito_token").getAsString();
                this.idToken = tokens.get("id_token").getAsString();
                return !cognitoToken.isEmpty() && !idToken.isEmpty();
            }
        }
        return false;
    }

    /**
     * Fetches the registered appliances from the hOn cloud with single-retry on 401.
     *
     * @return a list of appliances, or empty list on failure
     */
    public List<HonApplianceDTO> getAppliances() {
        return fetchAppliancesInternal(true);
    }

    private List<HonApplianceDTO> fetchAppliancesInternal(boolean allowRetry) {
        if (!isAuthenticated() && !authenticate()) {
            return Collections.emptyList();
        }

        try {
            Request request = httpClient.newRequest(APPLIANCE_URL).method(HttpMethod.GET)
                    .header("cognito-token", cognitoToken).header("id-token", idToken)
                    .timeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            ContentResponse response = request.send();

            if (response.getStatus() == HttpStatus.UNAUTHORIZED_401 && allowRetry) {
                logger.debug("Received 401 fetching appliances. Attempting token re-authentication.");
                if (authenticate()) {
                    return fetchAppliancesInternal(false);
                }
            }

            if (response.getStatus() != HttpStatus.OK_200) {
                logger.warn("Failed to get appliance list. HTTP status: {}", response.getStatus());
                return Collections.emptyList();
            }

            JsonObject root = JsonParser.parseString(response.getContentAsString()).getAsJsonObject();
            if (root.has("payload") && root.getAsJsonObject("payload").has("appliances")) {
                JsonArray appliancesJson = root.getAsJsonObject("payload").getAsJsonArray("appliances");
                HonApplianceDTO[] appliances = gson.fromJson(appliancesJson, HonApplianceDTO[].class);
                return appliances != null ? Arrays.asList(appliances) : Collections.emptyList();
            }
        } catch (Exception e) {
            logger.warn("Exception while fetching appliances: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    /**
     * Fetches the detailed AC state shadow from the hOn cloud with single-retry on 401.
     *
     * @param macAddress the MAC address of the air conditioner
     * @return the device state DTO, or null on failure
     */
    public @Nullable HonACStateDTO getDeviceState(String macAddress) {
        return fetchDeviceStateInternal(macAddress, true);
    }

    private @Nullable HonACStateDTO fetchDeviceStateInternal(String macAddress, boolean allowRetry) {
        if (!isAuthenticated() && !authenticate()) {
            return null;
        }

        try {
            Request request = httpClient.newRequest(CONTEXT_URL).method(HttpMethod.GET)
                    .header("cognito-token", cognitoToken).header("id-token", idToken).param("macAddress", macAddress)
                    .param("applianceType", "AC").param("category", "CYCLE")
                    .timeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            ContentResponse response = request.send();

            if (response.getStatus() == HttpStatus.UNAUTHORIZED_401 && allowRetry) {
                logger.debug("Received 401 fetching device state for {}. Attempting re-authentication.", macAddress);
                if (authenticate()) {
                    return fetchDeviceStateInternal(macAddress, false);
                }
            }

            if (response.getStatus() != HttpStatus.OK_200) {
                logger.warn("Failed to get device state for {}. HTTP status: {}", macAddress, response.getStatus());
                return null;
            }

            JsonObject root = JsonParser.parseString(response.getContentAsString()).getAsJsonObject();
            if (root.has("payload")) {
                JsonObject payload = root.getAsJsonObject("payload");
                if (payload.has("shadow") && payload.getAsJsonObject("shadow").has("parameters")) {
                    JsonObject parametersJson = payload.getAsJsonObject("shadow").getAsJsonObject("parameters");
                    HonACStateDTO stateDto = new HonACStateDTO();
                    Type type = new TypeToken<Map<String, Object>>() {
                    }.getType();
                    Map<String, Object> parsedParams = gson.fromJson(parametersJson, type);
                    stateDto.parameters = parsedParams != null ? parsedParams : new HashMap<>();
                    return stateDto;
                }
            }
        } catch (Exception e) {
            logger.warn("Exception while fetching device state for {}: {}", macAddress, e.getMessage());
        }
        return null;
    }

    /**
     * Sends a command to the hOn AC appliance with single-retry on 401.
     *
     * @param macAddress the MAC address of the AC
     * @param commandName the command name (e.g. startProgram)
     * @param programName the program name (e.g. PROGRAMS.AC.IOT_SIMPLE_START)
     * @param parameters the flattened map of parameters
     * @return true if command was acknowledged successfully (resultCode 0), false otherwise
     */
    public boolean sendCommand(String macAddress, String commandName, String programName,
            Map<String, Object> parameters) {
        return sendCommandInternal(macAddress, commandName, programName, parameters, true);
    }

    private boolean sendCommandInternal(String macAddress, String commandName, String programName,
            Map<String, Object> parameters, boolean allowRetry) {
        if (!isAuthenticated() && !authenticate()) {
            logger.warn("Cannot send command, authentication tokens are missing.");
            return false;
        }

        try {
            JsonObject payload = new JsonObject();
            payload.addProperty("macAddress", macAddress);
            payload.addProperty("commandName", commandName);
            payload.addProperty("programName", programName);
            payload.addProperty("applianceType", "AC");
            payload.addProperty("transactionId", macAddress + "_" + System.currentTimeMillis());
            payload.addProperty("timestamp", Instant.now().toString());
            payload.add("parameters", gson.toJsonTree(parameters));
            payload.add("applianceOptions", new JsonObject());
            payload.add("ancillaryParameters", new JsonObject());

            JsonObject attributes = new JsonObject();
            attributes.addProperty("channel", "mobileApp");
            attributes.addProperty("origin", "standardProgram");
            payload.add("attributes", attributes);

            JsonObject device = new JsonObject();
            device.addProperty("appVersion", "2.22.5");
            device.addProperty("deviceModel", "SNE");
            device.addProperty("osVersion", "29");
            device.addProperty("mobileId", mobileId);
            device.addProperty("mobileOs", "android");
            payload.add("device", device);

            Request request = httpClient.newRequest(SEND_URL).method(HttpMethod.POST)
                    .header("cognito-token", cognitoToken).header("id-token", idToken)
                    .header(HttpHeader.CONTENT_TYPE, "application/json")
                    .timeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .content(new StringContentProvider(gson.toJson(payload), StandardCharsets.UTF_8));
            ContentResponse response = request.send();

            if (response.getStatus() == HttpStatus.UNAUTHORIZED_401 && allowRetry) {
                logger.debug("Received 401 sending command. Attempting re-authentication.");
                if (authenticate()) {
                    return sendCommandInternal(macAddress, commandName, programName, parameters, false);
                }
            }

            if (response.getStatus() != HttpStatus.OK_200) {
                logger.warn("Failed to send command. HTTP Status: {}", response.getStatus());
                return false;
            }

            JsonObject result = JsonParser.parseString(response.getContentAsString()).getAsJsonObject();
            if (result.has("payload") && result.getAsJsonObject("payload").has("resultCode")) {
                String resultCode = result.getAsJsonObject("payload").get("resultCode").getAsString();
                boolean success = "0".equals(resultCode);
                if (!success) {
                    logger.warn("Command returned non-zero resultCode: {}", resultCode);
                }
                return success;
            }
        } catch (Exception e) {
            logger.warn("Exception while sending command: {}", e.getMessage());
        }
        return false;
    }
}
