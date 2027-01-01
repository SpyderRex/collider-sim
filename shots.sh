#!/bin/bash
mkdir -p shots
A=com.spyderrex.collider/.MainActivity
adb shell wm size 1080x1920; adb shell wm density 400
adb install -r app/build/outputs/apk/release/*.apk
shot() { adb exec-out screencap -p > shots/$1.png; }
d() { adb shell am start -n $A --activity-single-top --es do "$1" >/dev/null; sleep ${2:-4}; }
adb shell am start -n $A; sleep 20; adb shell cmd statusbar collapse
d a 8; shot 01_start
d in 5; shot 02_closer; sleep 5; shot 03_still
adb shell input swipe 205 890 290 840 2500; sleep 3; shot 04_stick; sleep 5; shot 05_still
d slide 4; shot 06_slid
d out 4; shot 07_farther
d v 6; d in 4; d slide 4; shot 08_other
adb shell input tap 1780 1000; sleep 4; shot 09_reset
d b 10; shot 10_b
adb logcat -d | grep -E "FATAL|at com.spyder" | tail > shots/log.txt
