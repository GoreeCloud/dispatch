"""Hosted disposable AVD only: rule/preference isolation and restart persistence."""
import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.goreecloud.dispatch"
RECIPIENT = PACKAGE + ".qa"
URL = "https://example.com/dispatch-profile-test"
LABEL = "Dispatch QA web recipient"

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

    def launch():
        shell("am", "force-stop", PACKAGE)
        out = shell("am", "start", "-W", "-n", PACKAGE + "/.MainActivity",
                    "-a", "android.intent.action.VIEW", "-d", URL)
        if "Status: ok" not in out:
            raise RuntimeError("Dispatch failed to launch")

    def snapshot():
        shell("uiautomator", "dump", "/sdcard/dispatch-profile-smoke.xml")
        return ET.fromstring(shell("cat", "/sdcard/dispatch-profile-smoke.xml"))

    def swipe(up):
        shell("input", "swipe", "540", "650" if up else "1500",
              "540", "1500" if up else "650", "300")
        time.sleep(0.3)

    def top():
        for _ in range(7):
            swipe(True)

    def find(text, package=PACKAGE, scroll=True):
        for attempt in range(14):
            for node in snapshot().iter("node"):
                if node.get("package") == package and text in (node.get("text"), node.get("content-desc")):
                    return node
            if scroll and 1 <= attempt <= 7:
                swipe(False)
            elif scroll and attempt > 7:
                swipe(True)
            time.sleep(0.4)
        # Synthetic fixture only. Report the observed UI to distinguish missing
        # eligible handler, label mismatch, and viewport/scroll problems.
        observed = [(n.get("text"), n.get("content-desc")) for n in snapshot().iter("node")
                    if n.get("package") == PACKAGE and (n.get("text") or n.get("content-desc"))]
        print("Synthetic UI controls:", observed[:80], flush=True)
        raise AssertionError("Expected visible control: " + text)

    def tap(text, scroll=True):
        node = find(text, scroll=scroll)
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if not bounds:
            raise AssertionError("Missing control bounds")
        x1,y1,x2,y2 = map(int,bounds.groups())
        assert x1 < x2 and y1 < y2
        shell("input", "tap", str((x1+x2)//2), str((y1+y2)//2))

    def switch(current, target):
        top()
        tap("Profile: " + current)
        tap(target, scroll=False)
        find("Profile: " + target)

    try:
        launch()
        # A previous suite may have failed before completing onboarding.
        if any(n.get("text") == "Welcome to Dispatch" for n in snapshot().iter("node")):
            tap("Skip guide", scroll=False)
        find("Profile: Personal")
        # Query resolution in the disposable shell is diagnostic; the UI must
        # still expose and launch the exact synthetic recipient.
        for flags in ("0x10000", "0x30000"):
            matches = shell("cmd", "package", "query-activities", "--brief", "--query-flags", flags,
                            "-a", "android.intent.action.VIEW", "-c", "android.intent.category.BROWSABLE", "-d", URL)
            print("Fixture query flags " + flags + ": " + matches, flush=True)
            if flags == "0x30000" and RECIPIENT + "/.WebReceiveActivity" not in matches and RECIPIENT + "/" + RECIPIENT + ".WebReceiveActivity" not in matches:
                raise AssertionError("Synthetic web recipient absent from matching activities")
        # Ensure an actual preferred app is selected, not merely a label.
        # Both the initial selection and the final handoff must use the fixture.
        tap(RECIPIENT)
        tap("Remember selected app")
        find("Preference saved in Personal.")
        launch()
        find("Profile: Personal")
        find("Forget this domain")
        find("Preferred: " + LABEL)
        tap("Preferred: " + LABEL)
        tap("Add rule")
        find("1 of 128 · 0 conflicting rules")
        launch()
        find("Profile: Personal")
        find("Preferred: " + LABEL)
        find("1 of 128 · 0 conflicting rules")
        switch("Personal", "Family")
        find("No eligible rule suggestion.")
        find(LABEL)
        # The Family context must have no saved preference for this host.
        controls = snapshot()
        assert not any(n.get("text") == "Forget this domain" for n in controls.iter("node"))
        find("0 of 128 · 0 conflicting rules")
        launch()
        find("Profile: Family")
        find("No eligible rule suggestion.")
        switch("Family", "Personal")
        find("Preferred: " + LABEL)
        find("1 of 128 · 0 conflicting rules")
        top()
        tap("Preferred: " + LABEL)
        tap("Open once")
        find("PASS synthetic web handoff", package=RECIPIENT, scroll=False)
        print("PASS profile rule and preference isolation, restart and explicit web handoff")
    finally:
        shell("am", "force-stop", PACKAGE)
        shell("am", "force-stop", RECIPIENT)
        shell("rm", "-f", "/sdcard/dispatch-profile-smoke.xml")

if __name__ == "__main__":
    main()
