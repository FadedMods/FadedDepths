package com.fadedmods.fadeddepths;

import com.fadedmods.fadeddepths.entrance.HiddenEntranceCatalog;
import com.fadedmods.fadeddepths.persist.*;
import com.fadedmods.fadeddepths.plan.*;
import com.fadedmods.fadeddepths.underground.*;
import com.fadedmods.fadeddepths.validate.FloorValidator;
import com.fadedmods.fadeddepths.world.InstanceAllocator;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Integration/policy tests for donor systems, save upgrades and adversarial commands. */
public final class UndergroundSelfTest {
    private static int passed;
    public static void main(String[] args) throws Exception {
        donorCatalog(); networkBranches(); allFloorsConnected(); timingAndReplay(); toolAndDistance();
        concurrentClaims(); utilitiesAndAir(); discoveryAndPersistence(); schema2Upgrade();
        oldGeometryAndReservations(); digestCoversTiles(); transitionMembershipAndReplay(); farEntranceRejected();
        automaticRestart(); chunkPreparationAndBudget(); occupiedFloorReentry();
        System.out.println("FADED_DEPTHS_UNDERGROUND_TEST_OK tests=" + passed);
    }
    private static DepthsRuntime runtime() {
        DepthsRuntime r = new DepthsRuntime(); r.registry.worldSeed = 77L; r.registry.worldId = "underground-test";
        return r;
    }
    private static FloorRecord floor(DepthsRuntime r, int depth) {
        FloorRecord f = r.reserveOrGet("dungeon-" + depth, FloorKind.DUNGEON, depth, "");
        r.generateNow(f); r.markCommitted(f.floorId); return f;
    }
    private static UndergroundService.Actor actor(String name, UndergroundPlanner.Node n, boolean tool) {
        return new UndergroundService.Actor(name, n.x(), n.y(), n.z(), true, tool);
    }
    private static UndergroundPlanner.Node node(FloorRecord f, UndergroundPlanner.Type type) {
        return UndergroundPlanner.nodes(f.plan).stream().filter(n -> n.type() == type).findFirst().orElseThrow();
    }
    private static void require(boolean ok, String reason) { if (!ok) throw new AssertionError(reason); }
    private static void pass(String name) { passed++; System.out.println("PASS underground." + name); }
    private static void donorCatalog() {
        require(!com.fadedmods.fadeddepths.world.MapOccupancy.presenceOwnsCell("OUT_OF_BOUNDS"), "empty B42 cell rejected");
        require(!com.fadedmods.fadeddepths.world.MapOccupancy.presenceOwnsCell("NOT_LOADED"), "null grid slot rejected");
        require(com.fadedmods.fadeddepths.world.MapOccupancy.presenceOwnsCell("LOADED"), "loaded map ownership ignored");
        var entries = HiddenEntranceCatalog.all();
        for (String donor : List.of("3810188405", "3810990637", "3811471690"))
            require(entries.stream().anyMatch(e -> e.id.startsWith("donor_" + donor)), "missing donor " + donor);
        require(entries.stream().map(e -> e.id).distinct().count() == entries.size(), "duplicate entrance IDs");
        for (var e : entries) require(HiddenEntranceCatalog.nearest(e.x, e.y, e.z) != null, "spatial lookup missed " + e.id);
        pass("donorCatalog");
    }
    private static void chunkPreparationAndBudget() {
        var queue = new com.fadedmods.fadeddepths.world.SquareBudgetQueue();
        queue.setBudget(2);
        var tiles = List.of(new TileOp(51216,51216,-1,TileKind.FLOOR,"floor"),
                new TileOp(51216,51264,-1,TileKind.WALL_N,"wall"));
        queue.enqueue("edge-test", tiles);
        var ready = new java.util.concurrent.atomic.AtomicBoolean(false);
        var writes = new java.util.concurrent.atomic.AtomicInteger();
        var finalized = new java.util.ArrayList<com.fadedmods.fadeddepths.world.SquareBudgetQueue.ChunkKey>();
        var completed = new java.util.concurrent.atomic.AtomicInteger();
        java.util.function.Consumer<com.fadedmods.fadeddepths.world.SquareBudgetQueue.Job> done = j -> completed.incrementAndGet();
        require(queue.drain(j -> ready.get(), t -> writes.incrementAndGet(), finalized::add, j -> {}, done)==0,
                "unloaded chunks consumed writes");
        require(writes.get()==0 && queue.current().cursor==0, "unloaded job advanced");
        ready.set(true);
        for (int tick=0; tick<8 && queue.depth()>0; tick++) {
            int before=finalized.size();
            require(queue.drain(j -> ready.get(), t -> writes.incrementAndGet(), finalized::add, j -> {}, done)<=2, "operation budget exceeded");
            require(finalized.size()-before<=1, "unbounded chunk finalization");
        }
        require(writes.get()==2 && finalized.size()==2 && completed.get()==1, "edge chunk not finalized exactly once");
        var floor = new FloorRecord(); floor.originX=51216; floor.originY=51216; floor.width=72; floor.height=48;
        require(floor.occupiedChunks().contains("6402:6408"), "inclusive BSP wall chunk omitted");
        pass("chunkPreparationAndBudget");
    }
    private static void occupiedFloorReentry() {
        var runtime = runtime(); var floor = floor(runtime, 1);
        floor.state = FloorState.ACTIVE; floor.occupancy=1;
        var power=node(floor,UndergroundPlanner.Type.POWER);
        com.fadedmods.fadeddepths.lua.LuaBridge.enqueueCommit(runtime,floor.floorId);
        require(floor.state==FloorState.ACTIVE && runtime.queue.depth()==1, "re-entry suspended an occupied floor");
        require(runtime.underground.start(actor("ExistingPlayer",power,false),power.id()).ok(), "re-entry disabled existing player's work");
        pass("occupiedFloorReentry"); runtime.shutdown();
    }
    private static void networkBranches() {
        try (var r = new RuntimeScope()) {
            var a = HiddenEntranceCatalog.all().stream().filter(e -> e.id.startsWith("donor_") && e.town.equals("West Point")).findFirst().orElseThrow();
            var b = HiddenEntranceCatalog.all().stream().filter(e -> e.id.startsWith("donor_") && e.town.equals("Rosewood")).findFirst().orElseThrow();
            var wa = r.runtime.beginSurfaceEntrance("Ada", a.id, a.x, a.y, 0);
            var wb = r.runtime.beginSurfaceEntrance("Bo", b.id, b.x, b.y, 0);
            require(!wa.toFloorId.equals(wb.toFloorId), "towns share a hub");
            require(!r.runtime.registry.floor(wa.toFloorId).occupiedChunks().equals(r.runtime.registry.floor(wb.toFloorId).occupiedChunks()), "branches overlap");
            r.runtime.markCommitted(wa.toFloorId);
            r.runtime.clientReady(wa.sessionId, "Ada", wa.digest);
            r.runtime.transferIfReady(wa);
            var deeper = r.runtime.beginTransition("Ada", wa.toFloorId, 1);
            require(deeper.toFloorId.startsWith("district-west-point/"), "descent escaped district");
            r.runtime.markCommitted(deeper.toFloorId);
            r.runtime.clientReady(deeper.sessionId, "Ada", deeper.digest);
            r.runtime.transferIfReady(deeper);
            var back = r.runtime.beginTransition("Ada", deeper.toFloorId, -1);
            require(back.toFloorId.equals(wa.toFloorId), "ascent changed branch");
            var well=HiddenEntranceCatalog.all().stream().filter(e -> e.id.startsWith("donor_3811471690")).findFirst().orElseThrow();
            var cave=r.runtime.beginSurfaceEntrance("Cal", well.id, well.x, well.y, 0);
            var caveFloor=r.runtime.registry.floor(cave.toFloorId);
            require("fungal".equals(caveFloor.plan.themeId), "dry well did not enter a cave");
            require(caveFloor.plan.entrance().targetDepthDelta < -caveFloor.depth, "well cannot return directly to the surface");
        }
        pass("networkBranches");
    }
    private static void allFloorsConnected() {
        var generator = new FloorGenerator(new com.fadedmods.fadeddepths.modules.ModuleLibrary());
        for (long seed : new long[]{1, 77, 991}) for (int depth = 1; depth <= 64; depth++) {
            FloorPlan p = generator.generateValidated(FloorGenerator.Request.dungeon("stress-" + depth, depth, seed, 51216, 51216, 200, 200, ""));
            require(FloorValidator.validate(p).ok(), "unreachable plan " + depth);
            var nodes = UndergroundPlanner.nodes(p);
            require(nodes.stream().anyMatch(n -> n.type() == UndergroundPlanner.Type.POWER), "no power control");
            for (var n : nodes) require(p.roomAt(n.x(), n.y()) != null, "node outside a room");
            require(p.tiles.stream().filter(t -> t.kind == TileKind.FLOOR).count() == (long)p.width * p.height, "canal removed a walkable square");
        }
        pass("allFloorsConnected_192plans");
    }
    private static void timingAndReplay() {
        try (var r = new RuntimeScope()) {
            var f = floor(r.runtime, 1); var n = node(f, UndergroundPlanner.Type.CACHE);
            var time = new AtomicLong(100_000); var service = new UndergroundService(r.runtime, time::get); var a = actor("Ada", n, false);
            var start = service.start(a, n.id()); require(start.ok(), "cache work denied");
            require(!service.complete(a, start.ticket()).ok(), "early completion accepted");
            require(!service.complete(actor("Bo", n, false), start.ticket()).ok(), "stolen ticket accepted");
            time.addAndGet(6_000); require(service.complete(a, start.ticket()).ok(), "valid completion denied");
            require(!service.complete(a, start.ticket()).ok(), "replay delivered again");
            require(!service.start(a, n.id()).ok(), "depleted cache regrew");
            r.runtime.beginExpedition("Ada"); require(!service.start(a, n.id()).ok(), "new run reset resources");
        } pass("timingAndReplay");
    }
    private static void toolAndDistance() {
        try (var r = new RuntimeScope()) {
            var f = floor(r.runtime, 4); var n = node(f, UndergroundPlanner.Type.ORE);
            var clock = new AtomicLong(0); var s = new UndergroundService(r.runtime, clock::get);
            require(!s.start(actor("Ada", n, false), n.id()).ok(), "mining without pickaxe");
            var work = s.start(actor("Ada", n, true), n.id()); require(work.ok(), "mining with pickaxe denied");
            clock.set(9_000);
            require(!s.complete(new UndergroundService.Actor("Ada", n.x()+10,n.y(),n.z(),true,true),work.ticket()).ok(), "remote mining succeeded");
            clock.set(11_000); work = s.start(actor("Ada",n,true),n.id()); clock.set(20_000);
            require(!s.complete(actor("Ada",n,false),work.ticket()).ok(), "tool removal not checked");
            require(!s.start(new UndergroundService.Actor("Ada",n.x(),n.y(),0,true,true),n.id()).ok(), "surface actor worked underground");
            require(!s.start(new UndergroundService.Actor("Ada",n.x(),n.y(),n.z(),false,true),n.id()).ok(), "dead actor worked");
            r.runtime.authority=false; require(!s.start(actor("Ada",n,true),n.id()).ok(), "client authority accepted");
        } pass("toolDistanceAndAuthority");
    }
    private static void concurrentClaims() {
        try (var r = new RuntimeScope()) {
            var n = node(floor(r.runtime,1), UndergroundPlanner.Type.CACHE);
            var time = new AtomicLong(100_000); var s = new UndergroundService(r.runtime,time::get);
            var a=s.start(actor("Ada",n,false),n.id()); var b=s.start(actor("Bo",n,false),n.id()); time.addAndGet(6_000);
            require(s.complete(actor("Ada",n,false),a.ticket()).ok(), "first claim failed");
            require(!s.complete(actor("Bo",n,false),b.ticket()).ok(), "shared deposit duplicated");
            time.addAndGet(1_000); require(!s.start(actor("Ada",n,false),"forged-node").ok(), "forged node accepted");
        } pass("concurrentClaims");
    }
    private static void utilitiesAndAir() {
        try (var r = new RuntimeScope()) {
            var f=floor(r.runtime,1); var time=new AtomicLong(100_000); var s=new UndergroundService(r.runtime,time::get);
            var vent=node(f,UndergroundPlanner.Type.VENT); var pump=node(f,UndergroundPlanner.Type.PUMP);
            require(!s.start(actor("Ada",vent,false),vent.id()).ok(), "vent runs without power");
            int x=f.originX+f.width-1, y=f.originY+f.height-1;
            require(UndergroundService.air(f,x,y).flood()>0, "sewer has no flood pressure");
            for (var type : List.of(UndergroundPlanner.Type.POWER,UndergroundPlanner.Type.VENT,UndergroundPlanner.Type.PUMP)) {
                var n=node(f,type); var a=actor("Ada",n,false); var w=s.start(a,n.id()); require(w.ok(), "utility denied " + type);
                time.addAndGet(4_000); require(s.complete(a,w.ticket()).ok(), "utility failed " + type);
            }
            require(UndergroundService.air(f,x,y).level()==100, "vent did not improve air");
            require(UndergroundService.air(f,x,y).flood()==0, "pump did not drain pressure");
            var loaded=DepthsRegistry.fromBytes(r.runtime.registry.toBytes());
            require(UndergroundService.utility(loaded.floor(f.floorId),UndergroundPlanner.Type.POWER), "power lost on reload");
        } pass("utilitiesAndAir");
    }
    private static void discoveryAndPersistence() {
        try (var r = new RuntimeScope()) {
            var f=floor(r.runtime,1); var n=node(f,UndergroundPlanner.Type.POWER);
            var s=new UndergroundService(r.runtime,()->100_000); var snapshot=s.survey(actor("Ada",n,false));
            require(snapshot.get("explored").equals(1), "unvisited rooms leaked");
            require(((String)snapshot.get("rooms")).lines().count()==1, "undiscovered geometry leaked");
            require(!s.survey(actor("Ada",n,false)).get("ok").equals(true), "survey rate cap ignored");
            var loaded=DepthsRegistry.fromBytes(r.runtime.registry.toBytes());
            require(loaded.exploredRooms.get("Ada").size()==1, "survey not persisted");
            require(!loaded.exploredRooms.containsKey("Bo"), "knowledge shared without consent");
        } pass("discoveryAndPersistence");
    }
    private static void schema2Upgrade() {
        try (var r = new RuntimeScope()) {
            var f=floor(r.runtime,1); f.plan.generatorVersion=2; f.generatorVersion=2; f.planDigest=f.plan.digest();
            r.runtime.registry.schemaVersion=2;
            byte[] old=r.runtime.registry.toBytes(); var loaded=DepthsRegistry.fromBytes(old);
            require(loaded.schemaVersion==3 && loaded.exploredRooms.isEmpty(), "schema2 migration failed");
            require(loaded.floor(f.floorId).planDigest.equals(f.planDigest), "schema2 floor digest changed");
            require(UndergroundService.air(loaded.floor(f.floorId),0,0).level()==100, "old floor gained a hazard");
        } pass("schema2Upgrade");
    }
    private static void oldGeometryAndReservations() {
        try (var r = new RuntimeScope()) {
            var f=floor(r.runtime,1); f.originX=60016; f.originY=60016; f.cellX=200; f.cellY=200;
            var cells=InstanceAllocator.occupiedCells(r.runtime.registry);
            require(cells.contains("234:234") && cells.contains("200:200"), "old actual footprint unprotected");
            var slot=InstanceAllocator.allocate(r.runtime.registry,48,48);
            require(slot.originX()/256==slot.cellX() && slot.originY()/256==slot.cellY(), "wrong B42 cell math");
            require(f.originX==60016 && f.originY==60016, "old geometry moved");
        } pass("oldGeometryAndReservations");
    }
    private static void digestCoversTiles() {
        try (var r = new RuntimeScope()) {
            var f=floor(r.runtime,1); String digest=f.plan.digest(); f.plan.tiles.get(0).sprite="modified";
            require(!digest.equals(f.plan.digest()), "tile changes invisible to digest");
        } pass("digestCoversTiles");
    }
    private static void transitionMembershipAndReplay() {
        try (var r = new RuntimeScope()) {
            var transition=r.runtime.beginTransition("Ada","",1); r.runtime.markCommitted(transition.toFloorId);
            boolean rejected=false;
            try { r.runtime.clientReady(transition.sessionId,"Bo",transition.digest); } catch (IllegalStateException expected) { rejected=true; }
            require(rejected,"non-member acknowledged transition");
            r.runtime.clientReady(transition.sessionId,"Ada",transition.digest);
            require(Boolean.TRUE.equals(r.runtime.transferIfReady(transition).get("ok")),"transition failed");
            require(!Boolean.TRUE.equals(r.runtime.transferIfReady(transition).get("ok")),"replayed transfer changed occupancy");
        } pass("transitionMembershipAndReplay");
    }
    private static void farEntranceRejected() {
        try (var r = new RuntimeScope()) {
            boolean rejected=false;
            try { r.runtime.beginSurfaceEntrance("Ada","louisville_station",12811,15000,0); }
            catch (IllegalStateException expected) { rejected=true; }
            require(rejected,"distant Y accepted because X matched");
        } pass("farEntranceRejected");
    }
    private static void automaticRestart() throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("fdepths-restart-"); var file=dir.resolve("faded_depths.bin");
        try (var r = new RuntimeScope()) {
            r.runtime.setStore(file); r.runtime.registry.restartRequired=true; r.runtime.persist();
            r.runtime.loadOrCreate("underground-test",77,true,new com.fadedmods.fadeddepths.place.FakeWorldProbe());
            require(!r.runtime.registry.restartRequired && r.runtime.registry.firstBootComplete,"restart never unlocked travel");
        } pass("automaticRestart");
    }
    private static final class RuntimeScope implements AutoCloseable {
        final DepthsRuntime runtime=runtime();
        public void close() { runtime.shutdown(); }
    }
}
