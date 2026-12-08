# Internal physical compatibility checklist

Internal build only; no APK release claim. Use a built-in scene (no personal images) with the shared clock renderer. The device owner decides whether to install the debug build. Restore your previous wallpaper through Android settings afterwards if desired.

Record model/OS build, firmware, app commit and APK SHA-256. Check:
- Android picker opens and lists supported destinations.
- Home / lock behavior separately; native clock present, hidden via supported settings, or overlapping.
- Clock updates at next minute and after screen wake; verify system 12/24 hour setting and timezone changes.
- Cancel picker; previous wallpaper remains unchanged.
- Verify authentication, notifications and emergency shortcuts remain system-managed.
- Reboot; verify after first unlock.
- Observe visible and hidden rendering, battery and memory; matched static-wallpaper baseline and measured PSS are still required.
- Record screenshots voluntarily; do not capture personal notifications or private images.

Do not claim compatibility or performance until actual observations are recorded. The fixed sample scene has no draft mutation or AI; full revision handling must be validated independently.
