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
        maxActiveFloors = num("FadedDepths.MaxActiveFloors", 3),
        zombieBudget = num("FadedDepths.ZombieBudget", 32),
        lootBudget = num("FadedDepths.LootBudget", 24),
        packetBudget = num("FadedDepths.PacketBudget", 16),
        opsPerTick = num("FadedDepths.OpsPerTick", 32),
        transitionTimeout = num("FadedDepths.PartyTransitionTimeout", 45),
        allowRegenerate = bool("FadedDepths.AllowRegenerate", false),
        debug = bool("FadedDepths.Debug", false),
        entranceX = num("FadedDepths.EntranceX", 12811),
        entranceY = num("FadedDepths.EntranceY", 2472),
        entranceZ = num("FadedDepths.EntranceZ", 0),
        maxDepth = num("FadedDepths.MaxDepth", 64),
        hiddenEntrances = bool("FadedDepths.HiddenEntrances", true),
        dungeonDeathSave = bool("FadedDepths.DungeonDeathSave", true),
        ecologyEnabled = bool("FadedDepths.EcologyEnabled", true),
        animalBudget = num("FadedDepths.AnimalBudget", 4),
        repeatableExpeditions = bool("FadedDepths.RepeatableExpeditions", true),
        undergroundHazards = bool("FadedDepths.UndergroundHazards", true),
    }
end
