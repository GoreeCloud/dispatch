"""Disposable hosted emulator: real document selection and recipient grant check."""
import argparse
import re
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path

from smoke_diagnostics import report

PACKAGE = "com.goreecloud.dispatch"
RECIPIENT = PACKAGE + ".qa"
FIXTURE = "dispatch-smoke.txt"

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

    if shell("getprop", "ro.kernel.qemu").strip() != "1":
        raise RuntimeError("Target is not an emulator")
    if "dispatch_qa" not in adb("emu", "avd", "name").splitlines():
        raise RuntimeError("Wrong disposable AVD")

    def snapshot():
        shell("uiautomator", "dump", "/sdcard/dispatch-file-smoke.xml")
        return ET.fromstring(shell("cat", "/sdcard/dispatch-file-smoke.xml"))

    def find(text, package, attempts=8, scroll=False):
        for _ in range(attempts):
            root = snapshot()
            for n in root.iter("node"):
                if package(n.get("package", "")) and text in (n.get("text"), n.get("content-desc")):
                    return n
            if scroll:
                shell("input", "swipe", "540", "1500", "540", "650", "350")
            time.sleep(0.6)
        raise AssertionError("Expected control: " + text)

    def tap(text, package, **kwargs):
        node = find(text, package, **kwargs)
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if not bounds:
            raise AssertionError("Missing control bounds")
        x1, y1, x2, y2 = map(int, bounds.groups())
        if x1 >= x2 or y1 >= y2:
            raise AssertionError("Empty control bounds")
        shell("input", "tap", str((x1+x2)//2), str((y1+y2)//2))

    app = lambda p: p == PACKAGE
    picker = lambda p: p.endswith(".documentsui")
    recipient = lambda p: p == RECIPIENT
    remote = "/sdcard/Download/" + FIXTURE
    try:
        shell("mkdir", "-p", "/sdcard/Download")
        with tempfile.TemporaryDirectory() as local:
            path = Path(local) / FIXTURE
            path.write_bytes(b"dispatch synthetic fixture\n")
            adb("push", str(path), remote)
        shell("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + remote)
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", PACKAGE + "/.MainActivity", "-a", "android.intent.action.MAIN")
        if any(n.get("text") == "Welcome to Dispatch" for n in snapshot().iter("node")):
            tap("Skip guide", app)
        tap("Settings", app, scroll=True)
        find("Support", app)
        tap("Report a bug", app, scroll=True)
        find("Bug report draft", app, scroll=True)
        print("PASS Settings and Support draft entry")
        # New clean launcher state for picker tests, without touching real data.
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", PACKAGE + "/.MainActivity", "-a", "android.intent.action.MAIN")
        tap("Choose a file", app)
        # Android DocumentsUI may default to Recent or Downloads.
        try:
            tap(FIXTURE, picker, attempts=3)
        except AssertionError:
            tap("Show roots", picker)
            tap("Downloads", picker)
            tap(FIXTURE, picker, scroll=True)
        find("Open selected file", app)
        find("Type: text/plain", app)
        tap("Dispatch QA recipient", app, scroll=True)
        tap("Open file once", app, scroll=True)
        find("PASS: selected content read; no write or persistent grant", recipient)
        print("PASS actual selected-document bytes and read-only recipient grant")
    except Exception:
        report(shell)
        raise
    finally:
        shell("am", "force-stop", PACKAGE)
        shell("am", "force-stop", RECIPIENT)
        shell("rm", "-f", remote, "/sdcard/dispatch-file-smoke.xml")

if __name__ == "__main__":
    main()
