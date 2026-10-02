if isServer() then
    return
end

require "ISUI/ISPanel"
require "FadedDepths/FadedDepths"
require "FadedDepths/Theme"

FadedDepthsLoadingOverlay = ISPanel:derive("FadedDepthsLoadingOverlay")

function FadedDepthsLoadingOverlay:new(x, y, w, h)
    local o = ISPanel:new(x, y, w, h)
    setmetatable(o, self)
    self.__index = self
    o.backgroundColor = FadedDepths.Theme.color("panel")
    o.borderColor = FadedDepths.Theme.color("border")
    o.title = FadedDepths.getText("UI_FadedDepths_LoadingTitle", "Faded Depths")
    o.status = FadedDepths.getText("UI_FadedDepths_LoadingStatus", "The next floor is being prepared.")
    o.progress = 0
    o.texture = getTexture("media/ui/FadedDepths/Loading.png")
    return o
end

function FadedDepthsLoadingOverlay:prerender()
    local T=FadedDepths.Theme
    T.frame(self)
    T.text(self,"text",self.title,18,12,UIFont.Medium)
    T.text(self,"textDim",self.status,18,66,UIFont.Small)
    local barW = self.width - 80
    local barX = 40
    local barY = self.height - 48
    T.rect(self,"panelRaised",barX,barY,barW,6)
    T.rect(self,"accent",barX,barY,math.floor(barW*math.max(0.05,math.min(1,self.progress))),6)
end

function FadedDepthsLoadingOverlay.show(status)
    if FadedDepthsLoadingOverlay.instance then
        FadedDepthsLoadingOverlay.instance.status = status
        return FadedDepthsLoadingOverlay.instance
    end
    local w, h = 520, 160
    local x = (getCore():getScreenWidth() - w) / 2
    local y = (getCore():getScreenHeight() - h) / 2
    local panel = FadedDepthsLoadingOverlay:new(x, y, w, h)
    panel.status = status
    panel:initialise()
    panel:addToUIManager()
    FadedDepthsLoadingOverlay.instance = panel
    return panel
end

function FadedDepthsLoadingOverlay.hide()
    if FadedDepthsLoadingOverlay.instance then
        FadedDepthsLoadingOverlay.instance:removeFromUIManager()
        FadedDepthsLoadingOverlay.instance = nil
    end
end
