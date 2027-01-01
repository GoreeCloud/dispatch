"""Disposable emulator: first start, links that really arrive through Android, and the widget. Synthetic content only."""
import argparse
import os
import re
import subprocess
import time

from smoke_diagnostics import report, screen

PACKAGE = "com.goreecloud.dispatch"
RECIPIENT = PACKAGE + ".qa"
SOURCE = PACKAGE + ".qasource"
LINK = "https://recipes.example.org/autumn/pumpkin-soup"
BROWSER = "android.app.role.BROWSER"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--serial", required=True)
    parser.add_argument("--confirm-disposable-emulator", action="store_true", required=True)
    args = parser.parse_args()
    if not re.fullmatch(r"emulator-[0-9]+", args.serial):
        parser.error("Disposable emulator required")
    shots = os.environ.get("DISPATCH_SHOTS")

    def adb(*argv, binary=False):
        out = subprocess.run(["adb", "-s", args.serial, *argv], check=True, capture_output=True, timeout=45).stdout
        return out if binary else out.decode()

    def shell(*argv):
        return adb("shell", *argv)

    if shell("getprop", "ro.kernel.qemu").strip() != "1" or "dispatch_qa" not in adb("emu", "avd", "name").splitlines():
        raise RuntimeError("Wrong disposable AVD")

    def shot(name):
        if shots:
            time.sleep(0.6)
            with open(os.path.join(shots, name + ".png"), "wb") as f:
                f.write(adb("exec-out", "screencap", "-p", binary=True))

    def nodes():
        return screen(shell, "/sdcard/dispatch-setup-smoke.xml")

    def has(node, text, part):
        values = (node.get("text") or "", node.get("content-desc") or "")
        return any(text in v for v in values) if part else text in values

    def find(text, part=False, nth=0, scroll=True):
        for attempt in range(12):
            found = [n for n in nodes() if has(n, text, part)]
            if len(found) > nth:
                return found[nth]
            if scroll and attempt in (3, 4, 5):
                shell("input", "swipe", "540", "1500", "540", "900", "300")
            time.sleep(0.5)
        raise AssertionError("Expected: " + text)

    def absent(text, part=False):
        assert not any(has(n, text, part) for n in nodes()), "Unexpected: " + text

    def tap(text, part=False, nth=0):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", find(text, part, nth).get("bounds", "")))
        assert x1 < x2 and y1 < y2
        shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
        time.sleep(0.8)

    def home():
        shell("am", "force-stop", PACKAGE)
        out = shell("am", "start", "-W", "-n", PACKAGE + "/.MainActivity", "-a", "android.intent.action.MAIN")
        assert "Status: ok" in out
        time.sleep(1)

    def role(verb):
        shell("cmd", "role", verb, BROWSER, PACKAGE)

    def widget(scenario):
        shell("am", "force-stop", SOURCE)
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", SOURCE + "/.WidgetActivity", "-a", scenario)
        time.sleep(2)
        absent("Widget not bound")

    try:
        shell("cmd", "uimode", "night", "no")
        home()
        find("Step 1 of 4")
        shot("setup-1")
        bars = set(re.findall(r"LIGHT_(?:STATUS|NAVIGATION)_BARS", shell("dumpsys", "window", "displays")))
        print("Dark symbols asked for on:", sorted(bars) or "none", flush=True)
        tap("Show me how")
        find("Let links come here first")
        find("Android calls this “Browser app”", part=True, scroll=False)
        find("Pick Dispatch, then Always", part=True, scroll=False)
        find("Open Android settings", scroll=False)
        shot("setup-2")
        tap("Not now")
        find("Swipe, then tap")
        shot("setup-3")
        def place():
            return next(int(m.group(1)) for m in (re.search(r", app (\d+) of \d+", n.get("content-desc") or "") for n in nodes()) if m)
        # Several times, and quicker each time: one lost swipe in many is still a fault.
        for turn, quick in enumerate((180, 140, 100, 80, 60, 180, 60, 180)):
            before = place()
            left = turn % 2 == 0
            shell("input", "swipe", *(("760", "700", "320", "700") if left else ("320", "700", "760", "700")), str(quick))
            time.sleep(1)
            assert place() == before + (1 if left else -1), "Swipe %d of %d ms did not move the hand" % (turn + 1, quick)
        tap("Open in ", part=True)
        find("It all stays on this phone")
        shot("setup-4")
        shell("input", "keyevent", "4")
        find("Swipe, then tap")
        tap("Skip the practice")
        tap("Start using Dispatch")
        find("Your choices")
        home()
        absent("Show me how")
        print("PASS setup in four steps, nothing opened by the practice, not shown again")

        assert "Success" in shell("pm", "clear", PACKAGE)
        home()
        tap("Show me how")
        tap("Open Android settings")
        time.sleep(2)
        absent("Let links come here first")
        role("add-role-holder")
        shell("input", "keyevent", "4")
        find("Swipe, then tap")
        tap("Back to the step before")
        find("Links come here already")
        print("PASS Android's settings open and the setup sees the change")

        # No component here: Android itself must bring the link to Dispatch.
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-a", "android.intent.action.VIEW", "-c", "android.intent.category.BROWSABLE", "-d", LINK)
        find("The front card opens your link", scroll=False)
        tap("No tips")
        find("recipes.example.org")
        find("Open in ", part=True)
        absent("Show me how")
        print("PASS a link arrives through Android")
        role("remove-role-holder")

        shell("appwidget", "grantbind", "--package", SOURCE, "--user", "0")
        widget("qa.LINK")
        find("Link copied?")
        shot("widget-light")
        tap("Paste")
        find("recipes.example.org")
        find("Open in ", part=True)
        shot("widget-link")
        widget("qa.TEXT")
        tap("Paste link", nth=1)
        find("No link was copied")
        shot("widget-no-link")
        shell("cmd", "uimode", "night", "yes")
        widget("qa.TEXT")
        shot("widget-dark")
        print("PASS widget in three sizes, with and without a copied link")

        shell("cmd", "uimode", "night", "no")
        assert "Success" in shell("pm", "clear", PACKAGE)
        shell("settings", "put", "system", "font_scale", "1.8")
        home()
        shot("setup-1-large-text")
        tap("Show me how")
        tap("Not now")
        shot("setup-3-large-text")
        tap("Skip the practice")
        tap("Start using Dispatch")
        print("PASS setup with large text")
    except Exception:
        shot("setup-failure")
        report(shell)
        raise
    finally:
        shell("settings", "put", "system", "font_scale", "1.0")
        shell("cmd", "uimode", "night", "no")
        subprocess.run(["adb", "-s", args.serial, "shell", "cmd", "role", "remove-role-holder", BROWSER, PACKAGE], capture_output=True, timeout=45)
        for package in (PACKAGE, RECIPIENT, SOURCE):
            shell("am", "force-stop", package)


if __name__ == "__main__":
    main()
