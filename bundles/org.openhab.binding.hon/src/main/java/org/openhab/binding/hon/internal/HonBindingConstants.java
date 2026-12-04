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
package org.openhab.binding.hon.internal;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.thing.ThingTypeUID;

/**
 * The {@link HonBindingConstants} class defines common constants, which are
 * used across the whole binding.
 *
 * @author openHAB Community - Initial contribution
 */
@NonNullByDefault
public class HonBindingConstants {

    public static final String BINDING_ID = "hon";

    // Thing Type UIDs
    public static final ThingTypeUID THING_TYPE_BRIDGE = new ThingTypeUID(BINDING_ID, "account");
    public static final ThingTypeUID THING_TYPE_AC = new ThingTypeUID(BINDING_ID, "air-conditioner");

    // Channels
    public static final String CHANNEL_POWER = "power";
    public static final String CHANNEL_MODE = "mode";
    public static final String CHANNEL_TARGET_TEMPERATURE = "targetTemperature";
    public static final String CHANNEL_FAN_SPEED = "fanSpeed";
    public static final String CHANNEL_AMBIENT_TEMPERATURE = "ambientTemperature";
    public static final String CHANNEL_WIND_DIRECTION_VERTICAL = "windDirectionVertical";
    public static final String CHANNEL_HEALTH_MODE = "healthMode";
    public static final String CHANNEL_WIND_DIRECTION_HORIZONTAL = "windDirectionHorizontal";
    public static final String CHANNEL_ECO_MODE = "ecoMode";
    public static final String CHANNEL_RAPID_MODE = "rapidMode";

    // hOn Device Shadow / Command Parameters
    public static final String PARAM_ON_OFF = "onOffStatus";
    public static final String PARAM_MACH_MODE = "machMode";
    public static final String PARAM_TEMP_SEL = "tempSel";
    public static final String PARAM_WIND_SPEED = "windSpeed";
    public static final String PARAM_TEMP_INDOOR = "tempIndoor";
    public static final String PARAM_HEALTH_MODE = "healthMode";
    public static final String PARAM_WIND_DIR_VERT = "windDirectionVertical";
    public static final String PARAM_WIND_DIR_HORIZ = "windDirectionHorizontal";
    public static final String PARAM_ECHO_STATUS = "echoStatus";
    public static final String PARAM_RAPID_MODE = "rapidMode";

    // Command & Program Names
    public static final String COMMAND_START_PROGRAM = "startProgram";
    public static final String PROGRAM_AC_SIMPLE_START = "PROGRAMS.AC.IOT_SIMPLE_START";
}
