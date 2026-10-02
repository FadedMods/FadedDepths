if isServer() then return end
require "TimedActions/ISBaseTimedAction"
FadedDepthsNodeAction=ISBaseTimedAction:derive("FadedDepthsNodeAction")
function FadedDepthsNodeAction:isValid()
    return not self.character:isDead()
        and math.abs(self.character:getX()-self.startX)<0.75
        and math.abs(self.character:getY()-self.startY)<0.75
        and self.character:getZ()==self.startZ
end
function FadedDepthsNodeAction:perform()
    FadedDepths.Client.completeNode(self.ticket)
    ISBaseTimedAction.perform(self)
end
function FadedDepthsNodeAction:new(character,ticket,seconds)
    local o=ISBaseTimedAction.new(self,character)
    o.ticket=ticket; o.startX=character:getX(); o.startY=character:getY(); o.startZ=character:getZ()
    o.stopOnWalk=true; o.stopOnRun=true; o.maxTime=(seconds+1)*60
    return o
end
