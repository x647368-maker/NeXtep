# Atomic Workbench Original Lab 0.1

Independent public-API Android project; no legacy engine dependency, OEM private API,
Xposed scope, Root, system setting changes, or third-party task mutation.
The first experiment is a real self-owned task in an independent task affinity.
The system, not this app, controls window placement; optional ColorOS floating-window
operation is performed by the user through its existing system UI. This is a
baseline, NOT an app-controlled embedded-window engine or five-window proof.

Use the launcher to open the test task. Record fullscreen, then use the system
floating window action if actually available. Tap count, take two CPU/thread
samples >= 1 second apart, return to fullscreen, verify count and task/session
identity, then finish this test task. Share the record before exit if needed.
Thermal status is Android severity, not Celsius. CPU and threads are this
process only, not whole-device power. No polling or worker threads.
The debug APK uses an independent experimental package/signature; it does not
replace the production app. No installation on a personal device without consent.
CI instrumentation tests separate own tasks, injected touch and explicit exit on
an emulator; it cannot establish ColorOS native window support or power.

No product UI migration until a real app-controlled backend passes admission.

## 0.2: bounded public own-task controller

New side-by-side lab package io.atomicworkbench.original.lab.v02 avoids overwriting the installed 0.1 debug package with a different CI certificate. No production package/signature change. Uses public ActivityOptions.setLaunchBounds as a request only; compare actual WindowMetrics and multi-window mode, never assume grant. Own-task lookup checks exact base component, base Intent and (when specified) task ID; AppTask.moveToFront changes foreground ordering only, not geometry or simultaneous visibility. Normal REORDER_TASKS permission, no injection, no third-party task manipulation. Fixture handles screen size/orientation/layout changes itself; does not assert third-party Activity continuity. CI runs the new real touch, task round-trip and actual exit test; previous test retained. On PMS110 use new-bounds button, snapshot, touch, return-to-host, resume existing, check count and instance; if request is ignored, report no-go for public programmatic launch geometry. Do not force settings or retry. No evidence of autonomous five-window backend.
