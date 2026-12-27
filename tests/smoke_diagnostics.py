"""Failure evidence for the disposable emulator suites. Synthetic content only."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

DUMP = "/sdcard/dispatch-diagnostics.xml"
FOCUS = re.compile(r"mCurrentFocus|mFocusedApp|topResumedActivity|mResumedActivity")
NOT_RESPONDING = re.compile(r"am_anr|am_crash|am_kill|am_proc_died")


def report(shell):
    """Print what is on screen. Call this before cleanup stops the packages.

    Every package is listed: a system dialog or an unexpected application in
    front looks the same as an empty screen when only Dispatch is reported.
    Collecting evidence must never hide the original failure.
    """
    def attempt(label, action):
        try:
            print(label, action(), flush=True)
        except Exception as problem:  # noqa: BLE001 - evidence is best effort
            print(label, "unavailable:", type(problem).__name__, flush=True)

    def focus():
        lines = shell("dumpsys", "window").splitlines() + shell("dumpsys", "activity", "activities").splitlines()
        return sorted({line.strip() for line in lines if FOCUS.search(line)})[:12]

    def controls():
        shell("rm", "-f", DUMP)
        shell("uiautomator", "dump", DUMP)
        nodes = ET.fromstring(shell("cat", DUMP)).iter("node")
        return [(n.get("package"), n.get("text"), n.get("content-desc"))
                for n in nodes if n.get("text") or n.get("content-desc")][:60]

    def process_events():
        lines = shell("logcat", "-b", "events", "-d", "-t", "4000").splitlines()
        return [line for line in lines if NOT_RESPONDING.search(line)][-20:]

    attempt("Diagnostics focus:", focus)
    attempt("Diagnostics controls:", controls)
    attempt("Diagnostics process events:", process_events)
    attempt("Diagnostics cleanup:", lambda: shell("rm", "-f", DUMP) or "done")


def screen(shell, path):
    """Read the controls on screen. The emulator sometimes writes no file while something moves, so ask again."""
    for attempt in range(4):
        shell("rm", "-f", path)
        try:
            shell("uiautomator", "dump", path)
            return list(ET.fromstring(shell("cat", path)).iter("node"))
        except (subprocess.CalledProcessError, ET.ParseError):
            if attempt == 3:
                raise
            time.sleep(0.5)
