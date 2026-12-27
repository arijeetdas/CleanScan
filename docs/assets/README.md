# Visual Assets & Capture Guide

During early milestones (M0–M4), crisp vector preview SVGs are committed here so `README.md` renders cleanly with zero broken links. In M5, replace preview graphics with real device/emulator screenshots and an Airplane Mode demo GIF using the commands below.

## Capturing Real Screenshots (Phone + Tablet)

```powershell
# Portrait phone screenshot
adb exec-out screencap -p > docs/assets/screenshots/welcome_mobile.png

# Tablet landscape screenshot (1280x800+)
adb exec-out screencap -p > docs/assets/screenshots/pdf_studio_tablet.png
```

## Recording Airplane Mode Demo GIF

```powershell
# 1. Record on device / emulator in Airplane Mode
adb shell screenrecord --time-limit 20 /sdcard/cleanscan_demo.mp4
adb pull /sdcard/cleanscan_demo.mp4 docs/assets/cleanscan_demo.mp4

# 2. Convert to optimized 320px-wide GIF via ffmpeg
ffmpeg -i docs/assets/cleanscan_demo.mp4 -vf "fps=12,scale=320:-1:flags=lanczos,split[s0][s1];[s0]palettegen[p];[s1][p]paletteuse" -loop 0 docs/assets/demo.gif
```
