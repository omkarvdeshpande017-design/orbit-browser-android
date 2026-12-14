"""Drive the real Android UI through adb, using only a disposable emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "io.github.omkarvdeshpande017.orbit"

def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=35)

def snapshot(name):
    Path("shots", name+".png").write_bytes(adb("exec-out", "screencap", "-p"))

def locate(label, wait=22):
    end = time.monotonic()+wait
    labels = []
    while time.monotonic()<end:
        time.sleep(.48)
        adb("shell","uiautomator","dump","/sdcard/orbit.xml")
        try:
            tree = ET.fromstring(adb("exec-out","cat","/sdcard/orbit.xml"))
        except ET.ParseError:
            continue
        labels = []
        for node in tree.iter("node"):
            a = node.attrib
            labels.extend([a["text"],a["content-desc"]])
            if label in (a["content-desc"],a["text"]) or (label.endswith("*") and a["text"].startswith(label[:-1])):
                x,y,r,b = map(int,re.findall(r"\d+",a["bounds"]))
                print("PASS",label, flush=True)
                return str((x+r)//2),str((y+b)//2)
    raise RuntimeError(f"Missing {label} in {[s for s in labels if s][:45]}")

def tap(label):
    adb("shell","input","tap",*locate(label))

def launch():
    print(adb("shell","am","start","-W","-n",PKG+"/.MainActivity").decode(),flush=True)
    locate("Customize")
    locate("Orbit")

try:
    launch()
    snapshot("home")
    tap("New tab")
    locate("2")
    tap("Tabs")
    tap("Close tab")
    locate("1")
    tap("Customize")
    tap("Theme*")
    tap("Midnight")
    locate("Orbit")
    snapshot("midnight")
    tap("Address")
    adb("shell","input","text","example.com")
    adb("shell","input","keyevent","66")
    locate("Example Domain",55)
    snapshot("page")
    tap("Bookmark")
    locate("Remove bookmark")
    tap("New tab")
    tap("Menu")
    tap("History")
    locate("Example Domain*")
    adb("shell","input","keyevent","4")
    adb("shell","am","force-stop",PKG)
    launch()
    tap("Menu")
    tap("Bookmarks")
    tap("Example Domain*")
    locate("Example Domain",45)
    print("PASS saved bookmark opens after a fresh start",flush=True)
except Exception:
    snapshot("failure")
    print(adb("logcat","-b","crash","-d").decode(errors="replace"), flush=True)
    logs = adb("logcat","-d","ActivityTaskManager:I","AndroidRuntime:E","chromium:E","*:S").decode(errors="replace")
    print("\n".join(s for s in logs.splitlines() if PKG in s or "AndroidRuntime" in s)[-4000:], flush=True)
    raise
