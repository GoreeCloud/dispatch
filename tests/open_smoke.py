"""Disposable emulator: the sheet for an arriving link. Synthetic links and apps only."""
import argparse
import os
import re
import subprocess
import time

from smoke_diagnostics import report, screen

PACKAGE = "com.goreecloud.dispatch"
RECIPIENT = PACKAGE + ".qa"
CLEAN = "https://recipes.example.org/autumn/pumpkin-soup"
TAGGED = CLEAN + "?utm_source=newsletter\\&utm_campaign=fall"
FIRST, SECOND = "Dispatch QA web recipient", "Dispatch QA second"
DUMP = "/sdcard/dispatch-open-smoke.xml"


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
            with open(os.path.join(shots, name + ".png"), "wb") as f:
                f.write(adb("exec-out", "screencap", "-p", binary=True))

    def start(url):
        shell("am", "force-stop", PACKAGE)
        out = shell("am", "start", "-W", "-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", url)
        if "Status: ok" not in out:
            raise AssertionError("The sheet did not open")
        time.sleep(1.2)

    def nodes():
        return screen(shell, DUMP)

    def bars(where):
        # What Dispatch asks Android for. The test phone does not always draw its buttons that way.
        for part in shell("dumpsys", "window", "windows").split("Window #"):
            if "OpenActivity" in part.split("\n")[0]:
                print("Bars on the", where + ":", sorted(set(re.findall(r"LIGHT_\w+_BARS", part))) or "light symbols", flush=True)

    def match(node, text, package):
        return node.get("package") == package and any(text in (node.get(k) or "") for k in ("text", "content-desc"))

    def find(text, package=PACKAGE, scroll=True):
        for attempt in range(12):
            for node in nodes():
                if match(node, text, package):
                    return node
            if scroll and attempt in (2, 3, 4):
                shell("input", "swipe", "300", "1600", "300", "900", "300")
            time.sleep(0.4)
        raise AssertionError("Expected: " + text)

    def absent(text):
        if any(match(n, text, PACKAGE) for n in nodes()):
            raise AssertionError("Unexpected: " + text)

    def tap(text):
        b = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", find(text).get("bounds", ""))
        x1, y1, x2, y2 = map(int, b.groups())
        assert x1 < x2 and y1 < y2
        shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
        time.sleep(0.6)

    def front():
        for node in nodes():
            found = re.fullmatch(r"(.+), app (\d+) of (\d+)\. .+", node.get("content-desc") or "")
            if node.get("package") == PACKAGE and found:
                return found.group(1), int(found.group(3))
        raise AssertionError("No front card")

    def swipe(left):
        shell("input", "swipe", "760" if left else "320", "1150", "320" if left else "760", "1150", "180")
        time.sleep(0.9)

    def choose(name):
        for _ in range(8):
            if front()[0] == name:
                return
            swipe(True)
        raise AssertionError("Swiping never reached " + name)

    try:
        shell("cmd", "uimode", "night", "no")
        shell("setprop", "log.tag.DispatchHand", "DEBUG")
        start(CLEAN)
        tap("No tips")
        # The first touch after a cold start, when the phone is busiest.
        for turn in range(8):
            start(CLEAN)
            before = front()[0]
            shell("logcat", "-c")
            swipe(True)
            if front()[0] == before:
                print(shell("logcat", "-d", "-s", "DispatchHand:D", "InputDispatcher:*", "Choreographer:*")[-6000:], flush=True)
                raise AssertionError("Swipe %d after a cold start was lost" % (turn + 1))
        print("PASS the first swipe after a cold start, eight times")
        start(TAGGED)
        find("recipes.example.org")
        find("2 tracking tags in this link")
        shot("link-light")
        bars("light sheet")
        name, count = front()
        assert count >= 3, "Expected at least three synthetic or system apps, found %d" % count
        seen = [name]
        for _ in range(count - 1):
            swipe(True)
            seen.append(front()[0])
        swipe(True)
        assert front()[0] == seen[0] and len(set(seen)) == count, "The hand does not go round: %s" % seen
        swipe(False)
        assert front()[0] == seen[-1], "Swiping back failed"
        print("PASS hand of cards goes round in both directions")

        tap("Look inside this link")
        find("Inside this link")
        find("utm_source = newsletter")
        shot("inside-original-light")
        tap("Without tags")
        shot("inside-light")
        tap("Use this link")
        find("Opens without tracking tags")
        tap("Keep them")
        find("2 tracking tags in this link")
        tap("Remove them")
        find("Opens without tracking tags")
        start("https://recipes.example.org/autumn?token=synthetic")
        absent("tracking tag")
        shell("am", "force-stop", PACKAGE)
        shell("am", "start", "-W", "-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.SEND", "-t", "text/plain", "--es", "android.intent.extra.TEXT", TAGGED)
        find("2 tracking tags in this link")
        print("PASS a link shared as text, and unknown parts left alone")
        print("PASS the original stays until the tags are removed by choice")

        tap("see all")
        find("Open with")
        shot("apps-light")
        tap(SECOND)
        find("Open in " + SECOND)
        tap("Back to the cards")
        assert front()[0] == SECOND, "The list and the cards disagree"
        choose(FIRST)
        tap("Put " + FIRST + " first for this site")
        start(CLEAN)
        assert front()[0] == FIRST, "The first app was not remembered"
        find("First for this site")
        absent("tracking tag")
        shot("link-first-light")
        print("PASS list, cards and the app that comes first")
        # Nothing opens by itself, however long the sheet stays.
        time.sleep(3)
        find("Open in " + FIRST)
        tap("Open in " + FIRST)
        find("PASS synthetic web handoff", package=RECIPIENT, scroll=False)
        print("PASS opens only after a tap")
        start(CLEAN)
        find("Open in " + FIRST)
        print("PASS the same link asks again after it was opened")
        tap("Put " + FIRST + " first for this site")
        absent("First for this site")
        print("PASS the first place can be taken back")

        start("file:///synthetic")
        find("This is not a web link")
        shot("refused-light")
        start(CLEAN)
        shell("input", "keyevent", "4")
        time.sleep(1)
        absent("recipes.example.org")
        print("PASS refusal and closing with Back")

        shell("cmd", "uimode", "night", "yes")
        start(TAGGED)
        shot("link-dark")
        bars("dark sheet")
        tap("Look inside this link")
        tap("Without tags")
        shot("inside-dark")
        tap("Use this link")
        tap("see all")
        shot("apps-dark")
        shell("cmd", "uimode", "night", "no")
        # Large text on the same small screen: the button must still be reachable.
        shell("settings", "put", "system", "font_scale", "1.8")
        start(TAGGED)
        time.sleep(1)
        shot("link-large-text")
        find("Open in ")
        shot("link-large-text-end")
        print("PASS dark look and large text")
    except Exception:
        shot("failure")
        report(shell)
        raise
    finally:
        shell("settings", "put", "system", "font_scale", "1.0")
        shell("cmd", "uimode", "night", "no")
        for package in (PACKAGE, RECIPIENT):
            shell("am", "force-stop", package)
        shell("rm", "-f", DUMP)


if __name__ == "__main__":
    main()
