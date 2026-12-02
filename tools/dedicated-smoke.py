"""Four isolated PZ boots: baseline, mid-save addition, native donor commits and saved replay.
Human descent, pathfinding, death-save and two-client acceptance stay separate.
"""
from pathlib import Path
import json
import os
import shutil
import subprocess
import time
import uuid
import argparse
import hashlib

ROOT = Path(__file__).resolve().parents[1]
PZ = Path(r"E:\SteamLibrary\steamapps\common\ProjectZomboid")
PROBE = r'''
if isClient() then return end
require "FadedDepths/JavaBridge"
local tests=__ENTRANCES__
local ticks,index,started,session,digest,finished=0,1,0,nil,nil,false
Events.OnTick.Add(function()
    if finished then return end
    ticks=ticks+1
    if ticks%60~=0 or not FadedDepths.Java.isAvailable() then return end
    local ready=FadedDepths.Java._javaStatus()
    if ready~=1 and ready~=true then return end
    local entry=tests[index]
    local username="FadedDepthsSmoke"..tostring(index)
    if not session then
        local ok,s,f,d=FadedDepths.Java._javaRequestEntrance(username,entry.id,entry.x,entry.y,0)
        if ok~=1 and ok~=true then print("[FadedDepthsSmoke] FAIL request "..tostring(s)); finished=true; return end
        session=s; digest=d; started=ticks
        FadedDepths.Java._javaClientReady(session,username,digest)
        print("[FadedDepthsSmoke] COMMIT requested "..tostring(f))
        return
    end
    local ok,f,d,x,y,z=FadedDepths.Java._javaTransfer(session)
    if ok==1 or ok==true then
        local square=getCell():getGridSquare(x,y,z)
        if not square or not square:getFloor() or not square:getChunk() then
            print("[FadedDepthsSmoke] FAIL destination floor/chunk missing"); finished=true; return
        end
        if not square:getRoom() then print("[FadedDepthsSmoke] FAIL RoomDef missing"); finished=true; return end
        local saved=ModData.getOrCreate("FadedDepthsSmoke")
        local count=square:getObjects():size()
        local previous=saved[tostring(f)]
        if previous and (previous.digest~=d or previous.objects~=count) then
            print("[FadedDepthsSmoke] FAIL saved geometry or object count changed"); finished=true; return
        end
        saved[tostring(f)]={digest=d,objects=count}
        local work=FadedDepths.Java._javaStartNode(username,"underground:POWER:0")
        if work==1 or work==true then print("[FadedDepthsSmoke] FAIL absent actor accepted"); finished=true; return end
        print("[FadedDepthsSmoke] FLOOR_OK floor="..tostring(f).." room=true objects="..tostring(count).." x="..tostring(x).." y="..tostring(y))
        session=nil; index=index+1
        if index>#tests then print("[FadedDepthsSmoke] ENGINE_COMMIT_OK donors=3 metadata=true replay=true"); finished=true end
    elseif tostring(f):find("commit failed",1,true) or ticks-started>1200 then
        local _,diag=FadedDepths.Java._javaDiagnostics()
        print("[FadedDepthsSmoke] FAIL commit "..tostring(f).." "..tostring(diag)); finished=true
    end
end)
'''


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--game-dir", type=Path, default=PZ)
    parser.add_argument("--java", type=Path, help="Use this Java runtime for the isolated boots")
    parser.add_argument("--agent", type=Path, help="Use this FJL agent for the isolated boots")
    parser.add_argument("--bridge-dir", type=Path, default=Path.home()/"Zomboid/mods/FadedJavaLoaderBridge")
    parser.add_argument("--game-version", help="Version and revision for the isolated user cache")
    parser.add_argument("--port", type=int, default=17861, help="First loopback test port")
    parser.add_argument("--resume-own-run", type=Path)
    parser.add_argument("--resume-replay", action="store_true", help="Reuse proven boots 0-2; rerun the saved native replay")
    parser.add_argument("--resume-commit", action="store_true", help="Reuse proven baseline and mid-save boots; rerun only native commit")
    options=parser.parse_args()
    game=options.game_dir.resolve(strict=True)
    game_jar=game/"projectzomboid.jar"
    with game_jar.open("rb") as game_file:
        game_hash=hashlib.file_digest(game_file,"sha256").hexdigest()
    if not 1024 <= options.port <= 65532:
        parser.error("--port must be between 1024 and 65532")
    java=(options.java or (game/"jre64/bin/java.exe" if os.name=="nt" else Path(shutil.which("java") or "java"))).resolve(strict=True)
    agent=(options.agent or game/"FadedJavaLoader/FadedJavaLoader-Agent.jar").resolve(strict=True)
    build_line=options.game_version or (Path.home()/"Zomboid/version.txt").read_text(encoding="utf-8").strip()
    run=options.resume_own_run.resolve() if options.resume_own_run else ROOT/"runtime"/(
        "dedicated-smoke-"+time.strftime("%Y%m%d-%H%M%S")+"-"+uuid.uuid4().hex[:8])
    if not run.resolve().is_relative_to((ROOT/"runtime").resolve()) or not run.name.startswith("dedicated-smoke-"):
        raise ValueError("Test cache must remain inside this repository's owned runtime directory")
    cache=run/"cache"; mods=cache/"mods"; server=cache/"Server"
    server.mkdir(parents=True,exist_ok=True); mods.mkdir(exist_ok=True)
    for name in ("42","common"): shutil.copytree(ROOT/name,mods/"FadedDepths"/name,dirs_exist_ok=True)
    shutil.copyfile(ROOT/"mod.info",mods/"FadedDepths/mod.info")
    shutil.copytree(options.bridge_dir,mods/"FadedJavaLoaderBridge",dirs_exist_ok=True)
    (cache/"version.txt").write_text(build_line+"\n",encoding="utf-8")
    metadata=(mods/"FadedDepths/42/mod.info").read_text(encoding="utf-8").splitlines()
    version,=[line.removeprefix("modversion=") for line in metadata if line.startswith("modversion=")]
    jar=mods/"FadedDepths/42/java"/f"FadedDepths-{version}.jar"
    with jar.open("rb") as plugin_file:
        plugin_hash=hashlib.file_digest(plugin_file,"sha256").hexdigest()
    probe=mods/"FadedDepthsSmokeProbe/42/media/lua/server"; probe.mkdir(parents=True,exist_ok=True)
    (mods/"FadedDepthsSmokeProbe/42/mod.info").write_text("name=Faded Depths isolated smoke\nid=FadedDepthsSmokeProbe\nrequire=FadedDepths\n",encoding="utf-8")
    import csv
    rows=list(csv.reader((ROOT/"java-src/src/main/resources/fadeddepths/underground-entrances.csv").open(encoding="utf-8"),delimiter="|"))[1:]
    choices=[next(r for r in rows if r[0].startswith("donor_3810188405_") and r[1]=="West Point"),
             next(r for r in rows if r[0].startswith("donor_3810990637_") and r[1]=="West Point"),
             next(r for r in rows if r[0].startswith("donor_3811471690_"))]
    entries=["{id=\"\",x=12811,y=2472}"]+["{id="+json.dumps(r[0])+",x="+r[4]+",y="+r[5]+"}" for r in choices]
    (probe/"FadedDepthsSmokeProbe.lua").write_text(PROBE.replace("__ENTRANCES__","{"+",".join(entries)+"}"),encoding="utf-8")
    for layer in ("42", "common"):
        for folder in ("AnimSets", "actiongroups"):
            (mods/"FadedDepthsSmokeProbe"/layer/"media"/folder).mkdir(parents=True,exist_ok=True)
    result={"run":str(run),"gameBuild":build_line,"gameJarSha256":game_hash,"boots":[],
            "humanTests":"Not run: player descent, lighting/pathfinding, death-save and two-client multiplayer."}
    admin=uuid.uuid4().hex
    if options.resume_own_run:
        previous=json.loads((run/"result.json").read_text())
        if previous.get("gameJarSha256",game_hash)!=game_hash:
            raise ValueError("The saved smoke run used a different game JAR")
        if any(boot.get("pluginSha256")!=plugin_hash for boot in previous["boots"]):
            raise ValueError("The saved smoke run used a different Faded Depths JAR")
        if not previous["boots"] or previous["boots"][0]["outcome"]!="baseline-started":
            raise ValueError("Cannot resume without a proven baseline boot")
        result["boots"].append(previous["boots"][0])
        if options.resume_commit or options.resume_replay:
            if len(previous["boots"])<2 or previous["boots"][1]["outcome"]!="mid-save-restart-required":
                raise ValueError("Cannot resume commit without a proven mid-save restart gate")
            result["boots"].append(previous["boots"][1])
            if options.resume_replay:
                if len(previous["boots"])<3 or previous["boots"][2]["outcome"]!="engine-commit-passed":
                    raise ValueError("Cannot replay without proven native donor commits")
                result["boots"].append(previous["boots"][2])
    elif options.resume_commit or options.resume_replay:
        raise ValueError("--resume-commit requires --resume-own-run")
    for phase,enabled in enumerate(("FadedJavaLoaderBridge","FadedJavaLoaderBridge;FadedDepths",*(["FadedJavaLoaderBridge;FadedDepths;FadedDepthsSmokeProbe"]*2))):
        if options.resume_own_run and (phase==0 or ((options.resume_commit or options.resume_replay) and phase==1)
                or (options.resume_replay and phase==2)): continue
        (server/"fadeddepths-smoke.ini").write_text(
            "Mods="+enabled+"\nMap=Muldraugh, KY\nWorkshopItems=\nPublic=false\nOpen=false\nPauseEmpty=false\n"
            f"DefaultPort={options.port}\nUDPPort={options.port+1}\nRCONPort=0\nMaxPlayers=4\n",encoding="utf-8")
        log=run/f"boot-{phase}.log"
        temp=cache/"temp"; temp.mkdir(exist_ok=True)
        native_paths=os.pathsep.join(map(str,(game,game/"natives",game/"natives/win64",game/"natives/linux64")))
        command=[str(java),"-javaagent:"+str(agent),
                 "--enable-native-access=ALL-UNNAMED","--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
                 "-Xmx3g","-XX:ActiveProcessorCount=2","-Duser.home="+str(cache),
                 "-Djava.io.tmpdir="+str(temp),"-Dfjl.zomboidHome="+str(cache),
                 "-Dfjl.gameRoot="+str(game),"-Dfjl.serverName=fadeddepths-smoke","-Djava.library.path="+native_paths,
                 "-cp",os.pathsep.join(map(str,(game_jar,game))),"zombie.network.GameServer",
                 "-cachedir="+str(cache),"-servername","fadeddepths-smoke",
                 "-ip","127.0.0.1","-adminpassword",admin,"-nosteam"]
        print(f"Starting isolated dedicated boot {phase}; log={log}",flush=True)
        with log.open("wb") as out:
            process=subprocess.Popen(command,cwd=game,stdin=subprocess.PIPE,stdout=out,stderr=subprocess.STDOUT,
                                     creationflags=getattr(subprocess,"CREATE_NO_WINDOW",0))
            deadline=time.monotonic()+240; started=None; outcome="timeout"
            try:
                while time.monotonic()<deadline and process.poll() is None:
                    body=log.read_text(encoding="utf-8",errors="replace")
                    if "*** SERVER STARTED ****" in body and started is None: started=time.monotonic()
                    if "[FadedDepthsSmoke] FAIL" in body: outcome="engine-commit-failed"; break
                    if "[FadedDepths] FAIL CLOSED:" in body: outcome="mod-fail-closed"; break
                    if phase and "[FadedDepths] Java bridge unavailable" in body: outcome="bridge-unavailable"; break
                    if phase>=2 and "ENGINE_COMMIT_OK" in body: outcome="engine-commit-passed"; break
                    if phase==0 and started and time.monotonic()-started>=24: outcome="baseline-started"; break
                    if phase==1 and started and "[FadedDepths] world init: restart-required" in body: outcome="mid-save-restart-required"; break
                    time.sleep(1)
                if process.poll() is not None: outcome="process-exited"
                if process.poll() is None:
                    process.stdin.write(b"save\nquit\n"); process.stdin.flush()
                    try: process.wait(timeout=35)
                    except subprocess.TimeoutExpired: process.terminate(); process.wait(timeout=10)
            finally:
                if process.poll() is None: process.kill(); process.wait(timeout=10)
        result["boots"].append({"pluginSha256":plugin_hash,"phase":phase,"outcome":outcome,"log":str(log),"exitCode":process.returncode})
        print(f"Boot {phase}: {outcome}",flush=True)
        if outcome not in ("baseline-started","mid-save-restart-required","engine-commit-passed"): break
    result["passed"]=len(result["boots"])==4 and result["boots"][-1]["outcome"]=="engine-commit-passed"
    (run/"result.json").write_text(json.dumps(result,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(result,indent=2),flush=True)
    return 0 if result["passed"] else 1


if __name__=="__main__": raise SystemExit(main())
