"""Reproduce the licensed donor data/audio import without importing donor runtime code.

Only writes explicit FadedDepths destinations. Donor geometry, item registries,
tiledefs, surface patches and media/maps are deliberately excluded.
"""
from pathlib import Path
import hashlib
import json
import re
import shutil

ROOT = Path(__file__).resolve().parents[1]
WORKSHOP = Path(r"E:\SteamLibrary\steamapps\workshop\content\108600")
DONORS = {
    "3810188405": WORKSHOP / "3810188405/mods/Sewars/42/media",
    "3810990637": WORKSHOP / "3810990637/mods/TrueSewers/42/media",
    "3811471690": WORKSHOP / "3811471690/mods/HydeCoUnderGround/42/media",
}


def main():
    records, seen, inputs = [], set(), []

    def read(donor, relative):
        path = DONORS[donor] / relative
        payload = path.read_bytes()
        inputs.append({"donor": donor, "path": relative,
                       "sha256": hashlib.sha256(payload).hexdigest()})
        return payload.decode("utf-8-sig")

    def add(donor, town, label, kind, x, y):
        x, y = int(x), int(y)
        if (x, y) in seen:
            return
        seen.add((x, y))
        clean = lambda s: s.replace("|", " ").replace("\n", " ")
        records.append("|".join(map(str, (f"donor_{donor}_{x}_{y}", clean(town),
                                             kind, clean(label), x, y, 0, 2))))

    index = read("3810188405", "lua/shared/SEW/SEW_Index.lua")
    towns = dict(re.findall(r'I.towns\["([^"]+)"\] = \{ name = "([^"]+)"', index))
    bounds = re.findall(r'I.towns\["([^"]+)"\] = \{ name = "([^"]+)", x0 = (\d+), y0 = (\d+), x1 = (\d+), y1 = (\d+)', index)
    def town_for(x, y):
        x, y = int(x), int(y)
        def distance(b):
            _, _, x0, y0, x1, y1 = b
            return max(int(x0)-x, 0, x-int(x1))**2 + max(int(y0)-y, 0, y-int(y1))**2
        return min(bounds, key=distance)[1]
    for town, x, y, street in re.findall(
            r'S\["[^\"]+"\]=\{town="([^"]+)",x=(\d+),y=(\d+).*?street="([^"]*)"', index):
        add("3810188405", towns.get(town, town), (street or "Service road") + " manhole", "manhole", x, y)

    for path in sorted((DONORS["3810990637"] / "reseau").glob("*.txt")):
        body = read("3810990637", "reseau/" + path.name)
        for y, x, tunnel_x, tunnel_y, direction in re.findall(
                r'^E (\d+) (\d+) (\d+) (\d+) ([NW])$', body, re.M):
            add("3810990637", town_for(x, y), "Storm drain outfall", "outfall", x, y)

    wells = read("3811471690", "lua/shared/HydeCoUnderGround_WellData.lua")
    for donor, relative in (
            ("3810188405", "lua/server/SEW/SEW_Gas.lua"),
            ("3810990637", "lua/client/TrueSewers.lua"),
            ("3811471690", "lua/shared/HydeCoUnderGround_Air.lua"),
            ("3811471690", "lua/shared/HydeCoUnderGround_Ores.lua")):
        read(donor, relative)
    section = wells.split("W.WELL_SITE = {", 1)[1].split("}", 1)[0]
    for x, y, site in re.findall(r'\["(\d+),(\d+)"\] = "([^"]+)"', section):
        add("3811471690", town_for(x, y), "Dry well " + site, "well", x, y)

    resource = ROOT / "java-src/src/main/resources/fadeddepths/underground-entrances.csv"
    resource.parent.mkdir(parents=True, exist_ok=True)
    resource.write_text("# id|town|kind|label|x|y|z|radius\n" + "\n".join(records) + "\n", encoding="utf-8")
    audio_dir = ROOT / "42/media/sound/FadedDepths"
    audio_dir.mkdir(parents=True, exist_ok=True)
    assets = []
    for donor, relative, name in (
            ("3810188405", "sound/SEW_Ladder.wav", "Ladder.wav"),
            ("3810188405", "sound/SEW_Lid.wav", "Lid.wav"),
            ("3810188405", "sound/SEW_Drip.wav", "Drip.wav"),
            ("3810990637", "sound/tsew/ambiance.ogg", "SewerAmbience.ogg"),
            ("3810990637", "sound/tsew/goutte_egout.ogg", "TunnelDrip.ogg")):
        source = DONORS[donor] / relative
        target = audio_dir / name
        shutil.copyfile(source, target)
        assets.append({"donor": donor, "source": relative, "destination": str(target.relative_to(ROOT)).replace("\\", "/"),
                       "sha256": hashlib.sha256(target.read_bytes()).hexdigest()})
    receipt = {"license": "Full code and asset rights granted by Luis in this session.",
               "entrances": len(records), "sources": inputs, "assets": assets,
               "contributions": {"3810188405": "Street manholes, shelters and discovery, ladder/lid/drip audio",
                                 "3810990637": "Surveyed outfalls, canal/catwalk sectors, pump/power controls, tunnel audio",
                                 "3811471690": "Surveyed dry wells, mineral deposits, cave ecology and ventilation/air model"}}
    (ROOT / "docs/DONOR_IMPORT.json").write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf-8")
    print(f"Imported {len(records)} entrances and {len(assets)} namespaced audio assets.")


if __name__ == "__main__":
    main()
