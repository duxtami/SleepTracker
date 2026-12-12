"""Exercise the signed APK on a cloud emulator and save screen evidence."""

import argparse
import json
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path


PACKAGE = "com.sleeptracker.app"
ACTIVITY = f"{PACKAGE}/.MainActivity"


def adb(*args, binary=False):
    result = subprocess.run(
        ["adb", *args], check=True, capture_output=True, timeout=45
    )
    return result.stdout if binary else result.stdout.decode()


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node.get("bounds", ""))))


class Screen:
    def __init__(self, root):
        self.root = root
        self.parents = {child: parent for parent in root.iter() for child in parent}

    def actions(self, label):
        matches = {}
        for node in self.root.iter("node"):
            if label not in (node.get("text"), node.get("content-desc")):
                continue
            action = node
            # Compose exposes the active tab as selected instead of clickable.
            # Other tabs must still expose a click action before we can tap them.
            while (
                action is not None
                and action.get("clickable") != "true"
                and action.get("selected") != "true"
            ):
                action = self.parents.get(action)
            if action is not None:
                rect = bounds(action)
                if len(rect) == 4 and rect[2] > rect[0] and rect[3] > rect[1]:
                    matches[rect] = action
        return list(matches.values())

    def action(self, label):
        matches = self.actions(label)
        assert len(matches) == 1, (
            f"Expected one visible, clickable or selected {label!r}, got {len(matches)}. "
            f"Visible text: {[n.get('text') for n in self.root.iter('node') if n.get('text')]}"
        )
        return matches[0]

    def contains(self, text):
        return any(
            text in node.get("text", "") or text in node.get("content-desc", "")
            for node in self.root.iter("node")
        )


def capture(output, name):
    adb("shell", "uiautomator", "dump", "--compressed", "/sdcard/navigation.xml")
    xml = adb("exec-out", "cat", "/sdcard/navigation.xml")
    (output / f"{name}.xml").write_text(xml)
    (output / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    return Screen(ET.fromstring(xml))


def tap(node):
    left, top, right, bottom = bounds(node)
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
    time.sleep(0.6)


def launch(output, name):
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    for _ in range(12):
        screen = capture(output, name)
        if screen.contains("Tap to sleep"):
            return screen
        if screen.contains("Pixel Launcher isn't responding"):
            tap(screen.action("Close app"))
            adb("shell", "am", "start", "-W", "-n", ACTIVITY)
        time.sleep(2)
    raise AssertionError(f"Home screen did not become ready; inspect {name}.png")


def check_tabs(screen, analysis, width, height, rail=False):
    tabs = [screen.action(label) for label in ("Sleep", "Timeline", analysis)]
    rectangles = [bounds(node) for node in tabs]
    for label, rect in zip(("Sleep", "Timeline", analysis), rectangles):
        left, top, right, bottom = rect
        assert 0 <= left < right <= width and 0 <= top < bottom <= height, (
            f"{label} is clipped: {rect}, screen {width}x{height}"
        )
        if rail:
            assert right < width / 3, f"{label} is missing from the navigation rail"
        else:
            assert top > height / 2, f"{label} is missing from the bottom bar"
    for first, second in zip(rectangles, rectangles[1:]):
        overlap_width = min(first[2], second[2]) - max(first[0], second[0])
        overlap_height = min(first[3], second[3]) - max(first[1], second[1])
        assert overlap_width <= 0 or overlap_height <= 0, "Navigation tabs overlap"
    return rectangles


def check_no_settings_tab(screen, rectangles, rail=False):
    for node in screen.actions("Settings"):
        left, top, right, bottom = bounds(node)
        if rail:
            assert left >= max(rect[2] for rect in rectangles), "Settings remains in the rail"
        else:
            assert bottom <= min(rect[1] for rect in rectangles), "Settings remains in the bottom bar"


def exercise(output, name, width, height, density, font_scale, rail=False):
    adb("shell", "wm", "size", f"{width}x{height}")
    adb("shell", "wm", "density", str(density))
    adb("shell", "settings", "put", "system", "font_scale", str(font_scale))
    screen = launch(output, f"{name}-sleep")
    rectangles = check_tabs(screen, "Analysis", width, height, rail)
    check_no_settings_tab(screen, rectangles, rail)

    tap(screen.action("Timeline"))
    screen = capture(output, f"{name}-timeline")
    assert screen.contains("recorded nights"), "Timeline tab did not open sleep history"
    rectangles = check_tabs(screen, "Analysis", width, height, rail)
    check_no_settings_tab(screen, rectangles, rail)
    assert screen.action("Timeline").get("selected") == "true", "Timeline selection was lost"

    if not rail:
        tap(screen.action("Add sleep entry"))
        screen = capture(output, f"{name}-add-entry")
        assert screen.contains("Start") and screen.contains("End"), "Manual sleep entry did not open"
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(0.6)
        screen = capture(output, f"{name}-timeline-after-sheet")

    tap(screen.action("Analysis"))
    screen = capture(output, f"{name}-analysis")
    assert screen.contains("Trends, rhythm & sleep consistency"), "Analysis tab did not open"
    rectangles = check_tabs(screen, "Analysis", width, height, rail)
    check_no_settings_tab(screen, rectangles, rail)
    assert screen.action("Analysis").get("selected") == "true", "Analysis selection was lost"

    tap(screen.action("Settings"))
    screen = capture(output, f"{name}-settings")
    assert screen.contains("Personalize theme, sleep goal & tracking"), "Header Settings did not open"
    rectangles = check_tabs(screen, "Analysis", width, height, rail)
    check_no_settings_tab(screen, rectangles, rail)
    tap(screen.action("Timeline"))
    screen = capture(output, f"{name}-timeline-from-settings")
    assert screen.contains("recorded nights"), "Timeline is unreachable from Settings"
    check_tabs(screen, "Analysis", width, height, rail)
    tap(screen.action("Sleep"))
    screen = capture(output, f"{name}-sleep-return")
    assert screen.contains("Tap to sleep"), "Sleep tab did not return home"
    print(f"PASS: {name}: all tabs reachable, no Settings tab", flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", required=True)
    parser.add_argument("--baseline-apk", required=True)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    report = {}
    try:
        time.sleep(15)
        adb("shell", "wm", "size", "1080x2400")
        adb("shell", "wm", "density", "420")
        adb("shell", "settings", "put", "system", "font_scale", "1.0")
        adb("install", "-r", args.baseline_apk)
        screen = launch(args.output, "baseline-sleep")
        regressions = {}
        try:
            check_tabs(screen, "Insights", 1080, 2400)
        except AssertionError as error:
            regressions["home"] = str(error)
            print(f"REPRODUCED v1.1.2 home: {error}", flush=True)
        tap(min(screen.actions("Settings"), key=lambda node: bounds(node)[1]))
        screen = capture(args.output, "baseline-settings")
        assert screen.contains("Personalize theme, sleep goal & tracking"), "Baseline Settings did not open"
        try:
            check_tabs(screen, "Insights", 1080, 2400)
        except AssertionError as error:
            regressions["settings"] = str(error)
            print(f"REPRODUCED v1.1.2 Settings: {error}", flush=True)
        assert regressions, "Baseline did not reproduce missing navigation tabs"
        report["baseline_regression"] = regressions

        adb("install", "-r", args.apk)
        configurations = [
            ("phone", 1080, 2400, 420, 1.0, False),
            ("small-phone", 720, 1600, 360, 1.0, False),
            ("large-text", 1080, 2400, 420, 1.3, False),
            ("tablet", 1200, 1920, 240, 1.0, True),
        ]
        for configuration in configurations:
            exercise(args.output, *configuration)
            report[configuration[0]] = "passed"
    finally:
        (args.output / "results.json").write_text(json.dumps(report, indent=2))
        try:
            (args.output / "logcat.txt").write_text(adb("logcat", "-d", "-t", "1500"))
        except subprocess.SubprocessError:
            pass


if __name__ == "__main__":
    main()
