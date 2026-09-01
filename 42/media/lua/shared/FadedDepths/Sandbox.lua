FadedDepths = FadedDepths or {}
FadedDepths.Sandbox = FadedDepths.Sandbox or {}

local function option(name)
    local options = getSandboxOptions and getSandboxOptions() or nil
    if not options or not options.getOptionByName then
        return nil
    end
    return options:getOptionByName(name)
end

local function bool(name, fallback)
    local opt = option(name)
    if not opt then
        return fallback
    end
    if opt.getValue then
        local value = opt:getValue()
        if value == true or value == false then
            return value
        end
        if type(value) == "number" then
            return value ~= 0
        end
    end
    return fallback
end

local function num(name, fallback)
    local opt = option(name)
    if not opt or not opt.getValue then
        return fallback
    end
    local value = tonumber(opt:getValue())
    if value == nil then
        return fallback
    end
    return value
end

local function enumName(name, fallback)
    local opt = option(name)
    if not opt then
        return fallback
    end
    if opt.getValue then
        local value = opt:getValue()
        if type(value) == "string" and value ~= "" then
            return value
        end
        if type(value) == "number" then
            return tostring(value)
        end
    end
    return fallback
end

function FadedDepths.Sandbox.snapshot()
    return {
        enabled = bool("FadedDepths.Enabled", true),
        placementMode = enumName("FadedDepths.PlacementMode", "SAFE_INSTANCE"),
        dungeonEnabled = bool("FadedDepths.DungeonEnabled", true),
        stationEnabled = bool("FadedDepths.StationEnabled", true),
        seedPolicy = enumName("FadedDepths.SeedPolicy", "AUTO"),
        fixedSeed = num("FadedDepths.FixedSeed", 0),
        difficulty = num("FadedDepths.Difficulty", 1),
        maxActiveFloors = num("FadedDepths.MaxActiveFloors", 4),
        zombieBudget = num("FadedDepths.ZombieBudget", 48),
        lootBudget = num("FadedDepths.LootBudget", 32),
        packetBudget = num("FadedDepths.PacketBudget", 24),
        opsPerTick = num("FadedDepths.OpsPerTick", 48),
        transitionTimeout = num("FadedDepths.PartyTransitionTimeout", 45),
        allowRegenerate = bool("FadedDepths.AllowRegenerate", false),
        debug = bool("FadedDepths.Debug", false),
        entranceX = num("FadedDepths.EntranceX", 12811),
        entranceY = num("FadedDepths.EntranceY", 2472),
        entranceZ = num("FadedDepths.EntranceZ", 0),
    }
end
