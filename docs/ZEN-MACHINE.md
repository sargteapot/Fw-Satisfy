# Zen Machine — design brief

## Purpose
A calm, continuously running kinetic sand table. Keep freehand Sand Garden as a separate activity. The new machine does not have scores, timers, rewards, lives, or required actions.

## Initial implementation
- Circular textured sand bed with a wooden-looking frame and central pivot.
- A rotating radial bar has rake teeth on one side and a broad smoother on the opposite side. Draw grooves with highlighted edges; the opposite end erases only its swept sector, exposing the original textured sand. Old patterns disappear gradually rather than resetting each revolution.
- Circles, Waves and Spiral motion: fixed radii, sinusoidal radius changes, and slow outward/inward radial drift, respectively.
- Slow, Gentle and Brisk rotation speeds: approximately 85, 48 and 24 seconds per turn. Speed and pattern changes do not reset the existing sand.
- Pause/resume, show/hide arm, optional manual clear. Drawing by touch is possible even when paused; once running, the opposite end removes those marks naturally.
- Store speed, pattern and arm visibility locally. Activity stops drawing when backgrounded or detached. Fixed 768px sand and marks layers limit bitmap memory. No network or extra permissions.
- Portrait controls below the table, landscape controls beside it.

## Acceptance checks
Verify real-device smoothness and correct rotation direction, opposing erasure without abrupt resets, manual marks surviving until the smoother reaches them, no changes while paused/backgrounded, safe speed/pattern changes, clear and hide-arm controls, settings across launches, and phone/tablet portrait/landscape layout. Current board is transient across activity recreation; no claim of full state restoration or assistive touch alternatives.

## Later polish
More patterns (figure-eight needs a different moving-head geometry), adjustable tine spacing and brush width, sand palette, light and texture, independent subtle mechanical/sand sounds, optional ambient audio, full-screen contemplative mode, and saved garden state. Avoid noisy rewards, advertising, timers or grinding. Prioritize real device feedback.

## Second polish pass
Four locally rendered sand palettes (golden, ivory, rose and volcanic), three rake densities (wide, classic and fine), and a Watch mode with reduced chrome and an explicit Show controls / Back exit. Table settings apply live without clearing the marks and persist locally. Watch keeps the display awake only while the view is visible; leaving Watch restores normal screen timeout. Landscape settings are scrollable. Grooves remain translucent warm-toned across palettes; future refinements may adapt their colour and lighting further. Actual full-system immersive mode, sound and board persistence remain future work.
