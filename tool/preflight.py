#!/usr/bin/env python3
"""Fast local checks for the KeySathi Flutter MVP."""
from pathlib import Path
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]

def run(*command: str) -> None:
    print("+", " ".join(command), flush=True)
    subprocess.run(command, cwd=ROOT, check=True)

try:
    run("dart", "format", "--output=none", "--set-exit-if-changed", "lib", "test")
    run("flutter", "analyze")
    run("flutter", "test", "--fail-fast")
    for path in (
        ROOT / "android/app/src/main/AndroidManifest.xml",
        ROOT / "android/app/src/main/res/xml/method.xml",
    ):
        ET.parse(path)
    print("Android XML parsed successfully")
    run(sys.executable, "tool/validate_avro_rules.py")
except (subprocess.CalledProcessError, OSError, ET.ParseError) as error:
    print(f"preflight failed: {error}", file=sys.stderr)
    sys.exit(1)
