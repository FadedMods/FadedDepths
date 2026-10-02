if isServer() then return end
require "ISUI/ISPanel"
require "ISUI/ISButton"
require "FadedDepths/Theme"

FadedDepthsUndergroundPanel = ISPanel:derive("FadedDepthsUndergroundPanel")
local P, T = FadedDepthsUndergroundPanel, FadedDepths.Theme
local function tr(key, fallback) return FadedDepths.getText("UI_FadedDepths_"..key,fallback) end
local function records(raw)
    local result={}
    for line in tostring(raw or ""):gmatch("[^\n]+") do
        local row={}
        for value in (line.."|"):gmatch("(.-)|") do row[#row+1]=value end
        result[#result+1]=row
    end
    return result
end
function P:new(x,y,w,h)
    local o=ISPanel:new(x,y,w,h)
    setmetatable(o,self); self.__index=self
    o.moveWithMouse=true; o.snapshot=nil; o.rooms={}; o.nodes={}; o.exits={}; o.status=""
    return o
end
function P:createChildren()
    ISPanel.createChildren(self)
    self.close=ISButton:new(self.width-68,10,54,24,tr("Close","Close"),self,function(target)
        target:removeFromUIManager(); P.instance=nil
    end)
    self.close:initialise(); T.button(self.close); self:addChild(self.close)
    self.refresh=ISButton:new(18,self.height-40,122,26,tr("Survey","Survey"),self,function()
        FadedDepths.Client.requestSurvey()
    end)
    self.refresh:initialise(); T.button(self.refresh); self:addChild(self.refresh)
    self.work=ISButton:new(150,self.height-40,142,26,tr("Work","Use nearby station"),self,function(target)
        if target.nearby then FadedDepths.Client.startNode(target.nearby[1]) end
    end)
    self.work:initialise(); T.button(self.work); self:addChild(self.work)
end
function P:updateSnapshot(data)
    self.snapshot=data; self.rooms=records(data.rooms); self.nodes=records(data.nodes); self.exits=records(data.exits)
    self.nearby=nil
    for _,n in ipairs(self.nodes) do
        if n[5]~="1" and math.max(math.abs(tonumber(n[3])-data.x),math.abs(tonumber(n[4])-data.y))<=2 then
            self.nearby=n; break
        end
    end
    if self.work then self.work:setEnable(self.nearby~=nil) end
end
function P:prerender()
    T.frame(self)
    T.text(self,"text","FADED DEPTHS",18,12,UIFont.Medium)
    local d=self.snapshot
    if not d then T.text(self,"textDim",tr("SurveyWait","Surveying the passage..."),18,64); return end
    T.text(self,"accent",d.title,18,56,UIFont.Medium)
    T.text(self,"textDim",tr("Surveyed","Rooms surveyed")..": "..d.explored.." / "..d.totalRooms,18,84)
    local sx,sy=18,119
    local mapHeight=math.max(200,self.height-254)
    T.rect(self,"panelRaised",sx,sy,202,mapHeight)
    T.text(self,"textDim",tr("Air","AIR QUALITY"),sx+12,sy+12)
    T.text(self,d.band=="FOUL" and "danger" or "accent",tr("Air"..d.band,d.band).."  "..d.air.."%",sx+12,sy+34,UIFont.Medium)
    T.rect(self,"divider",sx+12,sy+65,178,5)
    T.rect(self,d.band=="FOUL" and "danger" or "accent",sx+12,sy+65,178*math.min(100,d.air)/100,5)
    local states={
        {tr("Power","POWER"),d.powered and tr("Online","Online") or tr("Offline","Offline")},
        {tr("Vent","VENTILATION"),d.ventilated and tr("Online","Online") or tr("Offline","Offline")},
        {tr("Pump","DRAINAGE"),d.drained and tr("Drained","Drained") or tostring(d.flood).."%"},
    }
    for i,s in ipairs(states) do
        T.text(self,"textDim",s[1],sx+12,sy+88+(i-1)*45)
        T.text(self,"text",s[2],sx+12,sy+105+(i-1)*45)
    end
    local mx,my,mw,mh=236,119,self.width-254,mapHeight
    T.rect(self,"panelRaised",mx,my,mw,mh)
    local scale=math.min((mw-24)/d.width,(mh-24)/d.height)
    local ox,oy=mx+(mw-d.width*scale)/2,my+(mh-d.height*scale)/2
    for _,r in ipairs(self.rooms) do
        local x0,y0,x1,y1=tonumber(r[2]),tonumber(r[3]),tonumber(r[4]),tonumber(r[5])
        T.rect(self,"rowSelected",ox+x0*scale,oy+y0*scale,(x1-x0+1)*scale,(y1-y0+1)*scale,0.55)
        local c=T.color("border")
        self:drawRectBorder(ox+x0*scale,oy+y0*scale,(x1-x0+1)*scale,(y1-y0+1)*scale,c.a,c.r,c.g,c.b)
    end
    for _,n in ipairs(self.nodes) do
        local nx,ny=ox+(tonumber(n[3])+0.5)*scale,oy+(tonumber(n[4])+0.5)*scale
        T.rect(self,n[5]=="1" and "textDim" or "accent",nx-2,ny-2,4,4)
    end
    for _,e in ipairs(self.exits) do
        local ex,ey=ox+(tonumber(e[2])+0.5)*scale,oy+(tonumber(e[3])+0.5)*scale
        local c=T.color("text")
        self:drawRectBorder(ex-4,ey-4,8,8,c.a,c.r,c.g,c.b)
    end
    T.rect(self,"text",ox+(d.x+0.5)*scale-2,oy+(d.y+0.5)*scale-2,5,5)
    T.text(self,"textDim",tr("MapLegend","Passages / stations / exits"),236,my+mh+10)
    local nearby=self.nearby and tr("Node"..self.nearby[2],self.nearby[2]) or tr("NoNode","Walk closer to a station or deposit.")
    T.text(self,"accent",nearby,18,my+mh+35)
    if self.status~="" then T.text(self,"textDim",self.status,18,my+mh+59) end
end
function P.show()
    if not P.instance then
        local w=math.min(680,getCore():getScreenWidth()-24)
        local h=math.min(514,getCore():getScreenHeight()-24)
        local p=P:new((getCore():getScreenWidth()-w)/2,(getCore():getScreenHeight()-h)/2,w,h)
        p:initialise(); p:addToUIManager(); P.instance=p
    end
    FadedDepths.Client.requestSurvey()
end
function P.hide()
    if P.instance then P.instance:removeFromUIManager(); P.instance=nil end
end
return P
