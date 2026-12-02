package.path = "42/media/lua/shared/?.lua;" .. package.path
require "FadedDepths/JavaBridge"
require "FadedDepths/FadedDepths"
local bridge = FadedDepths.Java
for _, build in ipairs({ "42.20.4", "42.21.0", "42.22.0", "42.22.2", "42.23.0" }) do
    assert(bridge._javaBind("0.6.12", "faded.fadeddepths", "1.1.3", 1, build, "") == 1, build)
end
assert(bridge._javaBind("0.6.12", "faded.fadeddepths", "1.1.3", 1, "42.24.0", "") == 0)
assert(bridge._javaBind("0.6.12", "unrelated.plugin", "1.1.3", 1, "42.23.0", "") == 0)
assert(bridge._javaBind("0.6.12", "faded.fadeddepths", "1.1.3", 2, "42.23.0", "") == 0)
assert(FadedDepths.VERSION == "1.1.3")
print("FADED_DEPTHS_LUA_BUILD_HANDSHAKE_OK")
