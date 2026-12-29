import argparse
import re
import subprocess
import sys
import time
from pathlib import Path


def run(cmd: list[str], check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(cmd, text=True, capture_output=True, check=check)


def adb(serial: str, *args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return run(["adb", "-s", serial, *args], check=check)


def dump_ui(serial: str) -> str:
    adb(serial, "shell", "uiautomator", "dump", "/sdcard/noteit_ui.xml", check=False)
    res = adb(serial, "shell", "cat", "/sdcard/noteit_ui.xml", check=False)
    return res.stdout


def find_center(xml: str, pattern: str) -> tuple[int, int] | None:
    match = re.search(pattern, xml)
    if not match:
        return None
    x1, y1, x2, y2 = (int(match.group(i)) for i in range(1, 5))
    return (x1 + x2) // 2, (y1 + y2) // 2


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--serial", required=True)
    parser.add_argument("--apk", required=True)
    args = parser.parse_args()

    apk_path = Path(args.apk)
    if not apk_path.is_file():
        print(f"APK not found: {apk_path}", file=sys.stderr)
        return 1

    serial = args.serial
    adb(serial, "shell", "wm", "size", "1080x2400", check=False)
    adb(serial, "shell", "wm", "density", "420", check=False)
    adb(serial, "install", "-r", str(apk_path))
    adb(serial, "shell", "am", "force-stop", "com.noteit.app", check=False)
    adb(serial, "logcat", "-c", check=False)
    adb(serial, "shell", "am", "start", "-W", "-n", "com.noteit.app/.MainActivity")

    home_xml = ""
    for _ in range(20):
        time.sleep(1.5)
        home_xml = dump_ui(serial)
        if "Open search" in home_xml:
            break
    if "Open search" not in home_xml:
        print("Home screen did not render Open search control", file=sys.stderr)
        print(adb(serial, "logcat", "-d", "-t", "60", "AndroidRuntime:E", "*:S", check=False).stdout)
        return 1

    grocery = find_center(home_xml, r'text="Master Grocery &amp; Pantry List"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if grocery is None:
        print("Seeded Master Grocery note missing on Home screen", file=sys.stderr)
        return 1

    adb(serial, "shell", "input", "tap", str(grocery[0]), str(grocery[1]))
    time.sleep(1.8)
    editor_xml = dump_ui(serial)
    if 'checkable="true"' not in editor_xml:
        print("Expected toggleable checkbox semantics inside note editor", file=sys.stderr)
        return 1

    box = find_center(editor_xml, r'class="android\.widget\.CheckBox"[^>]*checked="false"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if box is None:
        print("Could not find an unchecked CheckBox node to toggle", file=sys.stderr)
        return 1

    before_counts = re.search(r'text="(\d+) open · (\d+) done"', editor_xml)
    if before_counts is None:
        print("Could not read open/done counter before toggle", file=sys.stderr)
        return 1
    before_open = int(before_counts.group(1))
    before_done = int(before_counts.group(2))

    adb(serial, "shell", "input", "tap", str(box[0]), str(box[1]))
    time.sleep(1.2)
    after_xml = dump_ui(serial)
    after_counts = re.search(r'text="(\d+) open · (\d+) done"', after_xml)
    if after_counts is None:
        print("Could not read open/done counter after toggle", file=sys.stderr)
        return 1
    after_open = int(after_counts.group(1))
    after_done = int(after_counts.group(2))
    if after_open != before_open - 1 or after_done != before_done + 1:
        print(
            f"Checkbox toggle did not update counts: ({before_open},{before_done}) -> ({after_open},{after_done})",
            file=sys.stderr,
        )
        return 1

    crashes = adb(serial, "logcat", "-d", "AndroidRuntime:E", "*:S", check=False).stdout.strip()
    if crashes:
        print("Fatal crash detected in logcat:", file=sys.stderr)
        print(crashes, file=sys.stderr)
        return 1

    print(f"Android regression passed: ({before_open},{before_done}) -> ({after_open},{after_done})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
