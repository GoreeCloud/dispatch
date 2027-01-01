"""Shared hands and eyes for the disposable emulator suites. Synthetic content only."""
import argparse
import os
import re
import subprocess
import time

from smoke_diagnostics import report, screen

PACKAGE = "com.goreecloud.dispatch"
RECIPIENT = PACKAGE + ".qa"
SOURCE = PACKAGE + ".qasource"


class Phone:
    def __init__(self, dump):
        parser = argparse.ArgumentParser()
        parser.add_argument("--serial", required=True)
        parser.add_argument("--confirm-disposable-emulator", action="store_true", required=True)
        args = parser.parse_args()
        if not re.fullmatch(r"emulator-[0-9]+", args.serial):
            parser.error("Disposable emulator required")
        self.serial, self.dump, self.shots = args.serial, "/sdcard/" + dump, os.environ.get("DISPATCH_SHOTS")
        if self.shell("getprop", "ro.kernel.qemu").strip() != "1" or "dispatch_qa" not in self.adb("emu", "avd", "name").splitlines():
            raise RuntimeError("Wrong disposable AVD")

    def adb(self, *argv, binary=False):
        out = subprocess.run(["adb", "-s", self.serial, *argv], check=True, capture_output=True, timeout=45).stdout
        return out if binary else out.decode()

    def shell(self, *argv):
        return self.adb("shell", *argv)

    def nodes(self):
        return screen(self.shell, self.dump)

    def shot(self, name):
        if self.shots:
            time.sleep(0.7)
            with open(os.path.join(self.shots, name + ".png"), "wb") as f:
                f.write(self.adb("exec-out", "screencap", "-p", binary=True))

    @staticmethod
    def has(node, text, part):
        values = (node.get("text") or "", node.get("content-desc") or "")
        return any(text in v for v in values) if part else text in values

    def find(self, text, part=False, package=PACKAGE, nth=0, scroll=True, tries=14):
        for attempt in range(tries):
            found = [n for n in self.nodes() if self.has(n, text, part) and (package is None or re.fullmatch(package, n.get("package") or ""))]
            if len(found) > nth:
                return found[nth]
            if scroll and attempt >= 2:
                low, high = ("1400", "700") if attempt < tries // 2 + 1 else ("700", "1400")
                self.shell("input", "swipe", "540", low, "540", high, "300")
            time.sleep(0.4)
        raise AssertionError("Expected: " + text)

    def absent(self, text, part=False):
        assert not any(self.has(n, text, part) for n in self.nodes()), "Unexpected: " + text

    def tap(self, text, **how):
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", self.find(text, **how).get("bounds", "")))
        assert x1 < x2 and y1 < y2
        self.shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
        time.sleep(0.8)

    def write(self, field, text):
        """Types into a field. Without a name the field already has the cursor."""
        if field:
            self.tap(field)
        self.shell("input", "text", text.replace(" ", "%s"))
        time.sleep(0.8)
        # Close the keyboard like a person would, because it covers the buttons below. Back closes nothing else while it is open.
        if "mInputShown=true" in self.shell("dumpsys", "input_method"):
            self.back()

    def back(self):
        self.shell("input", "keyevent", "4")
        time.sleep(0.8)

    def start(self, *argv):
        out = self.shell("am", "start", "-W", *argv)
        assert "Status: ok" in out, "Not started: " + " ".join(argv)
        time.sleep(1)

    def home(self):
        """The home screen from the launcher, with the setup skipped if it is due."""
        self.shell("am", "force-stop", PACKAGE)
        self.start("-n", PACKAGE + "/.MainActivity", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER")
        if any(self.has(n, "Show me how", False) for n in self.nodes()):
            self.tap("Skip")
        self.find("Your choices", scroll=False)

    def link(self, url):
        self.shell("am", "force-stop", PACKAGE)
        self.start("-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", url)
        time.sleep(1)
        self.no_tips()

    def no_tips(self):
        if any(self.has(n, "No tips", False) for n in self.nodes()):
            self.tap("No tips")

    def forget_all(self):
        assert "Success" in self.shell("pm", "clear", PACKAGE)

    def front(self):
        for node in self.nodes():
            found = re.match(r"(.+), app (\d+) of (\d+)", node.get("content-desc") or "")
            if node.get("package") == PACKAGE and found:
                return found.group(1), node.get("content-desc")
        raise AssertionError("No front card")

    def finish(self):
        for package in (PACKAGE, RECIPIENT, SOURCE):
            self.shell("am", "force-stop", package)
        self.shell("rm", "-f", self.dump)

    def run(self, steps):
        try:
            steps()
        except Exception:
            self.shot("failure-" + os.path.basename(self.dump).split(".")[0])
            report(self.shell)
            raise
        finally:
            self.finish()
