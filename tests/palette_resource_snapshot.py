"""Read-only Android palette probe. No install, su, settings writes or restarts."""

import argparse
import json
import os
import re
import subprocess


def resource_names():
    names = [f"system_{family}_{shade}"
             for family in ("accent1", "accent2", "accent3", "neutral1", "neutral2")
             for shade in (0, 10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)]
    return names + [f"system_{role}_{theme}" for role in ("primary", "secondary", "tertiary")
                    for theme in ("light", "dark")]


def verify_independent_change(before, after, accent):
    """Evidence gate for one experiment, not an apply mechanism or a convergence check."""
    if accent not in (1, 2, 3):
        raise ValueError("Expected accent 1, 2 or 3")
    for state in (before, after):
        colors = state.get("colors", {})
        if type(state.get("user")) is not int or state["user"] < 0 or set(colors) != set(resource_names()):
            raise ValueError("Incomplete resource snapshot")
        if any(not isinstance(value, str) or not re.fullmatch(r"#[0-9a-fA-F]{8}", value)
               for value in colors.values()):
            raise ValueError("Invalid resource color")
    for field in ("user", "theme", "night_mode"):
        if (field != "user" and not isinstance(before.get(field), str)) or before[field] != after.get(field):
            raise ValueError(f"Snapshot state changed: {field}")
    changed = sorted(name for name in resource_names()
                     if before["colors"][name].upper() != after["colors"][name].upper())
    prefix = f"system_accent{accent}_"
    role = ("primary", "secondary", "tertiary")[accent - 1]
    roles = {f"system_{role}_light", f"system_{role}_dark"}
    if not any(name.startswith(prefix) for name in changed) or not roles.issubset(changed):
        raise ValueError("Expected tonal and both semantic roles to change")
    if any(not name.startswith(prefix) and name not in roles for name in changed):
        raise ValueError("Unrelated palette resources changed")
    return changed


def snapshot(adb, user=0):
    if type(user) is not int or user < 0:
        raise ValueError("Explicit non-negative target user required")
    def read(*args):
        return subprocess.run([adb, "shell", *args], check=True, capture_output=True,
                              text=True, timeout=15).stdout.strip()

    def state():
        if read("am", "get-current-user") != "0":
            raise RuntimeError("This probe requires active user 0")
        return (read("settings", "--user", str(user), "get", "secure",
                     "theme_customization_overlay_packages"),
                read("cmd", "uimode", "night"))

    before = state()
    colors = {}
    for name in resource_names():
        value = read("cmd", "overlay", "lookup", "--user", str(user), "android",
                     f"android:color/{name}")
        color = re.fullmatch(r"(?:@\S+\s+->\s+)?(#[0-9a-fA-F]{8})", value)
        if color is None:
            raise RuntimeError(f"Unresolved resource {name}: {value}")
        colors[name] = color[1].upper()
    if state() != before:
        raise RuntimeError("Theme or night mode changed during snapshot; retry when stable")
    return {"user": user, "theme": before[0], "night_mode": before[1], "colors": colors}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default=os.environ.get("ADB", "adb"))
    parser.add_argument("--user", type=int, default=0, help="Explicit profile to read; active owner must remain user 0")
    parser.add_argument("--before", help="Compare with a saved JSON snapshot; read-only")
    parser.add_argument("--accent", type=int, choices=(1, 2, 3))
    args = parser.parse_args()
    if bool(args.before) != (args.accent is not None):
        parser.error("--before and --accent must be supplied together")
    result = snapshot(args.adb, args.user)
    if args.before:
        with open(args.before, encoding="utf-8") as source:
            before = json.load(source)
        result["verified_changed_resources"] = verify_independent_change(before, result, args.accent)
    print(json.dumps(result, indent=2, sort_keys=True))
