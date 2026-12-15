"""Disposable emulator-only smoke test. No real URLs or accounts."""
import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.goreecloud.dispatch"
ACTIVITY = PACKAGE + "/.MainActivity"

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--serial", required=True)
    parser.add_argument("--confirm-disposable-emulator", action="store_true", required=True)
    args = parser.parse_args()
    if not re.fullmatch(r"emulator-[0-9]+", args.serial):
        parser.error("An explicitly selected disposable emulator is required")

    def adb(*argv):
        return subprocess.run(["adb", "-s", args.serial, *argv], check=True,
                              text=True, capture_output=True, timeout=45).stdout

    def shell(*argv):
        return adb("shell", *argv)

    if shell("getprop", "ro.kernel.qemu").strip() != "1":
        raise RuntimeError("Target is not an emulator")

    def launch(action, *args):
        shell("am", "force-stop", PACKAGE)
        out = shell("am", "start", "-W", "-n", ACTIVITY, "-a", action, *args)
        if "Status: ok" not in out:
            raise RuntimeError("Dispatch did not launch successfully")

    def snapshot():
        shell("uiautomator", "dump", "/sdcard/dispatch-smoke.xml")
        return ET.fromstring(shell("cat", "/sdcard/dispatch-smoke.xml"))

    def find(text, attempts=12):
        for attempt in range(attempts):
            root = snapshot()
            for node in root.iter("node"):
                if node.get("package") == PACKAGE and text in (node.get("text", ""), node.get("content-desc", "")):
                    return node
            if 3 <= attempt <= 6:
                shell("input", "swipe", "540", "1450", "540", "750", "350")
            elif 7 <= attempt <= 10:
                shell("input", "swipe", "540", "750", "540", "1450", "350")
            time.sleep(0.7)
        raise AssertionError("Expected visible control: " + text)

    def tap(text):
        node = find(text)
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if not bounds:
            raise AssertionError("Missing control bounds")
        x1, y1, x2, y2 = map(int, bounds.groups())
        if x1 >= x2 or y1 >= y2:
            raise AssertionError("Empty control bounds")
        shell("input", "tap", str((x1+x2)//2), str((y1+y2)//2))

    try:
        launch("android.intent.action.MAIN")
        find("Dispatch")
        find("Find compatible apps")
        print("PASS launcher entry")
        launch("android.intent.action.VIEW", "-d", "https://example.com/article?utm_source=synthetic")
        find("Dispatch Lens")
        find("Optional cleanup: utm_source")
        tap("Cleaned")
        find("Destination: example.com · Cleaned link")
        tap("Original")
        find("Destination: example.com · Original link")
        print("PASS VIEW intake and original/cleaned selection")
        launch("android.intent.action.VIEW", "-d", "https://example.com/article?token=synthetic")
        find("No recognized removable tracking fields. Original retained.")
        print("PASS unknown query preservation")
        launch("android.intent.action.SEND", "-t", "text/plain", "--es", "android.intent.extra.TEXT", "https://example.com/article")
        find("Dispatch Lens")
        find("No query parameters.")
        print("PASS text share intake")
        launch("android.intent.action.VIEW", "-d", "file:///synthetic")
        find("Enter one supported HTTP or HTTPS link.")
        print("PASS unsupported URI rejection")
    finally:
        shell("am", "force-stop", PACKAGE)
        shell("rm", "-f", "/sdcard/dispatch-smoke.xml")

if __name__ == "__main__":
    main()
