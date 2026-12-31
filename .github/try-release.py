"""Installs the small release build on the emulator and uses it like a person would.

The other phone test runs the debug build. Only this one can notice when shrinking the app removed something that it needs.
It also takes the real screenshots.
"""
import glob
import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET

APP = "io.github.abdelrahmanzaher74.medicalcenter"
SCREENS = "release-screens"


def adb(*args, check=True):
    done = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=120)
    if check and done.returncode:
        raise SystemExit(f"adb {' '.join(args[:3])} failed: {done.stdout}{done.stderr}")
    return done.stdout


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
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


def wait(text, seconds=60):
    end = time.time() + seconds
    seen = []
    while time.time() < end:
        seen = nodes()
        for node in seen:
            if text in words(node):
                print("saw:", text, flush=True)
                return node
        time.sleep(1)
    picture("failed")
    raise SystemExit(f"never saw {text!r}. On the screen: {[words(n) for n in seen if words(n)]}")


def tap(text):
    left, top, right, bottom = map(int, re.findall(r"\d+", wait(text)["bounds"]))
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
    time.sleep(1)


adb("uninstall", APP, check=False)
adb("install", glob.glob("android/app/build/outputs/apk/release/*.apk")[0])
start = ("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
adb(*start)
wait("Look around as")
picture("1-sign-in")
tap("book and cancel visits")
wait("Coming up")
picture("2-appointments")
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
tap("Account")
tap("Sign out")
tap("patient files")
wait("My schedule")
picture("5-schedule")
crash = adb("logcat", "-d", "-b", "crash")
if APP in crash:
    raise SystemExit(crash)
print("The release build works")
