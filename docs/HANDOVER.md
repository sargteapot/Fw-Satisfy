# FW Satisfy — development handover

2026-12-15 | 0.1.0-alpha source foundation. Repo sargteapot/Fw-Satisfy (public); preserve original MIT license. Package nz.co.fordwalls.fwsatisfy. Java 17 native Android Views chosen for a small dependency-free game; SDK 35, min 26, Gradle 8.9. No network, accounts, ads, tracking, timers, lives, or payments.

Initial activities in source: Bubble Pop (tap, animation, refill); Colour Sort (tap shape and matching bin, gentle hints); Clean Sweep (touch/drag with interpolation); Zen Ripples (bounded animated rings); locally persisted optional haptics. Provisional vector icon, Falcon Blue-inspired dark palette. Rotation restores the activity but resets the current board. Canvas activities need improved non-touch accessibility. No sound, persistent board, automated game tests, or phone testing yet.

Next: verify CI compilation/lint, test on actual Android device and tablet; improve artwork and animations; add sound with independent toggle and original/local assets; optional progress persistence, Untangle, Sand Garden, Perfect Fit and Shelf Sort. Keep all activities independent and relaxing.

Release: do not distribute debug APKs. Follow established FW Counter/FW signing process with a separate permanent app-specific key, generated locally, encrypted recovery archive stored privately and recovery password separately retained. Verify signing fingerprint, package and artifact before publishing. Public release workflow, signing setup script, recovery confirmation, candidate build, Hub marker/artwork and verified catalogue integration are outstanding. Never reuse another app's key or commit secrets. No Hub changes made.
