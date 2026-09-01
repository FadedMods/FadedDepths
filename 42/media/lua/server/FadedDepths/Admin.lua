if isClient() then
    return
end

require "FadedDepths/FadedDepths"

-- Chat commands are handled through the client context menu / OnClientCommand
-- path so the dedicated server remains authoritative.
