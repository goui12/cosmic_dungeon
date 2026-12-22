"""Publish a verified CosmicVideos release asset without buffering the movie in memory."""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import tomllib
import uuid
import zipfile

from curseforge_release import REPO, ROOT, channel, digest, game_version_names, git, request

sys.path.insert(0, str(ROOT / 'cosmicvideos' / 'packaging'))
from distribution import PROFILES, validate

MASTER_SHA = '02e9bdbed4373ca700f17e107a70cae637f4dc3842a6bd571f98724c94af4a2a'

PROJECT = 1838591
GAME = 1326805
LIMIT = 2_000_000_000
BLOCK = 1024 * 1024
MP4 = 'cosmicvideos/media/intro.mp4'
PROPERTIES = 'cosmicvideos/media/intro.properties'


def verify_asset(path, asset):
    if (asset['state'] != 'uploaded' or path.name != asset['name']
            or path.stat().st_size != asset['size'] or asset.get('digest') != 'sha256:' + digest(path)):
        raise ValueError(f'GitHub asset identity or SHA-256 mismatch for {path.name}')


def candidate_suffix(height):
    if height is not None and height not in PROFILES:
        raise ValueError('Unsupported CosmicVideos profile')
    return '' if height in (None, 720) else f'-{height}p'


def verify_package(jar, source_receipt, asset, version, profile=None):
    if not 0 < jar.stat().st_size < LIMIT or jar.name != f'CosmicVideos-{version}{candidate_suffix(profile)}.jar':
        raise ValueError('Unexpected JAR version or size')
    verify_asset(jar, asset)
    if (source_receipt['filename'] != jar.name or source_receipt['bytes'] != asset['size']
            or 'sha256:' + source_receipt['sha256'] != asset['digest']):
        raise ValueError('The media receipt identifies a different JAR')
    media = source_receipt.get('mp4') or source_receipt['media']
    with zipfile.ZipFile(jar) as archive:
        metadata = tomllib.loads(archive.read('META-INF/neoforge.mods.toml').decode())
        mods = [(m['modId'], m['version']) for m in metadata['mods']]
        if mods != [('cosmicvideos', version)]:
            raise ValueError('Unexpected NeoForge mod ID or version')
        props = dict(line.split('=', 1) for line in archive.read(PROPERTIES).decode('ascii').splitlines())
        entry = archive.getinfo(MP4)
        width, height = sorted((int(props['width']), int(props['height'])), reverse=True)
        if profile is None:
            if width < 3840 or height < 2160:
                raise ValueError('Expected original 4K media')
        else:
            checks = source_receipt['checks']
            copy = checks['distribution']
            validate(checks['original'], copy, profile)
            if (source_receipt['master_sha256'] != MASTER_SHA or checks['full_decode'] is not True
                    or not re.fullmatch(r'SHA256=[a-f0-9]{64}', checks['audio'])
                    or props != media or (width, height) != (copy['width'], profile)
                    or width != 2 * round(profile * 8 / 9) or entry.file_size != copy['bytes']
                    or props['video_codec'] != 'h264' or props['audio_codec'] != 'aac'):
                raise ValueError('Distribution checks or archived metadata do not match the verified copy')
        if ([i.filename for i in archive.infolist() if i.filename.lower().endswith('.mp4')] != [MP4]
                or entry.compress_type != zipfile.ZIP_STORED or not entry.file_size
                or entry.file_size != int(props['size']) or entry.file_size != int(media.get('bytes', media.get('size')))
                or not props['audio_codec']):
            raise ValueError('Unexpected embedded movie, stream metadata or byte length')
        with archive.open(entry) as stream:
            embedded_sha = hashlib.file_digest(stream, 'sha256').hexdigest()
        if embedded_sha != props['sha256'] or embedded_sha != media['sha256']:
            raise ValueError('Embedded MP4 does not match the selected media SHA-256')
    return embedded_sha


class MultipartFile:
    """A repeatable iterable for urllib with a known HTTP Content-Length."""
    def __init__(self, metadata, path):
        self.path = path
        boundary = 'CosmicVideos' + uuid.uuid4().hex
        self.content_type = 'multipart/form-data; boundary=' + boundary
        self.prefix = (f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\n'
                       f'Content-Type: application/json\r\n\r\n{json.dumps(metadata)}\r\n'
                       f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{path.name}"\r\n'
                       'Content-Type: application/java-archive\r\n\r\n').encode()
        self.suffix = f'\r\n--{boundary}--\r\n'.encode()
        self.content_length = len(self.prefix) + path.stat().st_size + len(self.suffix)

    def __iter__(self):
        yield self.prefix
        with self.path.open('rb') as handle:
            yield from iter(lambda: handle.read(BLOCK), b'')
        yield self.suffix


def upload_once(identity, prior_attempt, prior_result, checkpoint, upload):
    for saved in (prior_attempt, prior_result):
        if saved is not None and saved.get('identity') != identity:
            raise ValueError('Release assets or publication identity changed; reconcile the existing receipt')
    if prior_result is not None:
        file_id = prior_result.get('file_id')
        if type(file_id) is not int or file_id <= 0:
            raise ValueError('Accepted receipt lacks a valid file ID')
        return file_id
    if prior_attempt is not None:
        raise ValueError('An earlier upload has no confirmed receipt. Check the author dashboard before any retry.')
    checkpoint('attempt', {'identity': identity})
    file_id = upload().get('id')
    if type(file_id) is not int or file_id <= 0:
        raise ValueError('CurseForge returned no file ID; reconcile the attempt in the author dashboard')
    checkpoint('accepted', {'identity': identity, 'file_id': file_id})
    return file_id


def download_asset(directory, asset):
    path = directory / asset['name']
    with path.open('wb') as out:
        subprocess.run(['gh', 'api', '-H', 'Accept: application/octet-stream',
                        f'repos/{REPO}/releases/assets/{int(asset["id"])}'], stdout=out, check=True)
    return path


def load_json(directory, asset):
    if not 0 < asset['size'] < BLOCK:
        raise ValueError('Unexpected JSON receipt length')
    path = download_asset(directory, asset)
    verify_asset(path, asset)
    return json.loads(path.read_text())


def size_rejection(reason):
    # The shared request wrapper only exposes HTTP status and bounded, redacted API fields.
    return bool(re.match(r'CurseForge returned HTTP 413\b', reason) or
                (re.match(r'CurseForge returned HTTP (?:400|422)\b', reason) and
                 re.search(r'(?:file|payload|upload|request)(?: size| entity)? (?:is )?(?:too large|too big|exceeds (?:the )?(?:maximum|limit))',
                           reason, re.IGNORECASE)))


def published_release(tag, kind):
    release = json.loads(subprocess.check_output(['gh', 'api', f'repos/{REPO}/releases/tags/{tag}']))
    if release['draft'] or release['tag_name'] != tag or release['prerelease'] != (kind != 'release'):
        raise ValueError('Choose the matching published GitHub release')
    return release, {a['name']: a for a in release['assets']}


def publish(tag, directory, *, height=None, prepare=None):
    version = tag.removeprefix('v')
    kind = channel(version)
    if tag != 'v' + version or git('cat-file', '-t', 'refs/tags/' + tag) != 'tag':
        raise ValueError('Choose an exact annotated release tag')
    commit = git('rev-parse', 'refs/tags/' + tag + '^{commit}')
    git('merge-base', '--is-ancestor', commit, 'origin/main')
    props = dict(line.split('=', 1) for line in git('show', commit + ':gradle.properties').splitlines()
                 if '=' in line and not line.lstrip().startswith('#'))
    if props['mod_version'] != version or int(props['curseforgeProjectId']) != GAME:
        raise ValueError('The tag does not match the gameplay version and project')
    release, assets = published_release(tag, kind)
    gameplay = load_json(directory, assets['curseforge-receipt.json'])
    if (gameplay['commit'] != commit or gameplay['version'] != version or gameplay['status'] != 'submitted'
            or gameplay['files']['main']['project_id'] != GAME or gameplay['files']['main']['file_id'] <= 0):
        raise ValueError('The gameplay publisher has not confirmed this release')
    suffix = candidate_suffix(height)
    stem = f'CosmicVideos-{version}{suffix}'
    journal = {key: f'cosmicvideos-curseforge-{key}{suffix}.json' for key in ('attempt', 'accepted', 'rejected')}
    pair = (stem + '.jar', stem + '-receipt.json')
    if prepare and not any(name in assets for name in (*pair, *journal.values())):
        prepare(directory, commit, version, height, stem)
        refreshed, assets = published_release(tag, kind)
        if release['id'] != refreshed['id']:
            raise ValueError('Release identity changed during packaging')
    if not all(name in assets for name in pair):
        raise ValueError('Missing or incomplete CosmicVideos release assets. Inspect before retrying.')
    artifact = assets[pair[0]]
    if not 0 < artifact['size'] < LIMIT or artifact['state'] != 'uploaded':
        raise ValueError('The GitHub JAR is incomplete or exceeds the size limit')
    source_asset = assets[pair[1]]
    source = load_json(directory, source_asset)
    source_commit = source.get('code_revision') or source['git_sha']
    if not re.fullmatch('[a-f0-9]{40}', source_commit):
        raise ValueError('Invalid packaging source revision')
    git('merge-base', '--is-ancestor', source_commit, commit)
    git('diff', '--quiet', source_commit, commit, '--', 'cosmicvideos', 'build.gradle', 'settings.gradle',
        'gradle.properties', 'gradle/wrapper', 'gradlew', 'src/main/java/net/goui/cosmicdungeon/client/video')
    identity = dict(project_id=PROJECT, tag=tag, commit=commit, release_id=release['id'],
                    asset_id=artifact['id'], filename=artifact['name'], sha256=source['sha256'],
                    bytes=artifact['size'], media_receipt_id=source_asset['id'],
                    media_receipt_digest=source_asset['digest'], gameplay_file_id=gameplay['files']['main']['file_id'])
    if artifact['digest'] != 'sha256:' + identity['sha256']:
        raise ValueError('GitHub asset digest disagrees with the packaging receipt')
    saved = {key: load_json(directory, assets[name]) if name in assets else None for key, name in journal.items()}
    if saved['rejected'] is not None:
        if (height is None or saved['accepted'] is not None or saved['attempt'] != {'identity': identity}
                or saved['rejected'].get('identity') != identity or not size_rejection(saved['rejected']['reason'])):
            raise ValueError('Conflicting or unverified CosmicVideos size rejection')
        return False

    def checkpoint(key, document):
        path = directory / journal[key]
        path.write_text(json.dumps(document, indent=2) + '\n')
        # Separate append-only assets preserve the intent even if saving the final receipt fails.
        subprocess.run(['gh', 'release', 'upload', tag, str(path), '--repo', REPO], check=True)

    if saved['attempt'] is None and saved['accepted'] is None:
        jar = download_asset(directory, artifact)
        verify_package(jar, source, artifact, version, height)
        token = os.environ['CURSEFORGE_API_TOKEN']
        versions = game_version_names(request('/game/versions', token), props['minecraft_version'], client_only=True)
        metadata = dict(displayName=f'CosmicVideos {version}', releaseType=kind, changelogType='text',
                        changelog='Plays the opening cinematic inside Minecraft after accepting Tamsin Vane’s quest. '
                                  'Each player can watch independently or skip with the button or Esc.',
                        isMarkedForManualRelease=False, gameVersionNames=versions,
                        relations={'projects': [{'slug': 'cosmic-dungeon', 'projectID': GAME, 'type': 'requiredDependency'}]})
        body = MultipartFile(metadata, jar)

    class SizeRejected(Exception):
        pass

    def upload():
        try:
            return request(f'/projects/{PROJECT}/upload-file', token, body, body.content_type,
                           content_length=body.content_length)
        except RuntimeError as error:
            if height is None or not size_rejection(str(error)):
                raise
            checkpoint('rejected', {'identity': identity, 'reason': str(error)})
            raise SizeRejected from error

    try:
        file_id = upload_once(identity, saved['attempt'], saved['accepted'], checkpoint, upload)
    except SizeRejected:
        return False
    print(f'CurseForge accepted {artifact["name"]} in project {PROJECT}, file {file_id}. Moderation is separate.')
    return file_id


if __name__ == '__main__':
    publish(sys.argv[1], Path(os.environ.get('RUNNER_TEMP', tempfile.gettempdir())))
