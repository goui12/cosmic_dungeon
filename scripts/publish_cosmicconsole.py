"""Validate and submit the optional desktop client independently from gameplay."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import tomllib
import zipfile

from curseforge_release import (ROOT, REPO, channel, digest, game_version_names, git,
                                multipart, properties, request)

PROJECT = 1893331
CORE = 1326805
PREFIX = "net/goui/cosmicconsole/"


def verify(jar_path, version):
    if jar_path.name != f"CosmicConsole-{version}.jar":
        raise ValueError("Wrong console filename")
    with zipfile.ZipFile(jar_path) as jar:
        data = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode())
        if [(m['modId'], m['version']) for m in data["mods"]] != [("cosmicconsole", version)]:
            raise ValueError("Incorrect console identity")
        deps = data["dependencies"]["cosmicconsole"]
        if not any(d["modId"] == "cosmicdungeon" and d["side"] == "CLIENT"
                   and d["type"] == "required" for d in deps):
            raise ValueError("Missing client-only Cosmic Dungeon dependency")
        for name in jar.namelist():
            if name.endswith('.class') and not name.startswith(PREFIX):
                raise ValueError(f"Unexpected console class {name}")
            if name.startswith(PREFIX + "desktop/") and name.endswith('.class'):
                content = jar.read(name)
                if any(dep in content for dep in (b'net/minecraft/', b'net/neoforged/', b'net/goui/cosmicdungeon/')):
                    raise ValueError(f"Desktop helper has a game dependency in {name}")
        for required in ("ConsoleClient", "DesktopLink", "PerformanceScreen", "desktop/ConsoleDesktop",
                         "desktop/Layout", "desktop/ConsoleText", "desktop/Feed", "desktop/Feed$Mask"):
            if not jar.read(PREFIX + required + ".class"):
                raise ValueError("Missing console component " + required)
    return digest(jar_path)


def submit(tag, expected, directory):
    version = properties()["mod_version"].strip()
    if tag != 'v' + version or git('rev-parse', tag + '^{commit}') != git('rev-parse', 'HEAD'):
        raise ValueError("Choose a matching console release tag and checkout")
    release = json.loads(subprocess.check_output(['gh', 'api', f'repos/{REPO}/releases/tags/{tag}']))
    if release['draft'] or release['tag_name'] != tag:
        raise ValueError("Publish the matching GitHub release first")
    assets = {a['name']: a for a in release['assets']}
    path = ROOT / f'cosmicconsole/build/libs/CosmicConsole-{version}.jar'
    sha = verify(path, version)
    if sha != expected:
        raise ValueError("Console digest differs from the tested build")
    identity = dict(version=version, commit=git('rev-parse','HEAD'), sha256=sha,
                    filename=path.name, project_id=PROJECT, release_id=release['id'])
    if path.name in assets:
        if assets[path.name]['digest'] != 'sha256:' + sha:
            raise ValueError("Existing console asset differs from the tested build")
    else:
        subprocess.run(['gh', 'release', 'upload', tag, str(path), '--repo', REPO], check=True)
    attempt, accepted = 'cosmicconsole-attempt.json', 'cosmicconsole-accepted.json'
    if accepted in assets:
        saved = json.loads(subprocess.check_output(['gh','api','-H','Accept: application/octet-stream',
                              f"repos/{REPO}/releases/assets/{int(assets[accepted]['id'])}"]))
        if saved['identity'] != identity or type(saved['file_id']) is not int or saved['file_id'] <= 0:
            raise ValueError("Conflicting Cosmic Console upload receipt")
        print("Cosmic Console already submitted", saved['file_id'])
        return
    if attempt in assets:
        raise ValueError("Unresolved console attempt. Check the author dashboard before retrying.")
    token = os.environ['CURSEFORGE_API_TOKEN']
    versions = game_version_names(request('/game/versions', token), properties()['minecraft_version'], True)
    metadata = dict(displayName=f'Cosmic Console {version}', releaseType=channel(version), changelogType='text',
                    changelog='Optional desktop event windows for Dungeoneers. One local Java helper runs when '
                              'windows or settings are open. Existing profiles are retained. Client only.',
                    isMarkedForManualRelease=False, gameVersionNames=versions,
                    relations={'projects':[{'slug':'cosmic-dungeon','projectID':CORE,'type':'requiredDependency'}]})
    body, mime = multipart(metadata, {'path': str(path), 'filename': path.name})

    def checkpoint(name, **details):
        file = directory / name
        file.write_text(json.dumps(dict(identity=identity, **details), indent=2) + '\n')
        subprocess.run(['gh', 'release', 'upload', tag, str(file), '--repo', REPO], check=True)

    checkpoint(attempt)
    file_id = request(f"/projects/{PROJECT}/upload-file", token, body, mime).get("id")
    if type(file_id) is not int or file_id <= 0:
        raise ValueError("No file ID returned. Reconcile the attempt before retrying.")
    checkpoint(accepted, file_id=file_id)
    print(f"CurseForge accepted Cosmic Console project {PROJECT}, file {file_id}. Moderation is separate.")


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=['validate','upload'])
    parser.add_argument('--tag')
    parser.add_argument('--expected')
    args = parser.parse_args()
    if args.command == 'validate':
        version = properties()['mod_version'].strip()
        print(verify(ROOT / f'cosmicconsole/build/libs/CosmicConsole-{version}.jar', version))
    else:
        submit(args.tag, args.expected, Path(os.environ['RUNNER_TEMP']))
