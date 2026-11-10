-- Faded Depths shared namespace. UTF-8 without BOM.
FadedDepths = FadedDepths or {}

FadedDepths.MOD_ID = "FadedDepths"
FadedDepths.VERSION = "1.1.2"
FadedDepths.COMMAND = "FadedDepths"

function FadedDepths.isAuthority()
    return not isClient()
end

function FadedDepths.isDedicated()
    return isServer() and not isClient()
end

function FadedDepths.getText(key, fallback)
    if getTextOrNull then
        local translated = getTextOrNull(key)
        if translated and translated ~= "" and translated ~= key then
            return translated
        end
    end
    if getText then
        local translated = getText(key)
        if translated and translated ~= "" and translated ~= key then
            return translated
        end
    end
    return fallback or key
end
