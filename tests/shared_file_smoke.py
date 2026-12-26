"""Disposable emulator: a separate synthetic source shares one read-granted file."""
import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET

from smoke_diagnostics import report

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
        shell("uiautomator", "dump", "/sdcard/dispatch-shared-file-smoke.xml")
        return ET.fromstring(shell("cat", "/sdcard/dispatch-shared-file-smoke.xml"))
    def find(text, package=PACKAGE, scroll=False):
        for attempt in range(14):
            for n in snapshot().iter("node"):
                if n.get("package") == package and text in (n.get("text"), n.get("content-desc")):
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
        return any(n.get("package") == PACKAGE and n.get("text") == text for n in snapshot().iter("node"))
    def waiting_cancel():
        # The main screen has a Cancel of its own that closes Dispatch. Take the
        # button only from a screen that also shows the waiting message.
        for _ in range(10):
            nodes = [n for n in snapshot().iter("node") if n.get("package") == PACKAGE]
            if any(n.get("text") == "Checking file access" for n in nodes):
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
    try:
        for scenario in ("qa.SEND", "qa.VIEW"):
            start(scenario)
            if any(n.get("text") == "Welcome to Dispatch" for n in snapshot().iter("node")):
                tap("Skip guide")
            find("Open selected file")
            find("Type: text/plain")
            tap("Dispatch QA recipient")
            tap("Open file once")
            find("PASS: selected content read; no write or persistent grant", package=RECIPIENT)
            print("PASS synthetic " + scenario + " file intake and read-only handoff")
        for scenario in ("qa.NO_GRANT", "qa.MISMATCH"):
            start(scenario)
            find("Shared file not accepted. Select one supported file with read access.", scroll=True)
            print("PASS rejection " + scenario)
        # Multiple-file sharing is deliberately not advertised in intent filters.
        # Check explicit unsupported-entry feedback from the disposable shell.
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", PACKAGE + "/.MainActivity",
              "-a", "android.intent.action.SEND_MULTIPLE", "-t", "text/plain")
        find("Multiple shared files are not supported yet. Choose one document.", scroll=True)
        print("PASS unsupported multiple-item intake")
        # The provider answers after 9 seconds and Dispatch waits 5. Reading the
        # screen can take longer than that on a hosted emulator, so the first run
        # measures the waiting screen and the second one cancels without reading.
        refused = "Shared file not accepted. Select one supported file with read access."
        start("qa.SLOW")
        cancel_at = waiting_cancel()
        find(refused)
        time.sleep(5)
        assert not visible("Open selected file"), "A late provider result was shown"
        print("PASS bounded provider wait and late-result suppression")
        start("qa.SLOW")
        time.sleep(1)
        shell("input", "tap", *cancel_at)
        find("Find compatible apps")
        # A timeout always leaves the refusal message. Its absence, now and after
        # the provider has answered, shows that the tap itself cancelled the wait.
        assert not visible(refused), "The wait timed out instead of being cancelled"
        time.sleep(10)
        find("Find compatible apps")
        assert not visible(refused), "The cancelled wait still timed out"
        assert not visible("Open selected file"), "A cancelled provider result was shown"
        print("PASS slow-provider cancellation and stale-result suppression")
        # Save only the exact MIME type and recipient in the current profile.
        start("qa.SEND")
        find("Open selected file")
        find("Profile: Personal")
        tap("Dispatch QA recipient")
        tap("Remember app for this file type")
        find("File-type preference saved in Personal.", scroll=True)
        tap("Cancel")
        find("Find compatible apps")
        start("qa.SEND")
        find("Preferred: Dispatch QA recipient", scroll=True)
        find("Forget file-type preference", scroll=True)
        tap("Cancel")
        find("Find compatible apps")
        tap("Profile: Personal")
        tap("Family")
        find("Profile: Family")
        start("qa.VIEW")
        find("Open selected file")
        find("Profile: Family")
        find("Dispatch QA recipient", scroll=True)
        tap("Cancel")
        find("Find compatible apps")
        tap("Profile: Family")
        tap("Personal")
        find("Profile: Personal")
        start("qa.SEND")
        find("Preferred: Dispatch QA recipient", scroll=True)
        tap("Forget file-type preference")
        find("File-type preference removed.", scroll=True)
        tap("Cancel")
        start("qa.SEND")
        find("Dispatch QA recipient", scroll=True)
        print("PASS MIME preference persistence, profile isolation and removal")
    except Exception:
        report(shell)
        raise
    finally:
        for package in (PACKAGE, RECIPIENT, SOURCE):
            shell("am", "force-stop", package)
        shell("rm", "-f", "/sdcard/dispatch-shared-file-smoke.xml")

if __name__ == "__main__":
    main()
