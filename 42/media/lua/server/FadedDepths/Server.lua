if isClient() then
    return
end

require "FadedDepths/FadedDepths"
require "FadedDepths/JavaBridge"
require "FadedDepths/Sandbox"

local function sandboxArgs()
    local snap = FadedDepths.Sandbox.snapshot()
    return snap.enabled, snap.placementMode, snap.dungeonEnabled, snap.stationEnabled,
        snap.seedPolicy, snap.fixedSeed, snap.difficulty, snap.maxActiveFloors,
        snap.zombieBudget, snap.lootBudget, snap.packetBudget, snap.opsPerTick,
        snap.transitionTimeout, snap.allowRegenerate, snap.debug,
        snap.entranceX, snap.entranceY, snap.entranceZ
end

local function worldId()
    if getWorld and getWorld() and getWorld().getWorld then
        return tostring(getWorld():getWorld())
    end
    return "world"
end

local function worldSeed()
    if getWorld and getWorld() and getWorld().getWorldSeed then
        return tonumber(getWorld():getWorldSeed()) or 0
    end
    return 0
end

local function existingSave()
    if getGameTime and getGameTime() and getGameTime().getWorldAgeHours then
        return getGameTime():getWorldAgeHours() > 0.05
    end
    return false
end

local function initWorld()
    if not FadedDepths.Java.isAvailable() then
        print("[FadedDepths] Java bridge unavailable; native generation is disabled.")
        return
    end
    local ok, reason = FadedDepths.Java._javaWorldInit(worldId(), worldSeed(), existingSave(), sandboxArgs())
    print("[FadedDepths] world init: " .. tostring(reason))
    if reason == "restart-required" then
        print("[FadedDepths] A full game/server restart is required before players enter the depths.")
    end
    if ok ~= 1 and ok ~= true then
        print("[FadedDepths] FAIL CLOSED: " .. tostring(reason))
    end
    print("[FadedDepths] Map= is not used. Do not add FadedDepths to the server Map= line.")
    if getActivatedMods then
        local mods = getActivatedMods()
        local function has(id)
            return mods and mods.contains and mods:contains(id)
        end
        print("[FadedDepths] KnoxReborn=" .. tostring(has("KnoxReborn"))
            .. " RVsReborn=" .. tostring(has("RVsReborn"))
            .. " IntoTheRiver=" .. tostring(has("IntoTheRiver")))
    end
end

local function onSave()
    if FadedDepths.Java.isAvailable() then
        FadedDepths.Java._javaSave()
    end
end

local function onTick()
    if not FadedDepths.isAuthority() then
        return
    end
    if FadedDepths.Java.isAvailable() then
        FadedDepths.Java._javaTick()
    end
end

local function send(player, command, args)
    if sendServerCommand then
        sendServerCommand(player, FadedDepths.COMMAND, command, args)
    end
end

local function onClientCommand(module, command, player, args)
    if module ~= FadedDepths.COMMAND then
        return
    end
    args = args or {}
    local username = player and player.getUsername and player:getUsername() or "player"
    if not FadedDepths.Java.isAvailable() then
        send(player, "Error", { reason = "JavaUnavailable" })
        return
    end
    if command == "RequestEntrance" then
        local ok, sessionId, floorId, digest, state = FadedDepths.Java._javaRequestEntrance(username)
        send(player, "Transition", {
            ok = ok == 1 or ok == true,
            sessionId = tostring(sessionId or ""),
            floorId = tostring(floorId or ""),
            digest = tostring(digest or ""),
            state = tostring(state or ""),
        })
        return
    end
    if command == "RequestTransition" then
        local ok, sessionId, floorId, digest, state = FadedDepths.Java._javaRequestTransition(
            username, tostring(args.floorId or ""), tonumber(args.delta) or 1)
        send(player, "Transition", {
            ok = ok == 1 or ok == true,
            sessionId = tostring(sessionId or ""),
            floorId = tostring(floorId or ""),
            digest = tostring(digest or ""),
            state = tostring(state or ""),
        })
        return
    end
    if command == "ClientReady" then
        local ok, state = FadedDepths.Java._javaClientReady(
            tostring(args.sessionId or ""), username, tostring(args.digest or ""))
        if ok == 1 or ok == true then
            local tok, floorId, digest, x, y, z = FadedDepths.Java._javaTransfer(tostring(args.sessionId or ""))
            if tok == 1 or tok == true then
                if player and player.setX then
                    player:setX(x)
                    player:setY(y)
                    player:setZ(z)
                end
                send(player, "Arrive", {
                    floorId = tostring(floorId or ""),
                    digest = tostring(digest or ""),
                    x = x, y = y, z = z,
                })
            else
                send(player, "Wait", { reason = tostring(floorId or "not-ready") })
            end
        else
            send(player, "Error", { reason = tostring(state or "digest") })
        end
        return
    end
    if command == "Admin" then
        local access = player and player.getAccessLevel and tostring(player:getAccessLevel()) or ""
        if access ~= "Admin" and access ~= "admin" then
            send(player, "Error", { reason = "not-admin" })
            return
        end
        local ok, response = FadedDepths.Java._javaAdmin(
            tostring(args.cmd or ""), username, tostring(args.arg or ""))
        send(player, "Admin", { ok = ok == 1 or ok == true, response = tostring(response or "") })
        return
    end
    if command == "Reconnect" then
        local ok, floorId, x, y, z = FadedDepths.Java._javaRecover(username)
        send(player, "Recover", {
            ok = ok == 1 or ok == true,
            floorId = tostring(floorId or ""),
            x = x, y = y, z = z,
        })
    end
end

Events.OnInitWorld.Add(initWorld)
Events.OnSave.Add(onSave)
Events.OnTick.Add(onTick)
Events.OnClientCommand.Add(onClientCommand)
