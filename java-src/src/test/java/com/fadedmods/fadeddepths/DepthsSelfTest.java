package com.fadedmods.fadeddepths;

import com.fadedmods.fadeddepths.dungeon.TransitionSession;
import com.fadedmods.fadeddepths.modules.ModuleLibrary;
import com.fadedmods.fadeddepths.modules.ModuleTemplate;
import com.fadedmods.fadeddepths.net.Digest;
import com.fadedmods.fadeddepths.persist.AtomicRegistryStore;
import com.fadedmods.fadeddepths.persist.DepthsRegistry;
import com.fadedmods.fadeddepths.persist.FloorRecord;
import com.fadedmods.fadeddepths.persist.FloorState;
import com.fadedmods.fadeddepths.place.FakeWorldProbe;
import com.fadedmods.fadeddepths.place.MigrationPlanner;
import com.fadedmods.fadeddepths.place.NativeInPlaceAuditor;
import com.fadedmods.fadeddepths.place.PlacementMode;
import com.fadedmods.fadeddepths.plan.FloorGenerator;
import com.fadedmods.fadeddepths.plan.FloorKind;
import com.fadedmods.fadeddepths.plan.FloorPlan;
import com.fadedmods.fadeddepths.rng.DepthsRng;
import com.fadedmods.fadeddepths.station.LouisvilleStationService;
import com.fadedmods.fadeddepths.validate.FloorValidator;
import com.fadedmods.fadeddepths.validate.ValidationReport;
import com.fadedmods.fadeddepths.world.InstanceAllocator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class DepthsSelfTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        rngDeterminism();
        twoConnectedFloors();
        stationAssembles();
        validatorRejectsDisconnected();
        registryAtomicRoundTrip();
        noRegenerateCommitted();
        digestMismatch();
        concurrentParties();
        unsafeNativeRejected();
        instanceCellsUnique();
        mapStackOccupancy();
        moduleOverrideParse();
        migrationExistingSave();
        restartDoesNotMoveFloors();
        packetBudget();
        if (failed > 0) {
            throw new IllegalStateException("Faded Depths self-test failed " + failed + " / " + (passed + failed));
        }
        System.out.println("FADED_DEPTHS_SELF_TEST_OK tests=" + passed
                + " generator=" + FadedDepths.GENERATOR_VERSION
                + " schema=" + FadedDepths.SCHEMA_VERSION);
    }

    private static void rngDeterminism() {
        DepthsRng a = DepthsRng.stream(42L, "dungeon-1", 1);
        DepthsRng b = DepthsRng.stream(42L, "dungeon-1", 1);
        List<Integer> left = new ArrayList<>();
        List<Integer> right = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            left.add(a.nextInt(1, 100));
            right.add(b.nextInt(1, 100));
        }
        require(left.equals(right), "rng streams diverged");
        require(DepthsRng.hash("A") != DepthsRng.hash("B"), "hash collision on distinct strings");
        pass("rngDeterminism");
    }

    private static void twoConnectedFloors() {
        ModuleLibrary library = new ModuleLibrary();
        FloorGenerator generator = new FloorGenerator(library);
        FloorPlan one = generator.generateValidated(FloorGenerator.Request.dungeon(
                "dungeon-1", 1, 12345L, 28816, 28816, 96, 96, ""));
        FloorPlan two = generator.generateValidated(FloorGenerator.Request.dungeon(
                "dungeon-2", 2, 12345L, 29416, 28816, 98, 96, "dungeon-1"));
        ValidationReport r1 = FloorValidator.validate(one);
        ValidationReport r2 = FloorValidator.validate(two);
        require(r1.ok(), "floor 1 invalid: " + r1.summary());
        require(r2.ok(), "floor 2 invalid: " + r2.summary());
        require(one.deeperExit() != null, "floor 1 missing deeper exit");
        require(two.entrance() != null, "floor 2 missing entrance");
        require(one.rooms.size() >= 2, "floor 1 too few rooms");
        require(!one.tiles.isEmpty() && !two.tiles.isEmpty(), "baked tiles missing");
        require(!one.digest().equals(two.digest()), "distinct floors must have distinct digests");
        FloorPlan oneAgain = generator.generateValidated(FloorGenerator.Request.dungeon(
                "dungeon-1", 1, 12345L, 28816, 28816, 96, 96, ""));
        require(one.digest().equals(oneAgain.digest()), "same seed must rebake identically");
        pass("twoConnectedFloors");
    }

    private static void stationAssembles() {
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.registry.worldId = "test";
        runtime.registry.worldSeed = 99L;
        runtime.registry.placementMode = PlacementMode.SAFE_INSTANCE;
        FloorRecord station = LouisvilleStationService.ensureStation(runtime, new FakeWorldProbe());
        require(station.kind == FloorKind.STATION, "station kind");
        require(FloorValidator.validate(station.plan).ok(), "station invalid");
        require(station.plan.rooms.stream().anyMatch(room -> "concourse".equals(room.role)
                || "platform".equals(room.role) || "ticket".equals(room.role)), "station roles");
        pass("stationAssembles");
    }

    private static void validatorRejectsDisconnected() {
        FloorPlan plan = new FloorPlan();
        plan.floorId = "bad";
        plan.width = 16;
        plan.height = 16;
        plan.rooms.add(new com.fadedmods.fadeddepths.plan.RoomNode(0, 0, 0, 7, 7));
        plan.rooms.get(0).mandatory = true;
        var orphan = new com.fadedmods.fadeddepths.plan.RoomNode(1, 10, 10, 15, 15);
        orphan.mandatory = true;
        orphan.objective = true;
        plan.rooms.add(orphan);
        plan.entranceRoomId = 0;
        plan.transitions.add(new com.fadedmods.fadeddepths.plan.TransitionMark(
                "in", "entrance", 1, 1, -1, -1, com.fadedmods.fadeddepths.plan.Dir.S));
        ValidationReport report = FloorValidator.validate(plan);
        require(!report.ok(), "validator must reject disconnected mandatory rooms");
        pass("validatorRejectsDisconnected");
    }

    private static void registryAtomicRoundTrip() throws Exception {
        Path dir = Files.createTempDirectory("faded-depths-registry");
        Path file = dir.resolve("faded_depths.bin");
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.setStore(file);
        runtime.registry.worldId = "alpha";
        runtime.registry.worldSeed = 7L;
        runtime.registry.moduleSetDigest = runtime.modules.digest();
        FloorRecord floor = runtime.reserveOrGet("dungeon-1", FloorKind.DUNGEON, 1, "");
        runtime.generateNow(floor);
        runtime.markCommitted("dungeon-1");
        runtime.persist();
        DepthsRegistry loaded = new AtomicRegistryStore(file).load();
        require("alpha".equals(loaded.worldId), "world id");
        require(loaded.floor("dungeon-1") != null, "floor missing after load");
        require(loaded.floor("dungeon-1").plan != null, "plan missing after load");
        require(loaded.floor("dungeon-1").planDigest.equals(floor.planDigest), "digest drifted");
        pass("registryAtomicRoundTrip");
    }

    private static void noRegenerateCommitted() {
        DepthsRuntime runtime = new DepthsRuntime();
        FloorRecord floor = runtime.reserveOrGet("dungeon-1", FloorKind.DUNGEON, 1, "");
        runtime.registry.worldSeed = 55L;
        runtime.generateNow(floor);
        String digest = floor.planDigest;
        int tiles = floor.plan.tiles.size();
        runtime.markCommitted("dungeon-1");
        FloorRecord again = runtime.generateNow(floor);
        require(digest.equals(again.planDigest), "committed floor regenerated");
        require(tiles == again.plan.tiles.size(), "committed tile list changed");
        pass("noRegenerateCommitted");
    }

    private static void digestMismatch() {
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.registry.worldSeed = 3L;
        runtime.registry.restartRequired = false;
        runtime.sandbox.enabled = true;
        FloorRecord station = runtime.reserveOrGet("station", FloorKind.STATION, 0, "");
        runtime.generateNow(station);
        runtime.markCommitted("station");
        TransitionSession session = runtime.beginTransition("Ada", "station", 1);
        runtime.markCommitted(session.toFloorId);
        boolean threw = false;
        try {
            runtime.clientReady(session.sessionId, "Ada", "not-the-digest");
        } catch (IllegalStateException failure) {
            threw = true;
            require(failure.getMessage().contains("digest"), "mismatch message");
        }
        require(threw, "digest mismatch must fail closed");
        pass("digestMismatch");
    }

    private static void concurrentParties() {
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.registry.worldSeed = 11L;
        runtime.registry.restartRequired = false;
        TransitionSession a = runtime.beginTransition("Ada", "", 1);
        TransitionSession b = runtime.beginTransition("Bea", "", 1);
        require(a.toFloorId.equals(b.toFloorId), "same depth should reuse one floor");
        runtime.markCommitted(a.toFloorId);
        runtime.clientReady(a.sessionId, "Ada", a.digest);
        runtime.clientReady(b.sessionId, "Bea", b.digest);
        require(runtime.canTransfer(a) || a.destinationCommitted, "party A destination");
        require(b.toFloorId.equals(a.toFloorId), "parties must not duplicate the same depth");
        pass("concurrentParties");
    }

    private static void unsafeNativeRejected() {
        FakeWorldProbe probe = new FakeWorldProbe();
        probe.explored.add("1601:309");
        probe.players = true;
        var report = NativeInPlaceAuditor.auditDefaultStation(probe);
        require(!report.safe(), "unsafe native placement must be rejected");
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.registry.worldId = "save";
        runtime.registry.worldSeed = 1L;
        runtime.registry.placementMode = PlacementMode.NATIVE_IN_PLACE;
        MigrationPlanner.Plan plan = MigrationPlanner.build(runtime.registry, probe, true);
        require(!plan.ok, "migration must fail closed");
        pass("unsafeNativeRejected");
    }

    private static void instanceCellsUnique() {
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.worldProbe = new FakeWorldProbe();
        FloorRecord a = runtime.reserveOrGet("dungeon-1", FloorKind.DUNGEON, 1, "");
        FloorRecord b = runtime.reserveOrGet("dungeon-2", FloorKind.DUNGEON, 2, "dungeon-1");
        require(a.cellX != b.cellX || a.cellY != b.cellY, "instance cells collided");
        require(!InstanceAllocator.conflictsWithMap(a.cellX, a.cellY), "instance overlaps map");
        require(a.cellX >= 200 && a.cellY >= 200, "instance origin must sit past Knox/RVs/ITR");
        pass("instanceCellsUnique");
    }

    private static void mapStackOccupancy() {
        require(com.fadedmods.fadeddepths.world.MapOccupancy.isReservedByKnownMaps(42, 8),
                "Louisville cell must be reserved");
        require(com.fadedmods.fadeddepths.world.MapOccupancy.isReservedByKnownMaps(96, 96),
                "old 96,96 origin overlaps Knox Reborn");
        require(com.fadedmods.fadeddepths.world.MapOccupancy.isReservedByKnownMaps(100, 80),
                "RVs Reborn interior band");
        require(com.fadedmods.fadeddepths.world.MapOccupancy.isReservedByKnownMaps(151, 11),
                "Into The River vessel cells");
        require(!com.fadedmods.fadeddepths.world.MapOccupancy.isReservedByKnownMaps(200, 200),
                "200,200 must be free of known map packs");
        FakeWorldProbe probe = new FakeWorldProbe();
        require(InstanceAllocator.conflictsWithMap(121, 121, probe), "knox max cell");
        require(!InstanceAllocator.conflictsWithMap(200, 200, probe), "depths origin");
        pass("mapStackOccupancy");
    }

    private static void moduleOverrideParse() {
        String json = """
                {"id":"dungeon_custom","kind":"dungeon","role":"armory","loot":"weapons",
                "roomDefName":"gunstore","width":7,"height":7,"weight":5,"connectors":"N,S"}
                """;
        ModuleTemplate template = ModuleLibrary.parseSimpleJson(json);
        require(template != null && "dungeon_custom".equals(template.id), "parse id");
        require(template.connectors.size() == 2, "connectors");
        pass("moduleOverrideParse");
    }

    private static void migrationExistingSave() {
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.sandbox.placementMode = PlacementMode.NEW_WORLD_NATIVE;
        Path dir;
        try {
            dir = Files.createTempDirectory("fd-mig");
        } catch (Exception failure) {
            throw new RuntimeException(failure);
        }
        runtime.setStore(dir.resolve("faded_depths.bin"));
        runtime.loadOrCreate("existing", 123L, true, new FakeWorldProbe());
        require(runtime.registry.placementMode == PlacementMode.SAFE_INSTANCE,
                "existing save must default to SAFE_INSTANCE");
        require(runtime.registry.restartRequired, "first boot requires restart");
        pass("migrationExistingSave");
    }

    private static void restartDoesNotMoveFloors() {
        DepthsRuntime runtime = new DepthsRuntime();
        runtime.registry.worldSeed = 21L;
        FloorRecord floor = runtime.reserveOrGet("dungeon-1", FloorKind.DUNGEON, 1, "");
        runtime.generateNow(floor);
        int x = floor.originX;
        int y = floor.originY;
        runtime.markCommitted("dungeon-1");
        FloorRecord again = runtime.reserveOrGet("dungeon-1", FloorKind.DUNGEON, 1, "");
        require(again.originX == x && again.originY == y, "committed coordinates moved");
        pass("restartDoesNotMoveFloors");
    }

    private static void packetBudget() {
        var budget = new com.fadedmods.fadeddepths.net.PacketBudget();
        budget.setLimit(2);
        budget.beginTick();
        require(budget.tryConsume(), "first packet");
        require(budget.tryConsume(), "second packet");
        require(!budget.tryConsume(), "over budget must drop");
        require(budget.dropped() == 1, "drop count");
        pass("packetBudget");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            failed++;
            throw new IllegalStateException(message);
        }
    }

    private static void pass(String name) {
        passed++;
        System.out.println("PASS " + name);
    }
}
