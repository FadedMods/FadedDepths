-- Lua 5.1 smoke/behavior harness. Draws the actual panels into a reviewable SVG
-- via tools/render-ui-preview.py; this is not a live PZ render test.
package.path="42/media/lua/client/?.lua;42/media/lua/shared/?.lua;"..package.path
function isServer() return false end
function isClient() return true end
function getCore() return {getScreenWidth=function() return 1280 end,getScreenHeight=function() return 720 end} end
function getTexture() return nil end
UIFont={Small="small",Medium="medium",Large="large"}
Events=setmetatable({}, {__index=function(t,k) local e={handlers={}}; function e.Add(f) e.handlers[#e.handlers+1]=f end; t[k]=e; return e end})
local Class={}
function Class:derive() local c={}; setmetatable(c,{__index=self}); c.__index=c; return c end
function Class:new(x,y,w,h) return setmetatable({x=x,y=y,width=w,height=h},self) end
function Class:initialise() if self.createChildren then self:createChildren() end end
function Class:createChildren() end
function Class:addChild(child) self.children=self.children or {}; self.children[#self.children+1]=child end
function Class:addToUIManager() end
function Class:removeFromUIManager() end
function Class:drawRect(x,y,w,h,a,r,g,b)
    assert(w>=0 and h>=0,"negative rectangle")
    print(table.concat({"DRAW","rect",x,y,w,h,a,r,g,b},"|"))
end
function Class:drawRectBorder(x,y,w,h,a,r,g,b) print(table.concat({"DRAW","border",x,y,w,h,a,r,g,b},"|")) end
function Class:drawText(text,x,y,r,g,b,a,font) print(table.concat({"DRAW","text",x,y,r,g,b,a,font,text},"|")) end
function Class:setEnable(v) self.enable=v end
ISPanel=Class:derive(); ISButton=Class:derive()
function ISButton:new(x,y,w,h,title) local o=Class.new(self,x,y,w,h); o.title=title; return o end
package.preload["ISUI/ISPanel"]=function() return ISPanel end
package.preload["ISUI/ISButton"]=function() return ISButton end
ISBaseTimedAction=Class:derive()
function ISBaseTimedAction:new(character) return setmetatable({character=character},self) end
function ISBaseTimedAction:perform() end
package.preload["TimedActions/ISBaseTimedAction"]=function() return ISBaseTimedAction end
ISTimedActionQueue={add=function(action) _G.lastAction=action end}
package.preload["TimedActions/ISTimedActionQueue"]=function() return ISTimedActionQueue end
local emitter={playSound=function() return 1 end,stopSound=function() end}
local p={getX=function() return 10 end,getY=function() return 10 end,getZ=function() return -1 end,
    isDead=function() return false end,getEmitter=function() return emitter end}
function getPlayer() return p end
local sent={}
function sendClientCommand(player,module,command,args) sent[#sent+1]={command=command,args=args} end
require "FadedDepths/Client"
FadedDepthsUndergroundPanel.show()
local data={floorId="dungeon-1",title="Dripping Sewers - Floor 1",rooms="0|0|0|17|20|switchboard\n1|19|0|38|20|pump_room\n2|0|22|17|42|survivor_shelter\n",nodes="underground:POWER:0|POWER|10|10|0\nunderground:VENT:1|VENT|24|7|0\n",
    exits="entrance|8|0|-1\n",x=10,y=10,width=48,height=48,air=68,band="STALE",flood=37,
    powered=false,ventilated=false,drained=false,explored=3,totalRooms=12}
for _,f in ipairs(Events.OnServerCommand.handlers) do f("FadedDepths","Survey",data) end
local panel=FadedDepthsUndergroundPanel.instance
assert(panel.snapshot==data and panel.nearby[1]=="underground:POWER:0","survey state not rendered")
panel:prerender()
for _,button in ipairs(panel.children or {}) do
    local c=button.backgroundColor
    panel:drawRect(button.x,button.y,button.width,button.height,c.a,c.r,c.g,c.b)
    c=button.borderColor
    panel:drawRectBorder(button.x,button.y,button.width,button.height,c.a,c.r,c.g,c.b)
    c=button.textColor
    panel:drawText(button.title,button.x+8,button.y+4,c.r,c.g,c.b,c.a,UIFont.Small)
end
for _,f in ipairs(Events.OnServerCommand.handlers) do f("FadedDepths","NodeWork",{ok=true,ticket="valid-ticket",seconds=3}) end
assert(lastAction and lastAction:isValid(),"timed work action missing")
lastAction:perform(); assert(sent[#sent].command=="CompleteNode","timed work did not complete")
for _,f in ipairs(Events.OnServerCommand.handlers) do f("FadedDepths","Transition",{ok=true,sessionId="s1",digest="abc",floorId="dungeon-2"}) end
for i=1,60 do for _,f in ipairs(Events.OnTick.handlers) do f() end end
assert(sent[#sent].command=="ClientReady","commit wait does not retry")
for _,f in ipairs(Events.OnServerCommand.handlers) do f("FadedDepths","Arrive",{floorId=""}) end
assert(not FadedDepthsUndergroundPanel.instance and not FadedDepths.Client.waiting,"surface did not clear UI")
print("FADED_DEPTHS_LUA_CLIENT_SMOKE_OK")
