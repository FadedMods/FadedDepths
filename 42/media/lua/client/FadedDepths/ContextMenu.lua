if isServer() then
    return
end

require "FadedDepths/FadedDepths"
require "FadedDepths/Sandbox"
require "FadedDepths/Client"

local function nearbyCatalog(square)
    if not square or not FadedDepths.Java or not FadedDepths.Java.isAvailable then
        return nil
    end
    if not FadedDepths.Java.isAvailable() or type(FadedDepths.Java._javaNearbyEntrance) ~= "function" then
        return nil
    end
    local ok, id, label, kind, town = FadedDepths.Java._javaNearbyEntrance(square:getX(), square:getY(), square:getZ() or 0)
    if ok == 1 or ok == true then
        return { id = tostring(id or ""), label = tostring(label or ""), kind = tostring(kind or ""), town = tostring(town or "") }
    end
    return nil
end

local function nearEntrance(square)
    if not square then
        return false
    end
    local catalog = nearbyCatalog(square)
    if catalog then
        return catalog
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
                    or data["FadedDepths.role"] == "stairs" or data["FadedDepths.role"] == "elevator"
                    or data["FadedDepths.role"] == "hidden_exit" then
                    return obj
                end
            end
        end
    end
    return false
end

local function onFill(playerIndex, context, worldobjects, test)
    if test then return end
    local square = nil
    if worldobjects and worldobjects[1] and worldobjects[1].getSquare then
        square = worldobjects[1]:getSquare()
    end
    local entrance = nearEntrance(square)
    local player = getSpecificPlayer(playerIndex)
    if player and player:getZ()<0 and FadedDepths.Client.floorId and FadedDepths.Client.floorId~="" then
        context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Survey", "Underground survey"),
            nil, function() FadedDepthsUndergroundPanel.show() end)
    end
    if not entrance then
        return
    end
    local enterLabel = FadedDepths.getText("ContextMenu_FadedDepths_Enter", "Enter Faded Depths")
    if type(entrance) == "table" and entrance.label and entrance.label ~= "" then
        enterLabel = FadedDepths.getText("ContextMenu_FadedDepths_EnterHidden", "Descend: ") .. entrance.label
    end
    if not player or player:getZ() >= 0 then
        context:addOption(enterLabel, square, function()
            FadedDepths.Client.requestEntrance(type(entrance) == "table" and entrance.id or "")
        end)
    end
    if not (FadedDepths.Client.floorId and FadedDepths.Client.floorId ~= "") then
        context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_NewExpedition", "Begin a new descent"),
            square, function()
                FadedDepths.Client.beginExpedition()
            end)
    end
    if player and player:getZ()<0 and FadedDepths.Client.floorId and FadedDepths.Client.floorId ~= "" then
        local data=entrance.getModData and entrance:getModData() or nil
        local delta=data and tonumber(data["FadedDepths.delta"]) or nil
        if not delta and data then
            local role=data["FadedDepths.role"]
            delta=role=="entrance" and -1 or role=="hidden_exit" and -100 or 1
        end
        if delta and delta>0 then
            context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Deeper", "Descend to the next floor"),
                square, function() FadedDepths.Client.requestTransition(FadedDepths.Client.floorId,delta) end)
        elseif delta and delta>-100 then
            context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_Up", "Return toward the surface"),
                square, function() FadedDepths.Client.requestTransition(FadedDepths.Client.floorId,delta) end)
        end
        local objects = square.getObjects and square:getObjects() or nil
        if objects then
            for i = 0, objects:size() - 1 do
                local obj = objects:get(i)
                local data = obj and obj.getModData and obj:getModData() or nil
                if data and data["FadedDepths.role"] == "hidden_exit" then
                    context:addOption(FadedDepths.getText("ContextMenu_FadedDepths_HiddenExit",
                        "Take the hidden exit (risky)"), square, function()
                        FadedDepths.Client.requestTransition(FadedDepths.Client.floorId, -100)
                    end)
                    break
                end
            end
        end
    end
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
