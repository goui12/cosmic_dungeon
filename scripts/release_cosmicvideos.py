"""Build the optional release from the original intro, reducing size only on a confirmed size refusal."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

from curseforge_release import REPO, ROOT, digest, git
from publish_cosmicvideos import (MASTER_SHA, MP4, PROPERTIES, PROFILES, download_asset, publish,
                                 verify_package)
from distribution import encode

MASTER_VERSION = '1.8.17-beta.1'
MASTER_ASSET = dict(id=806354838, name=f'CosmicVideos-{MASTER_VERSION}.jar', state='uploaded',
                    size=1263019794, digest='sha256:4be2f7d96e8af348b84d624988214a8a2da0c4fdce8ccddce81cfe47c827abb1')


def extract_master(directory):
    movie = directory / 'master.mp4'
    if not movie.exists():
        archive = download_asset(directory, MASTER_ASSET)
        if archive.stat().st_size != MASTER_ASSET['size'] or 'sha256:' + digest(archive) != MASTER_ASSET['digest']:
            raise ValueError('Original GitHub release archive differs from its pinned release receipt')
        # Extract only the original media. Do not reuse any older code or dependencies.
        with zipfile.ZipFile(archive) as jar, jar.open(MP4) as source, movie.open('xb') as target:
            shutil.copyfileobj(source, target, 1024 * 1024)
    if digest(movie) != MASTER_SHA:
        raise ValueError('Original movie differs from its pinned release receipt')
    return movie


def prepare(directory, commit, version, height, stem):
    if git('rev-parse', 'HEAD') != commit:
        raise ValueError('Build the distribution copy from the requested tag commit')
    source = extract_master(directory)
    copy = directory / f'intro-{height}p.mp4'
    checks = encode(source, copy, height)
    print(json.dumps(checks), flush=True)
    build_env = {name: value for name, value in os.environ.items()
                 if name not in ('CURSEFORGE_API_TOKEN', 'GH_TOKEN', 'GITHUB_TOKEN')}
    subprocess.run(['bash', 'gradlew', '--no-daemon', ':cosmicvideos:releaseJar', ':cosmicvideos:check',
                    f'-PcosmicVideo={copy}', f'-PcosmicVideoHeight={height}'],
                   cwd=ROOT, env=build_env, check=True)
    built = ROOT / f'cosmicvideos/build/libs/CosmicVideos-{version}.jar'
    jar = directory / f'{stem}.jar'
    shutil.copyfile(built, jar)
    with zipfile.ZipFile(jar) as archive:
        media = dict(line.split('=', 1) for line in archive.read(PROPERTIES).decode('ascii').splitlines())
    receipt = dict(filename=jar.name, bytes=jar.stat().st_size, sha256=digest(jar), git_sha=commit,
                   master_asset=MASTER_ASSET['id'], master_sha256=MASTER_SHA, checks=checks, media=media)
    verify_package(jar, receipt, dict(name=jar.name, state='uploaded', size=receipt['bytes'],
                                    digest='sha256:' + receipt['sha256']), version, height)
    path = directory / f'{stem}-receipt.json'
    path.write_text(json.dumps(receipt, indent=2) + '\n')
    subprocess.run(['gh', 'release', 'upload', 'v' + version, str(jar), str(path), '--repo', REPO], check=True)


def release(tag, directory):
    if tag != 'v1.9.4-beta.1':
        raise ValueError('Only the approved 1.9.4 beta can automatically prepare new media')
    for height in PROFILES:
        result = publish(tag, directory, height=height, prepare=prepare)
        if type(result) is int and result > 0:
            return
        if result is not False:
            raise RuntimeError('Ambiguous publication outcome. Reconcile the attempt before retrying.')
        print(f'Confirmed size rejection for {height}p. No accepted file was returned.', flush=True)
    raise RuntimeError('All approved video sizes were rejected. Stop and inspect the size receipts.')


if __name__ == '__main__':
    # Keep receipts at the runner's artifact path even if writing them to GitHub failed.
    directory = os.environ.get('RUNNER_TEMP')
    with tempfile.TemporaryDirectory(dir=directory) as scratch:
        try:
            release(sys.argv[1], Path(scratch))
        finally:
            if directory:
                for journal in Path(scratch).glob('cosmicvideos-curseforge-*.json'):
                    shutil.copyfile(journal, Path(directory) / journal.name)
