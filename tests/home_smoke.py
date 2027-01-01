"""Disposable emulator: the home screen, rules, settings, profiles, file picking and tips. Synthetic content only."""
import tempfile
import time
from pathlib import Path

from phone import PACKAGE, RECIPIENT, Phone

HOST = "recipes.example.org"
LINK = "https://recipes.example.org/autumn/pumpkin-soup"
FIRST = "Dispatch QA web recipient"
SECOND = "Dispatch QA second"
FIXTURE = "dispatch-qa-fixture.txt"

p = Phone("dispatch-home-smoke.xml")


def rule(site, page, app):
    p.tap("New rule")
    p.tap("Site: a site")
    time.sleep(1)
    p.write("", site)
    p.tap("Done")
    if page:
        p.tap("Start of the page: anything")
        time.sleep(1)
        p.write("", page)
        p.tap("Done")
    p.tap("App: an app")
    p.tap(app)


def switch(old, new):
    p.tap("Profile: " + old)
    p.tap(new)
    p.find("Profile: " + new, scroll=False)


def tips():
    p.forget_all()
    p.start("-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", LINK)
    p.find("The front card opens your link", scroll=False)
    p.shot("tip-1")
    p.absent("Open in ", part=True)
    p.tap("Next")
    p.find("Put an app first", scroll=False)
    p.shot("tip-2")
    p.tap("Next")
    p.find("Curious what is in a link?", scroll=False)
    p.shot("tip-3")
    p.tap("Done")
    p.find("Open in ", part=True, scroll=False)
    p.shell("am", "force-stop", PACKAGE)
    p.start("-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", LINK)
    time.sleep(2)
    p.absent("The front card opens your link")
    print("PASS three tips at the real controls, once")


def choices():
    p.forget_all()
    p.home()
    p.find("Nothing here for Personal")
    p.shot("home-empty")
    p.write("Web link", "ftp://example.org")
    p.tap("Show apps")
    p.find("That is not a web link.")
    p.home()
    p.write("Web link", "https://recipes.example.org/autumn/pumpkin-soup?token=synthetic")
    p.tap("Show apps")
    time.sleep(2)
    p.no_tips()
    p.find(HOST)
    p.absent("tracking tag", part=True)
    p.tap("Look inside this link")
    p.find("token = synthetic")
    p.absent("Without tags")
    p.tap("Use this link")
    print("PASS a typed link opens the sheet; an unknown part of a link is kept")
    p.tap("see all", part=True)
    p.tap(FIRST)
    p.tap("Put " + FIRST + " first for this site")
    p.home()
    p.find(HOST)
    p.find(FIRST + " first, until you change it")
    p.tap(HOST)
    p.find("For how long")
    p.shot("choice")
    p.tap("One hour")
    p.tap("Save")
    p.find(FIRST + " first, ", part=True)
    p.absent(FIRST + " first, until you change it")
    p.tap(HOST)
    p.tap("Pick another app")
    p.tap(SECOND)
    p.tap("Until I change it")
    p.tap("Save")
    p.find(SECOND + " first, until you change it")
    p.link(LINK)
    assert p.front()[0] == SECOND and "First for this site" in p.front()[1], "The changed choice does not count"
    print("PASS a choice is listed, changed and used")

    p.home()
    rule(HOST, "/autumn", FIRST)
    p.find("/autumn/page")
    p.find(FIRST + " first")
    p.find("/other/page")
    p.find("Not changed")
    p.shot("rule")
    p.tap("Save rule")
    p.find(HOST + "/autumn")
    p.find(FIRST + " first, by your rule")
    p.shot("home")
    p.link(LINK)
    name, said = p.front()
    assert name == FIRST and "First, by your rule" in said, "The rule does not come before the choice: " + said
    p.link("https://recipes.example.org/winter")
    assert p.front()[0] == SECOND, "The rule reaches too far"
    p.home()
    rule(HOST, "/autumn", SECOND)
    p.find("Rules disagree")
    p.tap("Save rule")
    p.find("Another rule says something else", nth=1)
    p.link(LINK)
    p.find("Two of your rules disagree here, so nothing was put first.")
    p.home()
    p.tap("Another rule says something else")
    p.find("A rule in Personal")
    p.tap("Delete this rule")
    p.find("Only this rule goes. Your other choices stay.")
    p.tap("Delete it")
    p.absent("Another rule says something else")
    p.find("by your rule", part=True)
    print("PASS rules: what they would do, their reach, disagreement and deletion")


def profiles():
    p.home()
    p.tap("Profile: Personal")
    p.shot("profile-menu")
    p.back()
    switch("Personal", "Family")
    p.find("Nothing here for Family")
    p.link(LINK)
    assert "First" not in p.front()[1], "Another profile's choice was used"
    p.home()
    p.find("Profile: Family", scroll=False)
    switch("Family", "Development")
    switch("Development", "Learning")
    switch("Learning", "Personal")
    p.find(HOST)
    p.link(LINK)
    p.tap("Open in ", part=True)
    p.find("PASS synthetic web handoff", package=RECIPIENT, scroll=False)
    print("PASS four profiles, kept apart and after a restart, and the handoff")


def secured(activity):
    """Whether Android refuses captures of the newest window of this screen, right now."""
    for window in p.shell("dumpsys", "window", "windows").split("Window #"):
        if activity in window.split("\n")[0]:
            return "SECURE" in window
    raise AssertionError("No window of " + activity)


def front():
    """Back to the running home screen, without a restart."""
    p.start("-n", PACKAGE + "/.MainActivity", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER")


def arrive():
    p.start("-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", LINK)
    p.find(HOST, scroll=False)


def settings():
    p.home()
    p.tap("Settings")
    p.find("Links come to Dispatch")
    p.shot("settings")
    p.tap("Profiles")
    p.find("1 choice, 1 rule")
    p.shot("profiles")
    p.tap("Family")
    p.tap("Clear everything in Family")
    p.tap("Clear it")
    p.find("1 choice, 1 rule")
    p.tap("Personal")
    p.back()
    p.tap("Appearance")
    p.tap("Always dark")
    p.shot("appearance-dark")
    p.back()
    p.find("Always dark")
    p.shot("settings-dark")
    p.tap("Choices")
    p.shot("home-dark")
    p.tap(HOST)
    p.shot("choice-dark")
    p.back()
    p.tap("Settings")
    p.tap("Appearance")
    p.tap("Same as the phone")
    p.back()
    p.tap("Screenshots")
    p.shot("screenshots")
    p.tap("Block")
    assert secured("MainActivity"), "Blocking did not reach the window"
    arrive()
    assert secured("OpenActivity"), "An arriving link is not protected while captures are blocked"
    p.back()
    front()
    p.tap("Allow until I leave Dispatch")
    assert not secured("MainActivity"), "Allowing did not reach the window"
    # Another screen of Dispatch is not leaving Dispatch.
    p.back()
    p.tap("About Dispatch")
    p.tap("Source code")
    p.find("github.com")
    assert not secured("OpenActivity"), "The permission ended inside the app"
    p.back()
    p.find("Development preview")
    assert not secured("MainActivity"), "The permission ended after another screen of the app"
    running = p.shell("pidof", PACKAGE).strip()
    p.shell("input", "keyevent", "3")
    time.sleep(1.5)
    front()
    assert running and p.shell("pidof", PACKAGE).strip() == running, "Not the same run of the app"
    assert secured("MainActivity"), "Leaving did not protect the window again"
    arrive()
    assert secured("OpenActivity"), "An arriving link is not protected after leaving"
    p.back()
    assert "Block" == (p.shell("run-as", PACKAGE, "cat", "shared_prefs/goree_screenshots.xml").split('name="app">')[1].split("<")[0]), "The temporary choice stayed"
    p.home()
    p.tap("Settings")
    p.find("Blocked")
    p.tap("Screenshots")
    p.tap("Always allow")
    p.back()
    print("PASS appearance, and screenshots blocked, for once and always")

    p.tap("AI")
    p.find("Dispatch does not use AI")
    p.shot("ai")
    p.back()
    p.tap("Report a bug")
    p.tap("Report a security problem")
    p.find("/GoreeCloud/support/security/advisories/new")
    p.back()
    p.write("What went wrong", "Synthetic problem")
    p.write("What happened", "Synthetic words")
    p.shot("report")
    p.tap("Read it before sharing")
    p.find("Synthetic problem", part=True)
    p.find("Version: 0.", part=True)
    p.shot("report-read")
    p.tap("Change it")
    p.tap("Discard")
    p.tap("About Dispatch")
    p.find("Development preview")
    p.shot("about")
    p.tap("Source code")
    p.find("github.com")
    p.back()
    p.back()
    p.tap("Setup guide and tips")
    p.find("Step 1 of 4")
    p.tap("Skip")
    p.start("-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", LINK)
    p.find("The front card opens your link", scroll=False)
    print("PASS settings pages, report, own links in the own sheet, and guide and tips again")


def files():
    remote = "/sdcard/Download/" + FIXTURE
    picker = r".*\.documentsui"
    app = "Dispatch QA recipient"
    p.forget_all()
    p.shell("mkdir", "-p", "/sdcard/Download")
    try:
        with tempfile.TemporaryDirectory() as local:
            path = Path(local) / FIXTURE
            path.write_bytes(b"dispatch synthetic fixture\n")
            p.adb("push", str(path), remote)
        p.shell("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + remote)
        p.home()
        p.tap("Open a file")
        # Android's own file picker may start with Recent or Downloads.
        try:
            p.tap(FIXTURE, package=picker, tries=3, scroll=False)
        except AssertionError:
            p.tap("Show roots", package=picker, scroll=False)
            p.tap("Downloads", package=picker, scroll=False)
            p.tap(FIXTURE, package=picker)
        p.find("Text file")
        if any(p.has(n, "see all", True) for n in p.nodes()):
            p.tap("see all", part=True)
            p.tap(app)
        p.tap("Put " + app + " first for text files")
        p.tap("Open in " + app)
        p.find("PASS: selected content read; no write or persistent grant", package=RECIPIENT, scroll=False)
        p.home()
        p.find("Plain text")
        p.find(app + " first, until you change it")
        p.shot("home-file")
        p.tap("Plain text")
        p.tap("Forget this choice")
        p.find("Nothing here for Personal")
        print("PASS a picked file is read by the chosen app only, and its choice is listed and forgotten")
    finally:
        p.shell("rm", "-f", remote)


def large_text():
    p.forget_all()
    p.shell("settings", "put", "system", "font_scale", "1.8")
    try:
        p.home()
        p.shot("home-large-text")
        p.tap("New rule")
        p.shot("rule-large-text")
        p.back()
        p.tap("Settings")
        p.shot("settings-large-text")
        p.tap("About Dispatch")
        p.back()
        p.start("-n", PACKAGE + "/.OpenActivity", "-a", "android.intent.action.VIEW", "-d", LINK)
        p.find("The front card opens your link", scroll=False)
        p.tap("Next")
        p.shot("tip-2-large-text")
        p.tap("Next")
        p.tap("Done")
        print("PASS home, rule, settings and tips with large text")
    finally:
        p.shell("settings", "put", "system", "font_scale", "1.0")


def everything():
    p.shell("cmd", "uimode", "night", "no")
    for part in (tips, choices, profiles, settings, files, large_text):
        part()


if __name__ == "__main__":
    p.run(everything)
