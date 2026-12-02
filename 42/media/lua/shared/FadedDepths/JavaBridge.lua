-- Bound only by the Faded Depths FJL plugin after every JavaFunction is installed.
FadedDepths = FadedDepths or {}
FadedDepths.Java = FadedDepths.Java or {}

local Java = FadedDepths.Java
local EXPECTED_PLUGIN_ID = "faded.fadeddepths"
local EXPECTED_API_VERSION = 1
local EXPECTED_BUILDS = {
    ["42.20.4"] = true,
    ["42.21.0"] = true,
    ["42.22.0"] = true,
    ["42.22.2"] = true,
    ["42.23.0"] = true,
}

Java._state = Java._state or {
    bound = false,
    loaderVersion = "none",
    pluginId = "none",
    pluginVersion = "none",
    apiVersion = 0,
    gameBuild = "unknown",
    capabilities = "",
}

local REQUIRED = {
    "_javaStatus",
    "_javaWorldInit",
    "_javaSave",
    "_javaTick",
    "_javaRequestEntrance",
    "_javaRequestTransition",
    "_javaClientReady",
    "_javaTransfer",
    "_javaRecover",
    "_javaAdmin",
    "_javaOverlay",
    "_javaDigest",
    "_javaDiagnostics",
    "_javaNearbyEntrance",
    "_javaOnPlayerDeath",
    "_javaBeginExpedition",
    "_javaFloorInfo",
    "_javaSurvey", "_javaStartNode", "_javaCompleteNode", "_javaEnvironmentMinute",
}

function Java._javaBind(loaderVersion, pluginId, pluginVersion, apiVersion, gameBuild, capabilities)
    local state = Java._state
    state.loaderVersion = tostring(loaderVersion or "unknown")
    state.pluginId = tostring(pluginId or "unknown")
    state.pluginVersion = tostring(pluginVersion or "unknown")
    state.apiVersion = tonumber(apiVersion) or 0
    state.gameBuild = tostring(gameBuild or "unknown")
    state.capabilities = tostring(capabilities or "")
    state.bound = state.pluginId == EXPECTED_PLUGIN_ID
        and state.apiVersion == EXPECTED_API_VERSION
        and EXPECTED_BUILDS[state.gameBuild] == true
    return state.bound and 1 or 0
end

function Java.isAvailable()
    if Java._state.bound ~= true then
        return false
    end
    for i = 1, #REQUIRED do
        if type(Java[REQUIRED[i]]) ~= "function" then
            return false
        end
    end
    return true
end

function Java.status()
    if not Java.isAvailable() then
        return false, "unbound"
    end
    local ok, reason = Java._javaStatus()
    return ok == 1 or ok == true, tostring(reason or "")
end
