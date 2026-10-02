if isServer() then return end
require "FadedDepths/FadedDepths"

-- ClearView's carbon/gunmetal foundation and amethyst accent. Uses its live
-- theme when installed; the exact palette keeps the same style standalone.
FadedDepths.Theme = {}
local T = FadedDepths.Theme
T.colors = {
    panel = {r=0.016,g=0.016,b=0.020,a=0.96}, panelRaised = {r=0.040,g=0.040,b=0.048,a=0.96},
    header = {r=0.020,g=0.020,b=0.026,a=0.98}, border = {r=0.34,g=0.31,b=0.39,a=0.90},
    divider = {r=0.25,g=0.23,b=0.29,a=0.66}, accent = {r=0.66,g=0.47,b=0.80,a=1},
    text = {r=0.89,g=0.88,b=0.92,a=1}, textDim = {r=0.60,g=0.59,b=0.65,a=0.96},
    danger = {r=0.95,g=0.18,b=0.22,a=0.95}, button = {r=0.018,g=0.018,b=0.024,a=0.98},
    buttonHover = {r=0.18,g=0.14,b=0.22,a=0.96}, rowSelected = {r=0.34,g=0.24,b=0.42,a=0.62},
}
function T.color(name)
    return FCVUI and FCVUI.Theme and FCVUI.Theme.colors and FCVUI.Theme.colors[name] or T.colors[name] or T.colors.text
end
function T.rect(panel, name, x,y,w,h, alpha)
    local c = T.color(name)
    panel:drawRect(x,y,w,h,alpha or c.a,c.r,c.g,c.b)
end
function T.text(panel, name, text, x,y, font)
    local c = T.color(name)
    panel:drawText(tostring(text or ""),x,y,c.r,c.g,c.b,c.a,font or UIFont.Small)
end
function T.frame(panel)
    T.rect(panel,"panel",0,0,panel.width,panel.height)
    T.rect(panel,"header",0,0,panel.width,42)
    T.rect(panel,"accent",0,0,3,panel.height)
    local c=T.color("border")
    panel:drawRectBorder(0,0,panel.width,panel.height,c.a,c.r,c.g,c.b)
    T.rect(panel,"divider",4,42,panel.width-4,1)
end
function T.button(button)
    button.backgroundColor=T.color("button")
    button.backgroundColorMouseOver=T.color("buttonHover")
    button.borderColor=T.color("divider")
    button.textColor=T.color("text")
end
return T
