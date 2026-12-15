"""Open the studio sheet and screenshot named tabs at 393 x 852 dp."""
import re
import subprocess
import sys
import time

ADB = "/tmp/android-sdk/platform-tools/adb"
OUT = "/workspace/chats/e9ee122671db3b1c011c85e1/ink-native/proof/match/after"


def sh(*args):
    return subprocess.run([ADB, *args], check=False, capture_output=True).stdout


def tap(x, y):
    sh("shell", "input", "tap", str(x), str(y))


def swipe():
    sh("shell", "input", "swipe", "920", "777", "220", "777", "260")
    time.sleep(0.5)


def tab_center(label):
    for _ in range(12):
        sh("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = sh("shell", "cat", "/sdcard/ui.xml").decode("utf-8", "ignore")
        for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
            text, x1, y1, x2, y2 = m.groups()
            if text == label and 700 <= int(y1) <= 860:
                return (int(x1) + int(x2)) // 2, (int(y1) + int(y2)) // 2
        swipe()
    return None


def main(labels):
    import os
    if os.environ.get("NO_RESTART") != "1":
        sh("shell", "am", "force-stop", "com.aistudio.inkstudio.mlabkx")
        sh("shell", "am", "start", "-n", "com.aistudio.inkstudio.mlabkx/com.example.inkstudio.MainActivity")
        time.sleep(4.0)
    tap(724, 219)  # open the sheet
    time.sleep(1.6)
    for label in labels:
        center = tab_center(label)
        if center is None:
            print("MISSING", label)
            continue
        tap(*center)
        time.sleep(1.3)
        name = label.lower().replace("-", "")
        path = f"{OUT}/{name}-dark.png"
        with open(path, "wb") as fh:
            fh.write(sh("exec-out", "screencap", "-p"))
        print("SAVED", path)


if __name__ == "__main__":
    main(sys.argv[1:])
