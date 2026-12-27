"""Disposable emulator: a separate synthetic source shares one read-granted file."""
import argparse
import os
import re
import subprocess
import time

from smoke_diagnostics import report, screen

PACKAGE = "com.goreecloud.dispatch"
SOURCE = PACKAGE + ".qasource"
RECIPIENT = PACKAGE + ".qa"

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--serial", required=True)
    parser.add_argument("--confirm-disposable-emulator", action="store_true", required=True)
    args = parser.parse_args()
    if not re.fullmatch(r"emulator-[0-9]+", args.serial):
        parser.error("Disposable emulator required")
    def adb(*argv):
        return subprocess.run(["adb", "-s", args.serial, *argv], check=True,
                              text=True, capture_output=True, timeout=45).stdout
    def shell(*argv):
        return adb("shell", *argv)
    if shell("getprop", "ro.kernel.qemu").strip() != "1" or "dispatch_qa" not in adb("emu", "avd", "name").splitlines():
        raise RuntimeError("Wrong disposable AVD")
    def snapshot():
        return screen(shell, "/sdcard/dispatch-shared-file-smoke.xml")
    def find(text, package=PACKAGE, scroll=False, part=False):
        for attempt in range(14):
            for n in snapshot():
                values = (n.get("text") or "", n.get("content-desc") or "")
                if n.get("package") == package and (any(text in v for v in values) if part else text in values):
                    return n
            if scroll:
                start_y, end_y = ("1500", "650") if attempt < 7 else ("650", "1500")
                shell("input", "swipe", "540", start_y, "540", end_y, "350")
            time.sleep(0.5)
        raise AssertionError("Expected control: " + text)
    def center(n):
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
        if not bounds:
            raise AssertionError("Missing bounds")
        x1, y1, x2, y2 = map(int, bounds.groups())
        assert x1 < x2 and y1 < y2
        return str((x1+x2)//2), str((y1+y2)//2)
    def tap(text):
        shell("input", "tap", *center(find(text, scroll=True)))
    def visible(text):
        return any(n.get("package") == PACKAGE and n.get("text") == text for n in snapshot())
    def anything():
        return any(n.get("package") == PACKAGE for n in snapshot())
    def shot(name):
        if os.environ.get("DISPATCH_SHOTS"):
            data = subprocess.run(["adb", "-s", args.serial, "exec-out", "screencap", "-p"], check=True, capture_output=True, timeout=45).stdout
            with open(os.path.join(os.environ["DISPATCH_SHOTS"], name + ".png"), "wb") as f:
                f.write(data)
    def waiting_cancel():
        # Take the button only from a screen that also shows the waiting message.
        for _ in range(10):
            nodes = [n for n in snapshot() if n.get("package") == PACKAGE]
            if any(n.get("text") == "Checking the file" for n in nodes):
                for n in nodes:
                    if n.get("text") == "Cancel":
                        return center(n)
        raise AssertionError("Expected the waiting screen with its Cancel")
    def start(scenario):
        for package in (PACKAGE, RECIPIENT, SOURCE):
            shell("am", "force-stop", package)
        out = shell("am", "start", "-W", "-n", SOURCE + "/.SendActivity", "-a", scenario)
        if "Status: ok" not in out:
            raise AssertionError("Fixture sender did not launch")
    def pick(name):
        # Text files can have other synthetic or system apps too. The plain list has them all.
        if any("see all" in (n.get("text") or "") for n in snapshot()):
            tap(next(n.get("text") for n in snapshot() if "see all" in (n.get("text") or "")))
            find("Open with")
            tap(name)
        find("Open in " + name, scroll=True)
    def home():
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", PACKAGE + "/.MainActivity", "-a", "android.intent.action.MAIN")
        if any(n.get("text") == "Show me how" for n in snapshot()):
            tap("Skip")
            find("Your choices")
    app = "Dispatch QA recipient"
    refused = "This file cannot be passed on"
    try:
        for scenario in ("qa.SEND", "qa.VIEW"):
            start(scenario)
            find("Text file")
            pick(app)
            tap("Open in " + app)
            find("PASS: selected content read; no write or persistent grant", package=RECIPIENT)
            print("PASS synthetic " + scenario + " file intake and read-only handoff")
        for scenario in ("qa.NO_GRANT", "qa.MISMATCH"):
            start(scenario)
            find(refused)
            print("PASS rejection " + scenario)
        # Multiple-file sharing is deliberately not advertised in intent filters.
        # Check explicit unsupported-entry feedback from the disposable shell.
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", PACKAGE + "/.OpenActivity",
              "-a", "android.intent.action.SEND_MULTIPLE", "-t", "text/plain")
        find("One file at a time")
        print("PASS unsupported multiple-item intake")
        # The provider answers after 9 seconds and Dispatch waits 5. Reading the
        # screen can take longer than that on a hosted emulator, so the first run
        # measures the waiting screen and the second one cancels without reading.
        # Reading the screen waits until nothing moves, so the shuffling cards have to stand still here.
        shell("settings", "put", "global", "animator_duration_scale", "0")
        start("qa.SLOW")
        cancel_at = waiting_cancel()
        shell("settings", "put", "global", "animator_duration_scale", "1")
        find(refused)
        time.sleep(5)
        assert not visible("Text file"), "A late provider result was shown"
        print("PASS bounded provider wait and late-result suppression")
        for package in (PACKAGE, RECIPIENT, SOURCE):
            shell("am", "force-stop", package)
        # In one go on the phone: Dispatch waits five seconds, and a slow computer can need longer between two commands.
        shell("am start -W -n %s/.SendActivity -a qa.SLOW > /dev/null; sleep 0.7; input tap %s %s" % (SOURCE, *cancel_at))
        # Cancelling closes the sheet. A timeout would leave the refusal instead,
        # so an empty screen now and after the late answer shows a real cancel.
        time.sleep(1)
        assert not anything(), "The sheet did not close"
        time.sleep(10)
        assert not anything(), "The cancelled request came back"
        print("PASS slow-provider cancellation and stale-result suppression")
        # For the comparison with the drawings only. A picture takes too long inside the timed runs.
        start("qa.SLOW")
        time.sleep(1.5)
        shot("waiting-light")
        # Save only the exact MIME type and recipient in the current profile.
        first = "Put " + app + " first for text files"
        start("qa.SEND")
        pick(app)
        tap(first)
        start("qa.SEND")
        find("Open in " + app, scroll=True)
        find(app + ", app 1 of", part=True)
        shot("file-first-light")
        home()
        tap("Profile: Personal")
        tap("Family")
        find("Profile: Family")
        start("qa.VIEW")
        find("Text file")
        assert not any("First for" in (n.get("content-desc") or "") for n in snapshot()), "Another profile's choice was used"
        home()
        tap("Profile: Family")
        tap("Personal")
        find("Profile: Personal")
        start("qa.SEND")
        find("Open in " + app, scroll=True)
        tap(first)
        start("qa.SEND")
        find("Text file")
        assert not any("First for" in (n.get("content-desc") or "") for n in snapshot()), "The choice was not removed"
        print("PASS MIME preference persistence, profile isolation and removal")
    except Exception:
        report(shell)
        raise
    finally:
        shell("settings", "put", "global", "animator_duration_scale", "1")
        for package in (PACKAGE, RECIPIENT, SOURCE):
            shell("am", "force-stop", package)
        shell("rm", "-f", "/sdcard/dispatch-shared-file-smoke.xml")

if __name__ == "__main__":
    main()
