if isServer() then
    return
end

require "FadedDepths/FadedDepths"
require "FadedDepths/JavaBridge"
require "FadedDepths/LoadingOverlay"

FadedDepths.Client = FadedDepths.Client or {}
FadedDepths.Client.sessionId = nil
FadedDepths.Client.digest = nil
FadedDepths.Client.floorId = nil

local function player()
    return getPlayer and getPlayer() or nil
end

local function send(command, args)
    if sendClientCommand then
        sendClientCommand(player(), FadedDepths.COMMAND, command, args or {})
    end
end

function FadedDepths.Client.requestEntrance()
    FadedDepthsLoadingOverlay.show(FadedDepths.getText("UI_FadedDepths_LoadingEntrance",
        "Descending into Faded Depths..."))
    send("RequestEntrance", {})
end

function FadedDepths.Client.requestTransition(floorId, delta)
    FadedDepthsLoadingOverlay.show(FadedDepths.getText("UI_FadedDepths_LoadingFloor",
        "The next floor is being prepared."))
    send("RequestTransition", { floorId = floorId or "", delta = delta or 1 })
end

local function onServerCommand(module, command, args)
    if module ~= FadedDepths.COMMAND then
        return
    end
    args = args or {}
    if command == "Transition" then
        if args.ok == false then
            FadedDepthsLoadingOverlay.hide()
            print("[FadedDepths] travel denied")
            return
        end
        FadedDepths.Client.sessionId = args.sessionId
        FadedDepths.Client.digest = args.digest
        FadedDepths.Client.floorId = args.floorId
        FadedDepthsLoadingOverlay.show(FadedDepths.getText("UI_FadedDepths_LoadingReady",
            "Waiting for the destination to lock."))
        send("ClientReady", { sessionId = args.sessionId, digest = args.digest })
        return
    end
    if command == "Wait" then
        FadedDepthsLoadingOverlay.show(FadedDepths.getText("UI_FadedDepths_LoadingWait",
            "Holding at the threshold."))
        return
    end
    if command == "Arrive" or command == "Recover" then
        FadedDepthsLoadingOverlay.hide()
        FadedDepths.Client.floorId = args.floorId
        return
    end
    if command == "Error" then
        FadedDepthsLoadingOverlay.hide()
        local reason = tostring(args.reason or "error")
        print("[FadedDepths] error: " .. reason)
        return
    end
    if command == "Admin" then
        print("[FadedDepths] " .. tostring(args.response or ""))
    end
end

local function onCreatePlayer()
    send("Reconnect", {})
end

Events.OnServerCommand.Add(onServerCommand)
Events.OnCreatePlayer.Add(onCreatePlayer)
