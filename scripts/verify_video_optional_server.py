"""CI smoke check: start a loopback dedicated server with just the packaged game mod."""
import os
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path


def main():
    if os.environ.get("GITHUB_ACTIONS") != "true":
        raise SystemExit("Run this dedicated-server check in GitHub Actions.")
    repo = Path(__file__).resolve().parents[1]
    runtime = Path(sys.argv[1]).resolve(strict=True)
    server = Path(sys.argv[2]).resolve(strict=True)
    agreement = repo / "OldServerData/minecraft-neoforge/eula.txt"
    if "eula=true" not in agreement.read_text().splitlines():
        raise SystemExit("The repository does not supply an accepted server agreement.")
    mods = server / "mods"
    mods.mkdir(exist_ok=True)
    if any(mods.iterdir()):
        raise SystemExit("Use a fresh dedicated server installation.")
    shutil.copy2(runtime, mods / runtime.name)
    shutil.copyfile(agreement, server / "eula.txt")
    (server / "server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=0\nonline-mode=true\n"
        "view-distance=3\nsimulation-distance=3\nlevel-type=minecraft:flat\n"
    )
    print(f"Starting isolated NeoForge dedicated server with {runtime.name}", flush=True)
    logfile = server / "startup-and-stop.log"
    ready = False
    with logfile.open("w") as output:
        process = subprocess.Popen(["bash", "run.sh", "nogui"], cwd=server, stdin=subprocess.PIPE,
                                   stdout=output, stderr=subprocess.STDOUT, text=True)
        try:
            with logfile.open(errors="replace") as log:
                deadline = time.monotonic() + 240
                while process.poll() is None and time.monotonic() < deadline:
                    if any(re.search(r'Done \([^)]+\)! For help', line) for line in log):
                        ready = True
                        break
                    time.sleep(0.25)
        finally:
            if process.poll() is None:
                try:
                    process.stdin.write("stop\n")
                    process.stdin.flush()
                except BrokenPipeError:
                    pass
            process.stdin.close()
            process.wait(timeout=60)
    lines = logfile.read_text(errors="replace").splitlines()
    print("\n".join(lines[-90:]))
    if not ready or process.returncode or not any("Stopping server" in line for line in lines):
        raise SystemExit("Dedicated server startup or graceful shutdown was not confirmed.")


if __name__ == "__main__":
    main()
