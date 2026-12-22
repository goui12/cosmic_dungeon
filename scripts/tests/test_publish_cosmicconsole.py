import json
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import curseforge_release as core
import publish_cosmicconsole as console


class ConsoleReleaseTests(unittest.TestCase):
    version = '1.9.4-beta.1'

    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.jar = self.root / f'cosmicconsole/build/libs/CosmicConsole-{self.version}.jar'
        self.jar.parent.mkdir(parents=True)
        with zipfile.ZipFile(self.jar, 'w') as jar:
            jar.writestr('META-INF/neoforge.mods.toml', '[[mods]]\nmodId="cosmicconsole"\n'
                         'version="1.9.4-beta.1"\n[[dependencies.cosmicconsole]]\n'
                         'modId="cosmicdungeon"\ntype="required"\nside="CLIENT"')
            for component in ('ConsoleClient','DesktopLink','PerformanceScreen','desktop/ConsoleDesktop',
                              'desktop/Layout','desktop/ConsoleText','desktop/Feed','desktop/Feed$Mask'):
                jar.writestr(console.PREFIX + component + '.class', 'fixture')
        self.sha = console.verify(self.jar, self.version)

    def test_disallow_helper_in_core(self):
        for entry, data in [('net/goui/cosmicdungeon/console/desktop/Layout.class', b'fixture'),
                            ('some/Other.class', b'java/lang/ProcessBuilder'),
                            ('net/goui/cosmicconsole/DesktopLink.class', b'fixture')]:
            with self.subTest(entry=entry), zipfile.ZipFile(self.root / 'example.jar', 'w') as jar:
                jar.writestr(entry, data)
                with self.assertRaisesRegex(ValueError, 'Optional console code'):
                    core.exclude_console_addon(jar)

    def test_helper_is_standalone(self):
        with zipfile.ZipFile(self.jar,'a') as jar:
            jar.writestr(console.PREFIX + 'desktop/Window.class', b'net/goui/cosmicdungeon/console/Feed')
        with self.assertRaisesRegex(ValueError, 'game dependency'):
            console.verify(self.jar, self.version)

    def test_only_client_receives_console_and_uncertain_outcome_is_not_retried(self):
        tag = 'v' + self.version
        assets = [{'name': self.jar.name, 'digest': 'sha256:' + self.sha}]
        release = dict(id=100, tag_name=tag, draft=False, assets=assets)
        def store(command, check):
            assets.append(dict(name=Path(command[4]).name))
        versions = [dict(name=v) for v in ('1.21.10','NeoForge','Java 21','Client')]
        with patch.object(console,'ROOT',self.root), patch.object(console, 'git', return_value='commit'), \
                patch.object(console, 'properties', return_value=dict(mod_version=self.version, minecraft_version='1.21.10')), \
                patch.dict(os.environ, CURSEFORGE_API_TOKEN='fixture'), \
                patch.object(console.subprocess,'check_output',lambda *args: json.dumps(release)), \
                patch.object(console.subprocess,'run',store), \
                patch.object(console,'multipart',return_value=(b'x','multipart/form-data')) as multipart, \
                patch.object(console,'request',side_effect=[versions,RuntimeError('timeout')]) as request:
            with self.assertRaisesRegex(RuntimeError,'timeout'):
                console.submit(tag,self.sha,self.root)
            self.assertNotIn('Server',multipart.call_args.args[0]['gameVersionNames'])
            self.assertEqual(request.call_args.args[0], '/projects/1893331/upload-file')
            with self.assertRaisesRegex(ValueError,'Unresolved'):
                console.submit(tag,self.sha,self.root)
            self.assertEqual(request.call_count,2)
