"""Copies a released version's jars from Modrinth to CurseForge, byte for byte.

usage: curseforge.py <list|check|upload> <mod version> [Modrinth version numbers, comma-separated]

list    downloads each jar, checks its hash and prints what would be uploaded; needs no key
check   also asks CurseForge whether it knows every game version, loader and side; uploads nothing
upload  does both, then uploads; with version numbers given, only those

check and upload read the key from CURSEFORGE_TOKEN.
"""
import hashlib, json, os, sys, urllib.error, urllib.request, uuid

MODRINTH = "https://api.modrinth.com/v2/project/e0GiFWNa/version"
CURSEFORGE = "https://minecraft.curseforge.com/api"
PROJECT = 514102  # https://www.curseforge.com/minecraft/mc-mods/joinleavemessages
AGENT = "JoinLeaveMessages-publish-workflow"
LOADERS = {"fabric": "Fabric", "neoforge": "NeoForge", "forge": "Forge"}


def get(url, headers=None):
    request = urllib.request.Request(url, headers={"User-Agent": AGENT, **(headers or {})})
    with urllib.request.urlopen(request, timeout=60) as answer:
        return answer.read()


def upload(metadata, name, data, token):
    edge = uuid.uuid4().hex
    body = (
        f'--{edge}\r\nContent-Disposition: form-data; name="metadata"\r\n\r\n{json.dumps(metadata)}\r\n'
        f'--{edge}\r\nContent-Disposition: form-data; name="file"; filename="{name}"\r\n'
        "Content-Type: application/java-archive\r\n\r\n"
    ).encode() + data + f"\r\n--{edge}--\r\n".encode()
    request = urllib.request.Request(
        f"{CURSEFORGE}/projects/{PROJECT}/upload-file", data=body, method="POST",
        headers={"User-Agent": AGENT, "X-Api-Token": token,
                 "Content-Type": f"multipart/form-data; boundary={edge}"})
    try:
        with urllib.request.urlopen(request, timeout=120) as answer:
            return json.load(answer)["id"]
    except urllib.error.HTTPError as error:
        sys.exit(f"CurseForge refused {name}: HTTP {error.code} {error.read()[:500].decode(errors='replace')}")


def main():
    mode, version = sys.argv[1], sys.argv[2]
    only = [n for n in (sys.argv[3] if len(sys.argv) > 3 else "").split(",") if n]
    found = [v for v in json.loads(get(MODRINTH)) if v["version_number"].startswith(version + "+")]
    if only:
        found = [v for v in found if v["version_number"] in only]
        missing = set(only) - {v["version_number"] for v in found}
        if missing:
            sys.exit(f"not on Modrinth: {sorted(missing)}")
    if not found:
        sys.exit(f"Modrinth has no {version}")
    # Oldest Minecraft first, so CurseForge shows the newest at the top.
    found.sort(key=lambda v: ([int(n) for n in v["game_versions"][-1].split(".")], v["loaders"]))

    files = []
    for v in found:
        source = next(f for f in v["files"] if f["primary"])
        data = get(source["url"])
        if hashlib.sha512(data).hexdigest() != source["hashes"]["sha512"]:
            sys.exit(f"{source['filename']}: the hash doesn't match")
        loaders = [LOADERS[l] for l in v["loaders"]]
        names = v["game_versions"] + loaders + ["Server"]
        title = f"JoinLeaveMessages {version} ({'/'.join(loaders)} {v['version_number'].rsplit('-', 1)[1]})"
        metadata = {"changelog": v["changelog"] or "", "changelogType": "markdown", "displayName": title,
                    "gameVersionNames": names, "releaseType": v["version_type"]}
        files.append((metadata, source["filename"], data))
        print(f"{title} | {source['filename']} | {len(data)} bytes | {', '.join(names)}")
    print(f"{len(files)} files")
    if mode == "list":
        return

    token = os.environ.get("CURSEFORGE_TOKEN", "")
    if not token:
        sys.exit("CURSEFORGE_TOKEN isn't set")
    known = {g["name"] for g in json.loads(get(f"{CURSEFORGE}/game/versions", {"X-Api-Token": token}))}
    unknown = sorted({n for m, _, _ in files for n in m["gameVersionNames"]} - known)
    if unknown:
        sys.exit(f"CurseForge doesn't know: {unknown}")
    print("CurseForge knows every game version, loader and side")
    if mode == "upload":
        for metadata, name, data in files:
            print(f"uploaded {name} as file {upload(metadata, name, data, token)}")


if __name__ == "__main__":
    main()
