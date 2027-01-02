#!/usr/bin/env python3
"""Tests the mod on real Minecraft servers, for every version in versions/ and every loader.

    python3 test/servertest.py --accept-eula                          everything, about 10 minutes once it's all downloaded
    python3 test/servertest.py --accept-eula --mc 26.4 --loader forge only that part
    python3 test/servertest.py --accept-eula --client --mc 26.4       also in a real game window, with screenshots

Two kinds of tests:
  - "code" starts a development server with test/selftest added to a copy of the mod. It casts the wand, uses its menu,
    crafts it and checks the results. 1.20.1 also runs on NeoForge, which uses the Forge jar.
  - "jar" starts a normal server with the finished jar, where the build has to rename Minecraft's names in it (1.20.1,
    and Fabric for 1.21.1).

Everything happens in build/servertest/, and each run's output is in its test.log. Needs Java 25 in JAVA_HOME, and Java 17
and 21 where Gradle finds them (such as /usr/lib/jvm). --client also needs these packages:
xvfb xdotool imagemagick mesa-vulkan-drivers libegl1 libegl-mesa0
"""
import argparse
import concurrent.futures
import glob
import json
import os
import re
import shutil
import signal
import socket
import subprocess
import sys
import threading
import time
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / 'build' / 'servertest'
SELFTEST = ROOT / 'test' / 'selftest'
PACKAGE = 'java/tech/jarno/wandofvariance/item'
LOADERS = ['fabric', 'forge', 'neoforge']
# The first run of a version downloads and prepares Minecraft, which can take a while
CODE_TIMEOUT, JAR_TIMEOUT, CLIENT_TIMEOUT = 40 * 60, 10 * 60, 20 * 60

printing = threading.Lock()


class Failure(Exception):
    pass


def say(text):
    with printing:
        print(text, flush=True)


def read_properties(path):
    lines = path.read_text(encoding='utf-8').splitlines()
    return dict(line.split('=', 1) for line in lines if '=' in line and not line.startswith('#'))


def numbers(version):
    return [int(part) for part in version.split('.')]


def free_port():
    with socket.socket() as s:
        s.bind(('127.0.0.1', 0))
        return s.getsockname()[1]


def open_url(url, timeout):
    # Forge's server refuses Python's default user agent
    return urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'servertest/1.0'}), timeout=timeout)


def download(url, path):
    if path.exists():
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_suffix('.part')
    for attempt in range(4):
        try:
            with open_url(url, 120) as response, open(part, 'wb') as out:
                shutil.copyfileobj(response, out)
            part.rename(path)
            return
        except OSError as e:
            error = e
            time.sleep(15 * (attempt + 1))
    raise Failure(f"couldn't download {url}: {error}")


def fetch_json(url):
    with open_url(url, 60) as response:
        return json.load(response)


def find_java(version):
    homes = [os.environ.get(f'JAVA{version}_HOME'), os.environ.get('JAVA_HOME'), *glob.glob('/usr/lib/jvm/*')]
    for home in filter(None, homes):
        release = Path(home) / 'release'
        if release.exists() and re.search(rf'JAVA_VERSION="{version}[."]', release.read_text()):
            return str(Path(home) / 'bin' / 'java')
    raise Failure(f"Java {version} not found. Install it, or set JAVA{version}_HOME.")


def stop(process):
    """Stops a program and everything it started."""
    for sig in (signal.SIGTERM, signal.SIGKILL):
        try:
            os.killpg(process.pid, sig)
            process.wait(10)
        except (ProcessLookupError, subprocess.TimeoutExpired):
            pass


def write_server_settings(folder):
    folder.mkdir(parents=True, exist_ok=True)
    (folder / 'eula.txt').write_text('eula=true\n')
    (folder / 'server.properties').write_text(
        'online-mode=false\nlevel-type=minecraft\\:flat\nspawn-protection=0\nmax-tick-time=-1\nview-distance=4\n'
        f'sync-chunk-writes=false\nenforce-secure-profile=false\nserver-ip=127.0.0.1\nserver-port={free_port()}\n')


# ---------------------------------------------------------------------------------------------------------------- Code

def copy_mod(target, selftest=True):
    """Copies the mod and can add the self-test to the copy. Keeps the copy's build caches, so the next run is faster."""
    copy = WORK / target / 'mod'
    skip = {'.git', '.gradle', '.idea', 'build', 'runs', 'branding', 'test'}
    for source in ROOT.iterdir():
        if source.name in skip:
            continue
        if source.is_file():
            copy.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, copy / source.name)
            continue
        old = copy / source.name
        if old.exists():
            for child in old.iterdir():
                if child.name not in skip:
                    shutil.rmtree(child) if child.is_dir() else child.unlink()
        shutil.copytree(source, old, ignore=lambda _, names: skip & set(names), dirs_exist_ok=True)

    if not selftest:
        return copy

    common = copy / 'common' / 'src'
    shutil.copy2(SELFTEST / 'SelfTest.java', common / 'main' / PACKAGE)
    shutil.copy2(SELFTEST / 'StandInPlayer.java', common / 'from_1.21' / PACKAGE)
    # Every loader has its own, in folders for the versions like the ones of the mod: forge/from_26.1 goes in forge/src/from_26.1
    for extra in SELFTEST.glob('*/*/*.java'):
        folder = copy / extra.parent.parent.name / 'src' / extra.parent.name / PACKAGE
        folder.mkdir(parents=True, exist_ok=True)
        shutil.copy2(extra, folder)

    # Start the self-test once the server runs
    hooks = {
        'before_26.1': ('items.registerItem(', 'net.blay09.mods.balm.api.Balm.getEvents().onEvent('
                        'net.blay09.mods.balm.api.event.server.ServerStartedEvent.class, e -> SelfTest.run(e.getServer()));'),
        'from_26.1': ('wandOfVariance = items.register(',
                      'net.blay09.mods.balm.platform.event.callback.ServerLifecycleCallback.Started.EVENT.register(SelfTest::run);'),
    }
    for folder, (before, hook) in hooks.items():
        file = common / folder / PACKAGE / 'ModItems.java'
        text = file.read_text(encoding='utf-8')
        if text.count(before) != 1:
            raise Failure(f"can't add the self-test to {file.relative_to(copy)}: no single '{before}' in it")
        file.write_text(text.replace(before, hook + '\n        ' + before), encoding='utf-8')
    return copy


def check_log(log, done):
    text = re.sub(r'\x1b\[[0-9;]*m', '', log.read_text(encoding='utf-8', errors='replace'))
    failed = re.findall(r'\[SELFTEST\] FAIL (.*)', text)
    if failed:
        raise Failure('; '.join(failed[:5]))
    if not re.search(done, text):
        errors = re.findall(r'^.*(?:error:|went wrong:\n.*|Exception: ).*$', text, re.M)
        raise Failure('the self-test never finished' + (f": {errors[0].strip()[:300]}" if errors else ''))
    return text


def test_code(target, loader, legacy_neoforge):
    copy = copy_mod(target)
    run = copy / loader / 'runs' / 'server'
    shutil.rmtree(run, ignore_errors=True)
    write_server_settings(run)
    log = WORK / target / f"{'neoforge' if legacy_neoforge else loader}-code" / 'test.log'
    log.parent.mkdir(parents=True, exist_ok=True)
    command = ['./gradlew', f':{loader}:runServer', f'-Pmc={target}', '--console=plain', '--no-daemon']
    if legacy_neoforge:
        command.append('-Plegacy_neoforge')
    with open(log, 'wb') as out:
        # CI makes the NeoForge plugin skip decompiling Minecraft, which takes long and needs a lot of memory
        process = subprocess.Popen(command, cwd=copy, stdin=subprocess.DEVNULL, stdout=out, stderr=subprocess.STDOUT,
                                   env={**os.environ, 'CI': 'true'}, start_new_session=True)
        try:
            process.wait(CODE_TIMEOUT)
        except subprocess.TimeoutExpired:
            raise Failure(f'took longer than {CODE_TIMEOUT // 60} minutes')
        finally:
            stop(process)
    text = check_log(log, r'\[SELFTEST\] DONE passed=\d+ failed=0\b')
    return re.search(r'DONE passed=(\d+)', text)[1] + ' checks'


# -------------------------------------------------------------------------------------------------------------- Client

def test_client(target, loader):
    """Opens the world of the last code test in a real game window. It checks the blocks in the menu, but look at the
    screenshots too: only they show whether everything is drawn right."""
    copy = WORK / target / 'mod'
    world = copy / loader / 'runs' / 'server' / 'world'
    run = copy / loader / 'runs' / 'client'
    out = WORK / target / f'{loader}-client'
    for folder in (run, out):
        shutil.rmtree(folder, ignore_errors=True)
        folder.mkdir(parents=True)
    shutil.copytree(world, run / 'saves' / 'test', ignore=shutil.ignore_patterns('session.lock'))
    (run / 'options.txt').write_text(
        'pauseOnLostFocus:false\ntutorialStep:none\nguiScale:3\nonboardAccessibility:false\nskipMultiplayerWarning:true\n'
        'maxFps:30\nrenderDistance:4\nsimulationDistance:5\nsoundCategory_master:0.0\njoinedFirstServer:true\nnarrator:0\n'
        'fullscreen:false\n')
    arguments = ['--quickPlaySingleplayer', 'test', '--width', '1280', '--height', '720']
    command = ['./gradlew', f':{loader}:runClient', f'-Pmc={target}', '--console=plain', '--no-daemon']
    script = {'neoforge': 'neoforge/build.gradle', 'forge': 'forge/legacy-forge.gradle' if target == '1.20.1' else None}.get(loader)
    if script:
        # NeoForge's Gradle plugin has no --args
        file = copy / script
        listed = ', '.join(f"'{a}'" for a in arguments)
        file.write_text(re.sub(r'^( *)client\(\)$', rf'\1client()\n\1programArguments.addAll({listed})', file.read_text(), flags=re.M))
    else:
        command.append('--args=' + ' '.join(arguments))

    read, write = os.pipe()
    screen = subprocess.Popen(['Xvfb', '-displayfd', str(write), '-screen', '0', '1280x720x24', '+extension', 'GLX', '-noreset'],
                              pass_fds=[write], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
    os.close(write)
    with os.fdopen(read) as pipe:
        display = ':' + pipe.readline().strip()
    runtime = WORK / 'xdg'
    runtime.mkdir(mode=0o700, exist_ok=True)
    env = {**os.environ, 'DISPLAY': display, 'XDG_RUNTIME_DIR': str(runtime), 'LIBGL_ALWAYS_SOFTWARE': '1',
           'SDL_VIDEO_FORCE_EGL': '1', 'SDL_VIDEO_X11_FORCE_EGL': '1', 'SELFTEST_CLIENT': '1', 'CI': 'true'}
    if loader == 'fabric':
        del env['CI']  # Fabric's Gradle plugin would open a virtual screen of its own
    log, taken = out / 'test.log', 0
    process = None
    try:
        with open(log, 'wb') as output:
            process = subprocess.Popen(command, cwd=copy, stdin=subprocess.DEVNULL, stdout=output, stderr=subprocess.STDOUT,
                                       env=env, start_new_session=True)
        end = time.time() + CLIENT_TIMEOUT
        while process.poll() is None and time.time() < end:
            text = log.read_text(encoding='utf-8', errors='replace')
            shots = re.findall(r'\[SELFTEST\] SCREENSHOT ([a-z-]+)', text)
            for name in shots[taken:]:
                if name == 'tooltip':
                    # Over the wand, in the first slot of the hotbar
                    subprocess.run(['xdotool', 'mousemove', '423', '525'], env=env, check=True)
                time.sleep(1)
                subprocess.run(['import', '-window', 'root', str(out / f'{name}.png')], env=env, check=True)
            taken = len(shots)
            if re.search(r'Loaded \d+ advancements', text) and 'Starting integrated minecraft server' not in text:
                # Forge warns about experimental settings before it opens the world: "I Know What I'm Doing!"
                time.sleep(2)
                subprocess.run(['xdotool', 'mousemove', '878', '411', 'sleep', '0.3', 'click', '1'], env=env)
            if '[SELFTEST] CLIENT DONE' in text or '[SELFTEST] FAIL' in text:
                break
            time.sleep(1)
    finally:
        if process:
            stop(process)
        stop(screen)
    text = check_log(log, r'\[SELFTEST\] CLIENT DONE')
    if "ok   client shows the wand's blocks" not in text or 'client cast: Success' not in text and 'client cast: SUCCESS' not in text:
        raise Failure("the menu didn't open, or the wand didn't cast")
    if 'ok   client says which block ran out' not in text:
        raise Failure("the wand didn't say which block ran out")
    return f'{taken} screenshots in {out.relative_to(ROOT)}, look at them'


# ----------------------------------------------------------------------------------------------------------------- Jar

def renamed(target, loader):
    """Whether the build renames Minecraft's names in the jar, which the code test can't see."""
    return target == '1.20.1' or (loader == 'fabric' and numbers(target)[0] == 1)


def test_jar(target, loader):
    properties = read_properties(ROOT / 'versions' / f'{target}.properties')
    minecraft, balm = properties['minecraft_version'], properties['balm_version']
    # The released jar, so without the self-test
    copy = copy_mod(target, selftest=False)
    folder = WORK / target / f'{loader}-jar'
    log, build_log = folder / 'test.log', folder / 'build.log'
    for old in ('mods', 'world', 'config'):
        shutil.rmtree(folder / old, ignore_errors=True)
    (folder / 'mods').mkdir(parents=True)

    shutil.rmtree(copy / loader / 'build' / 'libs', ignore_errors=True)
    with open(build_log, 'wb') as out:
        if subprocess.run(['./gradlew', f':{loader}:build', f'-Pmc={target}', '--console=plain', '--no-daemon'], cwd=copy,
                          stdin=subprocess.DEVNULL, stdout=out, stderr=subprocess.STDOUT, env={**os.environ, 'CI': 'true'}).returncode:
            raise Failure(f'the build failed, see {build_log.relative_to(ROOT)}')
    jars = [j for j in (copy / loader / 'build' / 'libs').glob('wandofvariance-*.jar') if not j.name.endswith('-sources.jar')]
    if len(jars) != 1:
        raise Failure(f'expected one jar, found {[j.name for j in jars]}')
    shutil.copy2(jars[0], folder / 'mods')

    downloads = WORK / 'downloads'
    mods = [f'https://maven.twelveiterations.com/repository/maven-public/net/blay09/mods/balm-{loader}/{balm}/balm-{loader}-{balm}.jar']
    if loader == 'fabric':
        api = properties['fabric_version']
        mods.append(f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar')
    for url in mods:
        jar = downloads / url.rsplit('/', 1)[1]
        download(url.replace('+', '%2B'), jar)
        shutil.copy2(jar, folder / 'mods')

    java = find_java(properties['java_version'])
    if loader == 'fabric':
        installer = next(v['version'] for v in fetch_json('https://meta.fabricmc.net/v2/versions/installer') if v['stable'])
        fabric = properties['fabric_loader_version']
        server = downloads / f'fabric-server-{minecraft}-{fabric}-{installer}.jar'
        download(f'https://meta.fabricmc.net/v2/versions/loader/{minecraft}/{fabric}/{installer}/server/jar', server)
        start = ['-jar', str(server)]
    else:
        forge = f"{minecraft}-{properties['forge_version']}"
        installer = downloads / f'forge-{forge}-installer.jar'
        download(f'https://maven.minecraftforge.net/net/minecraftforge/forge/{forge}/forge-{forge}-installer.jar', installer)
        arguments = folder / 'libraries' / 'net' / 'minecraftforge' / 'forge' / forge / 'unix_args.txt'
        if not arguments.exists():
            with open(folder / 'install.log', 'wb') as out:
                if subprocess.run([java, '-jar', str(installer), '--installServer', '.'], cwd=folder, stdout=out, stderr=out).returncode:
                    raise Failure(f"Forge didn't install, see {(folder / 'install.log').relative_to(ROOT)}")
        start = [f'@{arguments.relative_to(folder)}']

    write_server_settings(folder)
    with open(log, 'wb') as out:
        process = subprocess.Popen([java, '-Xmx2G', *start, 'nogui'], cwd=folder, stdin=subprocess.PIPE, stdout=out,
                                   stderr=subprocess.STDOUT, start_new_session=True)
        try:
            end = time.time() + JAR_TIMEOUT
            while 'Done (' not in log.read_text(encoding='utf-8', errors='replace'):
                if process.poll() is not None:
                    raise Failure('the server stopped while starting')
                if time.time() > end:
                    raise Failure(f"the server didn't start in {JAR_TIMEOUT // 60} minutes")
                time.sleep(1)
            for command in ('forceload add 0 0', 'setblock 0 100 0 minecraft:chest',
                            'item replace block 0 100 0 container.0 with wandofvariance:wand_of_variance',
                            'data get block 0 100 0 Items', 'stop'):
                process.stdin.write((command + '\n').encode())
                process.stdin.flush()
                time.sleep(1)
            process.wait(120)
        except (BrokenPipeError, subprocess.TimeoutExpired) as e:
            raise Failure(f"the server didn't stop normally: {e}")
        finally:
            stop(process)
    if not re.search(r'has the following block data: .*"wandofvariance:wand_of_variance"', log.read_text(encoding='utf-8', errors='replace')):
        raise Failure('the wand is not in the game')
    return jars[0].name


# ---------------------------------------------------------------------------------------------------------------------

def main():
    targets = sorted((p.stem for p in (ROOT / 'versions').glob('*.properties')), key=numbers)
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--accept-eula', action='store_true', help='you accept https://aka.ms/MinecraftEULA for the servers it starts')
    parser.add_argument('--mc', action='append', choices=targets, help='only this version (can be repeated)')
    parser.add_argument('--loader', action='append', choices=LOADERS, help='only this loader (can be repeated)')
    parser.add_argument('--client', action='store_true', help='also open the game itself and take screenshots')
    parser.add_argument('--jobs', type=int, help='how many versions to test at once (default: one per 5 GB of memory, at most 3, or 2 with --client)')
    options = parser.parse_args()
    if not options.accept_eula:
        parser.error('Minecraft servers only start with --accept-eula, see https://aka.ms/MinecraftEULA')
    if options.client and not all(map(shutil.which, ('Xvfb', 'xdotool', 'import'))):
        parser.error('--client needs the packages xvfb xdotool imagemagick mesa-vulkan-drivers libegl1 libegl-mesa0')
    try:
        find_java(25)
        if not re.search(r'JAVA_VERSION="25[."]', (Path(os.environ.get('JAVA_HOME', '')) / 'release').read_text()):
            raise OSError
    except (Failure, OSError):
        parser.error('set JAVA_HOME to Java 25, which Gradle needs')
    memory = os.sysconf('SC_PAGE_SIZE') * os.sysconf('SC_PHYS_PAGES') / 1024 ** 3
    jobs = options.jobs or max(1, min(2 if options.client else 3, int(memory / 5)))

    loaders = options.loader or LOADERS
    plan = {}
    for target in options.mc or targets:
        properties = read_properties(ROOT / 'versions' / f'{target}.properties')
        tests = plan[target] = []
        for loader in loaders:
            if properties.get(f'{loader}_version'):
                tests.append((loader, 'code', lambda t=target, l=loader: test_code(t, l, False)))
                if options.client:
                    tests.append((loader, 'client', lambda t=target, l=loader: test_client(t, l)))
            elif loader == 'neoforge' and properties.get('legacy_neoforge_version'):
                tests.append((loader, 'code', lambda t=target: test_code(t, 'forge', True)))
        # Last, because these take the self-test out of the copy again
        for loader in loaders:
            if properties.get(f'{loader}_version') and renamed(target, loader):
                tests.append((loader, 'jar', lambda t=target, l=loader: test_jar(t, l)))
    total = sum(map(len, plan.values()))
    if not total:
        parser.error('that loader has no jar for that version')
    say(f'{total} tests, {jobs} at a time')

    problems = []

    def run_target(target):
        for loader, kind, test in plan[target]:
            started = time.time()
            try:
                result, detail = 'ok  ', test()
            except Failure as e:
                result, detail = 'FAIL', str(e)
            except Exception as e:  # A broken test must not look like a passed one
                result, detail = 'FAIL', f'{type(e).__name__}: {e}'
            if result == 'FAIL':
                problems.append(f'{target} {loader} {kind}: {detail}')
            say(f'{result} {target:7} {loader:9} {kind:7} {time.time() - started:4.0f}s  {detail}')

    with concurrent.futures.ThreadPoolExecutor(jobs) as pool:
        list(pool.map(run_target, plan))

    if problems:
        say(f'\n{len(problems)} of {total} failed:\n  ' + '\n  '.join(problems))
        sys.exit(1)
    if options.mc or options.loader:
        say('\nPassed, but only the part you picked was tested.')
    else:
        say('\nEverything passed.')


if __name__ == '__main__':
    main()
