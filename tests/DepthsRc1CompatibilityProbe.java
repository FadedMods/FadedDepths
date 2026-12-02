import java.nio.file.Files;
import java.nio.file.Path;
import se.krka.kahlua.luaj.compiler.LuaCompiler;
import zombie.Lua.LuaManager;
import zombie.ZomboidFileSystem;
import zombie.core.random.RandLua;
import zombie.core.random.RandStandard;
import zombie.gameStates.ChooseGameInfo;
import zombie.iso.IsoChunk;

public final class DepthsRc1CompatibilityProbe {
    private DepthsRc1CompatibilityProbe() {
    }

    public static void main(String[] args) throws Exception {
        boolean rc1 = Boolean.parseBoolean(args[0]);
        Path fixtureLua = Path.of(args[2]);
        Path cache = Path.of(args[3]);
        Path installed = Path.of(args[4]);
        ZomboidFileSystem.instance.init();
        ZomboidFileSystem.instance.setCacheDir(cache.toString());
        if (!rc1) {
            RandStandard.INSTANCE.init();
            RandLua.INSTANCE.init();
        }
        var info = ChooseGameInfo.readModInfo(installed.toString());
        check(info != null && "FadedDepths".equals(info.getId()) && "1.1.3".equals(info.getModVersion())
                && info.isAvailableSelf(), "The game refused the staged Faded Depths payload");
        System.out.println("DEPTHS_VERSION_ADMISSION_PASS");

        Class<?> committer = Class.forName("com.fadedmods.fadeddepths.world.NativeCommitter");
        var legacyUpdate = committer.getDeclaredField("UPDATE_LEGACY_BUILDINGS");
        legacyUpdate.setAccessible(true);
        check((legacyUpdate.get(null) == null) == rc1, "Unexpected compatibility resolution for IsoChunk");
        if (rc1) {
            var update = committer.getDeclaredMethod("updateLegacyBuildings", IsoChunk.class);
            update.setAccessible(true);
            update.invoke(null, new Object[]{null});
        }

        LuaManager.init();
        Path payload = installed.resolve("42/media/lua");
        int files = 0;
        try (var paths = Files.walk(payload)) {
            for (Path file : paths.filter(path -> path.toString().endsWith(".lua")).toList()) {
                try (var reader = Files.newBufferedReader(file)) {
                    check(LuaCompiler.loadis(reader, file.toString(), LuaManager.env) != null, "Invalid " + file);
                    files++;
                }
            }
        }
        check(files == 11, "Unexpected Faded Depths Lua inventory");
        System.out.println("DEPTHS_KAHLUA_PARSE_PASS " + files);
        LuaManager.RunLua(payload.resolve("shared/FadedDepths/FadedDepths.lua").toString());
        LuaManager.RunLua(payload.resolve("shared/FadedDepths/JavaBridge.lua").toString());
        LuaManager.env.rawset("DepthsFixtureExpectedBuild", rc1 ? "42.23.0" : "42.22.2");
        Path script = fixtureLua.resolve("depths_probe.lua");
        Files.writeString(script, """
                assert(FadedDepths.VERSION == "1.1.3")
                local java = FadedDepths.Java
                assert(java.isAvailable(), "Faded Depths rejected its Java bridge")
                assert(java._state.gameBuild == DepthsFixtureExpectedBuild)
                assert(java._state.pluginVersion == FadedDepths.VERSION)
                assert(type(java._javaStatus()) == "number")
                return true
                """);
        check(Boolean.TRUE.equals(LuaManager.RunLua(script.toString())), "Native Lua handshake was rejected");
        System.out.println("DEPTHS_LUA_BRIDGE_PASS");
    }

    private static void check(boolean condition, String error) {
        if (!condition) throw new AssertionError(error);
    }
}
