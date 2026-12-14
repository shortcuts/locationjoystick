# Play preview video

The Remotion project of the Google Play preview video. Play takes the video as a YouTube link, so the MP4 is uploaded to YouTube by hand and stays out of git, with the raw footage.

1. `./capture.sh` records the device footage into `public/footage/` over adb. It needs the debug app past onboarding with the seeded routes and favorites, which `make screenshot` leaves behind.
2. `make preview-video` (or `./render.sh`) installs the packages with pnpm on first run, then renders `out/locationjoystick-preview.mp4` and the README copy `docs/wiki/screenshots/marketing/preview.gif`. A scene without footage falls back to its gallery screenshot.

The video plays muted on Play, so each scene states its point in text, and a scene lasts 3.5 s because viewers skip fast.
