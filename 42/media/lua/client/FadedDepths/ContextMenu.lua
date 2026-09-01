if isServer() then
    return
end

require "FadedDepths/FadedDepths"
require "FadedDepths/Sandbox"
require "FadedDepths/Client"

local function nearEntrance(square)
    if not square then
        return false
    end
    local snap = FadedDepths.Sandbox and FadedDepths.Sandbox.snapshot and FadedDepths.Sandbox.snapshot() or nil
    local ex = snap and snap.entranceX or 12811
    local ey = snap and snap.entranceY or 2472
    local dx = math.abs(square:getX() - ex)
    local dy = math.abs(square:getY() - ey)
    if dx <= 4 and dy <= 4 then
        return true
    end
    local objects = square:getObjects()
    if not objects then
        return false
    end
    for i = 0, objects:size() - 1 do
        local obj = objects:get(i)
        if obj and obj.getModData then
            local data = obj:getModData()
            if data and data["FadedDepths"] then
                local kind = data["FadedDepths.kind"]
                if kind == "STAIR" or kind == "entrance" or data["FadedDepths.role"] == "entrance"
                    or data["FadedDepths.role"] == "stairs" or data["FadedDepths.role"] == "elevator" then
                    return obj
                end
            end
        end
        if obj and obj.getName then
            local name = tostring(obj:getName() or "")
            if name:find("FadedDepths", 1, true) then
                return obj
            end
        end
    end
    return false
end

local function onFill(playerIndex, context, worldobjects, test)
    local square = nil
    if worldobjects and worldobjects[1] and worldobjects[1].getSquare then
        square = worldobjects[1]:getSquare()
    end
    if not nearEntrance(square) then
        return
    end
    context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Enter", "Enter Faded Depths"),
        square, function()
            FadedDepths.Client.requestEntrance()
        end)
    if FadedDepths.Client.floorId and FadedDepths.Client.floorId ~= "" then
        context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Deeper", "Descend to the next floor"),
            square, function()
                FadedDepths.Client.requestTransition(FadedDepths.Client.floorId, 1)
            end)
        context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Up", "Return toward the surface"),
            square, function()
                FadedDepths.Client.requestTransition(FadedDepths.Client.floorId, -1)
            end)
    end
    local player = getSpecificPlayer(playerIndex)
    local access = player and player.getAccessLevel and tostring(player:getAccessLevel()) or ""
    if access == "Admin" or access == "admin" then
        local admin = context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Admin", "Faded Depths Admin"), square, nil)
        local menu = ISContextMenu:getNew(context)
        context:addSubMenu(admin, menu)
        local function adminCmd(cmd, arg)
            sendClientCommand(player, FadedDepths.COMMAND, "Admin", { cmd = cmd, arg = arg or "" })
        end
        menu:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Preflight", "Preflight"), square, function() adminCmd("preflight") end)
        menu:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Generate", "Generate floor"), square, function() adminCmd("generate", "station") end)
        menu:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Inspect", "Inspect"), square, function() adminCmd("inspect") end)
        menu:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Evacuate", "Evacuate"), square, function() adminCmd("evacuate") end)
        menu:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Recover", "Recover here"), square, function() adminCmd("recover") end)
    end
end

Events.OnFillWorldObjectContextMenu.Add(onFill)
