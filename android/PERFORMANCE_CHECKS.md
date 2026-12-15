# Android performance checks

Use a release-like **Test** build on a real phone and Android tablet supporting 120 Hz.
Keep refresh settings, battery saver, temperature, account/source state and network
conditions the same for baseline and candidate. Confirm the active refresh rate
in the trace; a 120 Hz display mode is not proof of 120 fps. An adaptive screen
need not stay at 120 Hz when the UI is idle.

Record these scenarios in a System Trace with FrameTimeline enabled:

1. Cold-launch to usable public Home, then note when personal rows appear. Repeat
   with both sources, QQ only, and offline; check pull-to-refresh doesn't blank old content.
2. With music playing, repeatedly expand/collapse MiniPlayer, drag the player and
   switch between cover, queue, and lyrics. Test phone portrait and tablet landscape,
   including reduce motion, and while scrolling through both list and artwork content.
3. Open the design-page language menu and search filter, including with the keyboard
   visible. Check both the positioning and frame timing.
4. Navigate from a song to a detail page with the same artwork and back.

Compare time until usable content, frame timing percentiles, and missed deadlines
in active interactions. 120 fps gives approximately **8.3 ms per frame**; judge against
FrameTimeline's device deadlines, not a fixed GPU or CPU timer in isolation.

- [Android rendering and frame deadlines](https://developer.android.com/topic/performance/vitals/render)
- [Compose performance tracing guide](https://developer.android.com/codelabs/jetpack-compose-performance)
