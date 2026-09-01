if isServer() then
    return
end

require "ISUI/ISPanel"
require "FadedDepths/FadedDepths"

FadedDepthsLoadingOverlay = ISPanel:derive("FadedDepthsLoadingOverlay")

function FadedDepthsLoadingOverlay:new(x, y, w, h)
    local o = ISPanel:new(x, y, w, h)
    setmetatable(o, self)
    self.__index = self
    o.backgroundColor = { r = 0.05, g = 0.04, b = 0.07, a = 0.92 }
    o.borderColor = { r = 0.45, g = 0.32, b = 0.62, a = 1 }
    o.title = FadedDepths.getText("UI_FadedDepths_LoadingTitle", "Faded Depths")
    o.status = FadedDepths.getText("UI_FadedDepths_LoadingStatus", "The next floor is being prepared.")
    o.progress = 0
    o.texture = getTexture("media/ui/FadedDepths/Loading.png")
    return o
end

function FadedDepthsLoadingOverlay:prerender()
    ISPanel.prerender(self)
    self:drawRect(0, 0, self.width, self.height, 0.92, 0.05, 0.04, 0.07)
    if self.texture then
        self:drawTextureScaled(self.texture, 8, 8, self.width - 16, self.height - 56, 0.35, 1, 1, 1)
    end
    self:drawRectBorder(0, 0, self.width, self.height, 1, 0.45, 0.32, 0.62)
    self:drawTextCentre(self.title, self.width / 2, 24, 0.85, 0.78, 0.95, 1, UIFont.Large)
    self:drawTextCentre(self.status, self.width / 2, 64, 0.75, 0.72, 0.8, 1, UIFont.Medium)
    local barW = self.width - 80
    local barX = 40
    local barY = self.height - 48
    self:drawRect(barX, barY, barW, 16, 1, 0.12, 0.1, 0.16)
    self:drawRect(barX, barY, math.floor(barW * math.max(0.05, math.min(1, self.progress))), 16, 1, 0.45, 0.32, 0.62)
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
