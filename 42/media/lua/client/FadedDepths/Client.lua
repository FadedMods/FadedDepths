if isServer() then
    return
end

require "FadedDepths/FadedDepths"
require "FadedDepths/JavaBridge"
require "FadedDepths/LoadingOverlay"
require "FadedDepths/UndergroundPanel"
require "FadedDepths/NodeAction"
require "TimedActions/ISTimedActionQueue"

FadedDepths.Client = FadedDepths.Client or {}
FadedDepths.Client.sessionId = nil
FadedDepths.Client.digest = nil
FadedDepths.Client.floorId = nil
FadedDepths.Client.survey = nil
FadedDepths.Client.tick = 0
FadedDepths.Client.waiting = false
FadedDepths.Client.waitTicks = 0
FadedDepths.Client.ambience = nil

local function player()
    return getPlayer and getPlayer() or nil
end

local function send(command, args)
    if sendClientCommand then
        sendClientCommand(player(), FadedDepths.COMMAND, command, args or {})
    end
end

function FadedDepths.Client.requestEntrance(entranceId)
    FadedDepthsLoadingOverlay.show(FadedDepths.getText("UI_FadedDepths_LoadingEntrance",
        "Descending into Faded Depths..."))
    local p = player()
    if p then p:getEmitter():playSound("FadedDepthsLid") end
    send("RequestEntrance", {
        entranceId = entranceId or "",
        x = p and p.getX and p:getX() or 0,
        y = p and p.getY and p:getY() or 0,
        z = p and p.getZ and p:getZ() or 0,
    })
end

function FadedDepths.Client.beginExpedition()
    send("BeginExpedition", {})
end

function FadedDepths.Client.requestTransition(floorId, delta)
    FadedDepthsLoadingOverlay.show(FadedDepths.getText("UI_FadedDepths_LoadingFloor",
        "The next floor is being prepared."))
    local p=player()
    if p then p:getEmitter():playSound("FadedDepthsLadder") end
    send("RequestTransition", { floorId = floorId or "", delta = delta or 1 })
end

function FadedDepths.Client.requestSurvey() send("Survey", {}) end
function FadedDepths.Client.startNode(nodeId) send("StartNode", {nodeId=nodeId}) end
function FadedDepths.Client.completeNode(ticket) send("CompleteNode", {ticket=ticket}) end
local function stopAmbience()
    local p=player()
    if p and FadedDepths.Client.ambience then p:getEmitter():stopSound(FadedDepths.Client.ambience) end
    FadedDepths.Client.ambience=nil
end
local function nodeStatus(reason)
    return FadedDepths.getText("UI_FadedDepths_Reason_"..tostring(reason or ""),tostring(reason or ""))
end

local function onServerCommand(module, command, args)
    if module ~= FadedDepths.COMMAND then
        return
    end
    args = args or {}
    if command == "Survey" then
        FadedDepths.Client.survey=args
        if FadedDepthsUndergroundPanel.instance then FadedDepthsUndergroundPanel.instance:updateSnapshot(args) end
        local p=player()
        if p and not FadedDepths.Client.ambience then
            FadedDepths.Client.ambience=p:getEmitter():playSound("FadedDepthsSewerAmbience")
        end
        return
    end
    if command == "SurveyClosed" then
        FadedDepths.Client.survey=nil
        local p=player()
        if p and p:getZ()>=0 then FadedDepths.Client.floorId=nil end
        FadedDepthsUndergroundPanel.hide(); stopAmbience()
        return
    end
    if command == "NodeWork" then
        if args.ok and player() then
            ISTimedActionQueue.add(FadedDepthsNodeAction:new(player(),args.ticket,tonumber(args.seconds) or 3))
        elseif FadedDepthsUndergroundPanel.instance then
            FadedDepthsUndergroundPanel.instance.status=nodeStatus(args.reason)
        end
        return
    end
    if command == "NodeResult" then
        if FadedDepthsUndergroundPanel.instance then
            FadedDepthsUndergroundPanel.instance.status=nodeStatus(args.reason)
        end
        FadedDepths.Client.requestSurvey()
        return
    end
    if command == "Transition" then
        if args.ok == false then
            FadedDepthsLoadingOverlay.hide()
            print("[FadedDepths] travel denied")
            return
        end
        FadedDepths.Client.sessionId = args.sessionId
        FadedDepths.Client.digest = args.digest
        FadedDepths.Client.floorId = args.floorId
        FadedDepths.Client.waiting = true
        FadedDepths.Client.waitTicks = 0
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
        FadedDepths.Client.waiting = false
        FadedDepths.Client.sessionId = nil
        FadedDepthsLoadingOverlay.hide()
        FadedDepths.Client.floorId = args.floorId
        if args.floorId and args.floorId ~= "" then FadedDepths.Client.requestSurvey()
        else FadedDepthsUndergroundPanel.hide(); FadedDepths.Client.survey=nil; stopAmbience() end
        if args.title and tostring(args.title) ~= "" then
            print("[FadedDepths] " .. tostring(args.title))
        end
        if args.danger == true then
            print("[FadedDepths] DANGER floor — death here is final")
        end
        if args.rewards and tostring(args.rewards) ~= "" then
            print("[FadedDepths] floor reward: " .. tostring(args.rewards))
        end
        if args.saved == true then
            print("[FadedDepths] pulled back to the dungeon start")
        end
        return
    end
    if command == "Expedition" then
        print("[FadedDepths] new descent " .. tostring(args.runId or ""))
        return
    end
    if command == "Error" then
        FadedDepths.Client.waiting = false
        FadedDepthsLoadingOverlay.hide()
        local reason = tostring(args.reason or "error")
        print("[FadedDepths] error: " .. reason)
        return
    end
    if command == "Admin" then
        print("[FadedDepths] " .. tostring(args.response or ""))
    end
end

local function onTick()
    local c=FadedDepths.Client
    c.tick=c.tick+1
    if c.waiting then
        c.waitTicks=c.waitTicks+1
        if c.waitTicks>10800 then
            c.waiting=false; FadedDepthsLoadingOverlay.hide()
        elseif c.tick%60==0 then
            send("ClientReady",{sessionId=c.sessionId,digest=c.digest})
        end
    elseif c.floorId and c.floorId~="" and c.tick%300==0 then c.requestSurvey() end
end

local function onCreatePlayer()
    send("Reconnect", {})
end

Events.OnServerCommand.Add(onServerCommand)
Events.OnCreatePlayer.Add(onCreatePlayer)
Events.OnTick.Add(onTick)
Events.OnMainMenuEnter.Add(function()
    stopAmbience(); FadedDepthsUndergroundPanel.hide(); FadedDepthsLoadingOverlay.hide()
    FadedDepths.Client.floorId=nil; FadedDepths.Client.survey=nil; FadedDepths.Client.waiting=false
end)
