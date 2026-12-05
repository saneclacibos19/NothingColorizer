#!/usr/bin/env python3
"""Restart only user 0's launcher and require a real foreground-tint event."""
import argparse
from pathlib import Path
import subprocess
import re

def valid_tint_log(output, pid, require_widgets=False, require_clock=False, graphics=()):
    if not pid.isdecimal():
        return False
    current = "\n".join(line for line in output.splitlines()
                        if re.search(rf"\s{pid}\s+\d+\s+[A-Z]\s", line))
    return ("Foreground applied:" in current and "Tint unavailable" not in current
            and "Widget view tint skipped" not in current
            and "Process: com.nothing.launcher," not in current
            and (not require_widgets or "Widget foreground applied:" in current)
            and (not require_clock or "Widget paint applied: com.nothing.cardwidget.NTTextClock" in current)
            and all("Widget graphic applied: " + name + ";" in current for name in graphics))

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--widgets", action="store_true", help="Require a real widget tint event too")
    parser.add_argument("--clock", action="store_true", help="Require an actual Nothing clock draw too")
    parser.add_argument("--graphic", action="append", default=[], help="Require this graphic's tint event")
    args = parser.parse_args()
    capture = subprocess.Popen(
        [args.adb, "logcat", "-v", "threadtime", "-T", "1", "-s",
         "NothingAccentIcons:I", "AndroidRuntime:E", "*:S"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
    )
    try:
        subprocess.run([args.adb, "shell", "am", "force-stop", "--user", "0",
                        "com.nothing.launcher"], check=True)
        subprocess.run([args.adb, "shell", "am", "start", "--user", "0", "-n",
                        "com.nothing.launcher/com.android.searchlauncher.SearchLauncher"], check=True)
        subprocess.run([args.adb, "shell", "input", "keyevent", "KEYCODE_HOME"], check=True)
        try:
            output, _ = capture.communicate(timeout=15)
        except subprocess.TimeoutExpired:
            capture.terminate()
            output, _ = capture.communicate(timeout=5)
    finally:
        if capture.poll() is None:
            capture.kill()
            capture.wait()
    pid = subprocess.check_output(
        [args.adb, "shell", "pidof", "com.nothing.launcher"], text=True).strip()
    report = Path(__file__).resolve().parents[1] / "build/device-check.log"
    report.parent.mkdir(parents=True, exist_ok=True)
    report.write_text(output)
    print(output)
    if not valid_tint_log(output, pid, args.widgets, args.clock, args.graphic):
        raise SystemExit("FAIL: no confirmed foreground tint in the current launcher process")
    print("PASS: real launcher applied foreground tint; inspect the home screen visually too")

if __name__ == "__main__":
    main()
