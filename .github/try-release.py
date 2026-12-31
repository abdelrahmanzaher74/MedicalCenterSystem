"""Installs the small release build on the emulator and uses it like a person would.

The other phone test runs the debug build. Only this one can notice when shrinking the app removed something that it needs.
It also takes the real screenshots.

Usage: python3 .github/try-release.py <address of the site that the app uses>
"""
import datetime
import glob
import os
import re
import secrets
import subprocess
import sys
import time
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET

SITE = sys.argv[1]

APP = "io.github.abdelrahmanzaher74.medicalcenter"
SCREENS = "release-screens"


def adb(*args, check=True):
    done = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=120)
    if check and done.returncode:
        raise SystemExit(f"adb {' '.join(args[:3])} failed: {done.stdout}{done.stderr}")
    return done.stdout


def nodes():
    adb("shell", "rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml", check=False)  # never read an older screen
    text = adb("exec-out", "cat", "/sdcard/ui.xml", check=False)
    try:
        return [n.attrib for n in ET.fromstring(text).iter("node")]
    except ET.ParseError:
        return []  # the screen was still moving


def words(node):
    return f"{node['text']} {node['content-desc']}".strip()


def picture(name):
    os.makedirs(SCREENS, exist_ok=True)
    time.sleep(1)
    with open(f"{SCREENS}/{name}.png", "wb") as file:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=file, timeout=60)


def wait(text, seconds=90, which=0):
    end = time.time() + seconds
    seen = []
    while time.time() < end:
        seen = nodes()
        found = [node for node in seen if re.search(text, words(node))]
        if found:
            print("saw:", repr(words(found[min(which, len(found) - 1)])), flush=True)
            return found[min(which, len(found) - 1)]
        time.sleep(1)
    picture("failed")
    raise SystemExit(f"never saw {text!r}. On the screen: {[words(n) for n in seen if words(n)]}")


def tap(text, which=0):
    node = wait(text, which=which)
    left, top, right, bottom = map(int, re.findall(r"\d+", node["bounds"]))
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
    time.sleep(1)
    return words(node)


def write(text):
    """Types in the field that has the cursor, then presses Enter to go to the next one."""
    if text:
        adb("shell", "input", "text", text.replace(" ", "%s"))
    adb("shell", "input", "keyevent", "KEYCODE_ENTER")
    time.sleep(1)


def reception(day):
    """What reception reads about that day on the website."""
    browser = urllib.request.build_opener(urllib.request.HTTPCookieProcessor())
    form = urllib.parse.urlencode({"username": "demo-reception", "password": "Demo123"}).encode()
    browser.open(urllib.request.Request(f"{SITE}/login", form, {"Origin": SITE}), timeout=120).close()
    with browser.open(f"{SITE}/appointments?day={day}", timeout=120) as page:
        return page.read().decode()


adb("uninstall", APP, check=False)
adb("install", glob.glob("android/app/build/outputs/apk/release/*.apk")[0])
adb("shell", "settings", "put", "secure", "autofill_service", "null")  # its questions would cover the app
start = ("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
adb(*start)
wait("Look around as")
picture("1-sign-in")
tap("bills and prescriptions")
wait("Coming up")
picture("2-appointments")
tap("^Bills$")
wait("My bills")
picture("2-bills")
tap("^Visits$")
wait("Coming up")
tap("Book a visit")
wait("Dr. Sara Adel")
picture("3-doctors")
tap("Dr. Sara Adel")
wait("You pay 500 EGP")
picture("4-times")

# The sign-in is still there after the app was closed
adb("shell", "am", "force-stop", APP)
adb(*start)
wait("Coming up")
tap("^Account$")
tap("Sign out")

# A new patient books, reception reads it on the website, and the patient cancels
name = f"Phone Visitor {secrets.randbelow(10**6)}"
tap("New patient")
tap("Full name")
write(name)
write("")  # the phone number is optional
write(f"phone-{secrets.token_hex(5)}")
write(secrets.token_hex(8))
wait("You have no appointments yet")
tap("Book a visit")
tap("Dr. Sara Adel")
chosen = tap(r"^\w{3}\n\d+ \w{3}$", which=2)
tap(r"^\d+:\d\d [AP]M$", which=3)
tap("^Book$")
wait("^Cancel visit$")
picture("5-booked")
days = (datetime.date.today() + datetime.timedelta(days=n) for n in range(-1, 62))
day = next(d for d in days if f"{d:%a}\n{d.day} {d:%b}" == chosen)
if name not in reception(day):
    raise SystemExit(f"{name} booked on {day}, and the website does not show it")
print("the website shows the visit on", day, flush=True)
tap("^Cancel visit$")
wait("Cancel this visit")
tap("^Cancel visit$")
wait("Nothing is booked")
tap("^Account$")
tap("Sign out")

tap("visits and operations")
wait("^Today$")
picture("6-schedule")
tap("^Operations$")
wait("My operations")
wait("^Planned$")
picture("7-operations")
crash = adb("logcat", "-d", "-b", "crash")
if APP in crash:
    raise SystemExit(crash)
print("The release build works")
