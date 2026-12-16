# DuoChess Assistant (OpenCheps)

![CI](https://github.com/contadopedro0302-hub/opencheps/actions/workflows/android.yml/badge.svg)

An Android chess assistant that captures the screen with `MediaProjection`, detects and classifies a chessboard, asks Stockfish 18 for candidate moves, and draws arrows in a floating overlay.

The repository package and current app label are OpenCheps. The project is still experimental: recognition depends on the board theme and position, and physical-device behavior has not been validated as part of this repository's automated tests.

Captured frames are processed in memory; the app does not save screenshot files.

---

## What it actually does, end to end

1. You open OpenCheps, pick **White** or **Black** (the colour you're playing), grant **Display over other apps** and **Screen capture** permissions, hit Start. The activity sends itself to the background.
2. A foreground service grabs frames from a `VirtualDisplay` every 500 ms. Captured frames are scaled to an 800-pixel longest edge; the detector further downsizes to 360 pixels for its grid search.
3. A board detector scans that downscaled image for the strongest 8×8 checker pattern and returns its bounding box.
4. The first time it finds a board, calibration expects the **starting position**. It records the 32 occupied squares as piece templates and estimates piece color from average luminance. Calibration is session-local.
5. If the detected board orientation doesn't match the colour you picked, calibration is rejected and the panel says so — you flip the board (or fix the picker) and tap recalibrate.
6. Each frame samples the 64 square centers. Low edge energy is treated as empty; occupied squares are classified by estimated color and nearest grayscale template on matching square parity. FEN output is rejected when basic position validation fails.
7. Turn tracking follows observed board changes. If a change is ambiguous, the previous arrow and evaluation are removed immediately. A forced position resync does not guess the side to move; recommendations stay disabled until a subsequent move is observed.
8. Stockfish 18 runs as a child process of the app. I ask for the top 3 candidate moves with a configurable think time (default 1500 ms — strong play, ≈3000 elo). When it answers, I un-flip the coordinates (if you're playing Black) and draw up to three colored arrows: green for the best move, amber for #2, blue for #3, with the UCI coordinate move labeled at the midpoint. The eval (centipawn or mate-in-N) goes on the floating panel.
9. The floating panel has its own White/Black pill toggle and a manual recalibration button.

The board finder can run in **Auto detect** mode or **Select board area** mode. In manual mode, the floating panel opens a touch overlay: drag around the complete board, confirm the highlighted 8×8 square, or cancel. The selected normalized region is saved on-device and reused next session. Changing modes or choosing a new region resets piece calibration; show the starting position again before play. The floating panel can also collapse to a compact dock and stays draggable within the screen.

---

## Visual refresh and validation status

The main screen and live panel use a dark graphite/teal visual theme with compact status, analysis settings, board-mode controls, and a collapsible movable overlay.

The JVM test suite covers turn synchronization, ambiguous moves, FEN validation, and bounded UCI output reads. It does **not** contain reference screenshots or exercise Android `MediaProjection`, overlay permissions, native execution, or on-device image recognition. The prior README contained synthetic-image measurements, but those images and their test harness are not present in this checkout, so those numbers are not reproducible evidence for this version.

To add repeatable vision validation, check in labeled screenshots for: starting positions in both board orientations and multiple light/dark themes; known mid-game positions with a ground-truth FEN and board rectangle; capture/promotion/castling/en-passant transitions; and negative cases with no board, a partially occluded board, or an animation in progress. Tests should verify the detected rectangle and all 64 square labels, and must reject uncertain frames rather than produce a FEN.

| Area | Implemented | Automated validation | Physical-device validation |
|---|---|---|---|
| Board detection | Yes, automatic or manually selected square region | Manual region geometry tests; no image fixtures in repository | Not performed |
| Piece classification | Yes, heuristic with contrast-normalized grayscale shape templates and bulk pixel reads | FEN/turn logic tests; no labeled image fixtures | Not performed |
| Position/turn synchronization | Yes, including unknown-turn recovery | JVM unit tests | Not performed |
| Stockfish UCI and timeout handling | Yes, process-backed UCI reader | Bounded-reader unit tests; no Android binary run | Not performed |
| Screen capture and overlay | Yes, Android services and permissions | Not covered by JVM tests | Not performed |
| APK build | CI workflow builds ABI splits | Workflow checks tests and APK outputs | Not installed on a device |

---

## How the board detector works

The detector avoids per-pixel `Bitmap.getPixel()` calls:

1. **Downscale** the incoming bitmap to 360 px on its longest edge with `Bitmap.createScaledBitmap`. This is roughly 30× less work than full resolution.
2. **Bulk pixel read** via `getPixels(int[], …)` once into an int array, then convert to a grayscale int array.
3. **Integral image** (summed-area table) so any box mean is O(1) instead of O(area).
4. **Multi-scale grid search**: try 25 different board sizes from `min(W,H)/3` up to 98% of the smaller dimension. For each size, slide a candidate window with a position step of ~½ cell. For each candidate, sample four small box-means in the four corners of each of the 64 squares, take the median (median of four is robust to a piece sitting on one corner), then score the candidate as `(meanLight − meanDark)² / (noiseFloor + stdLight + stdDark)`. This is a Welch-style separability ratio: high score = consistent two-color pattern.
5. **Local refinement**: around the best candidate, search ±cell pixels in each direction and ±cell/4 in size, and re-score. Adds about 50 evaluations on top of the ~7,600 from the coarse pass.
6. **Acceptance threshold** of 18. There are no checked-in reference screenshots or detector regression tests yet, so this threshold has not been independently validated for different devices or themes in this checkout.

There are no Sobel filters, Hough lines, or OpenCV dependency.

---

## How the classifier works

There's no machine-learning model file shipped with the app. Instead:

- **Bootstrap.** The first frame containing the starting position supplies templates for occupied squares. Per-square samples use a 20×20 grayscale feature, mean luminance, and edge energy.
- **Classification each frame.** Low edge energy is considered empty. For other squares, the classifier estimates piece color from mean luminance and chooses the nearest template of that color on the same square parity. This is a lightweight heuristic, not a trained model; a plausible but incorrect piece label is possible.
- **Side detection at bootstrap.** Average luminance of occupied squares on the top two ranks is compared with the bottom two ranks to estimate orientation. Unusual pieces/themes can make this estimate unreliable.
- **Side-to-move tracking.** Recognized source/destination changes identify the mover. Ambiguous changes invalidate recommendations; a forced valid-board resync leaves turn unknown until a subsequent move is observed.

---

## What doesn't work great, and why

I'm being upfront here:

- **Piece confusion.** Nearest-template grayscale matching can confuse pieces of the same color. No measured accuracy is claimed because no labeled reference positions are checked into this repository.
- **Animations and partial changes.** Mid-animation frames may be unclear. The overlay clears recommendations while the position is uncertain; recognition resumes when the board stabilizes.
- **Theme changes mid-session.** If you swap board theme without recalibrating, every square will read as "occupied" because the empty colors no longer match. The fix is the **Recalibrate** button on the floating panel — tap it and show the starting position again.
- **Castling, en passant, draw claims.** The FEN I build always has castling rights `-` and ep-square `-`. Stockfish will still play legal moves, but it won't suggest castling. Adding real castling rights tracking requires move-history reconstruction, which I haven't done.
- **EMUI battery killer.** Huawei's EMUI is aggressive about killing background services. Go to *Settings → Apps → OpenCheps → Battery → App launch* and switch it to "Manage manually" with Auto-launch, Run in background, and Secondary launch all on. Without this, the service is killed within a minute of you switching away from the OpenCheps activity.

---

## Stockfish 18

Bundled as `app/src/main/jniLibs/<abi>/libstockfish.so`. The CI workflow downloads the official Stockfish 18 Android binaries from the `sf_18` release and SHA256-verifies them:

| ABI | Source file | SHA256 |
|---|---|---|
| `arm64-v8a` | `stockfish-android-armv8` | `cc3b3b74466b6d85cdc0f8cfdad4111c6a44bd0698f4eab96fea7b359a54d3d4` |
| `armeabi-v7a` | `stockfish-android-armv7-neon` | `672fbd7533d15fc70dae82df52c1185236975d059a585aa65eda960f1a3266ea` |

Both are statically linked PIE ELFs from NDK r27c, ~114 MB each on disk with the NNUE embedded. Why ship as `lib*.so` instead of an asset? Because Android extracts files matching `lib/<abi>/lib*.so` into `nativeLibraryDir` with executable permissions on a partition that allows `execve`. If you put it in `assets/`, you have to copy it to `filesDir` at first launch, `chmod +x` it, and on some manufacturer ROMs the data partition is `noexec` and the whole thing falls over. The `.so` approach is bulletproof.

Engine settings configured in `StockfishEngine.start`:
```
setoption name Threads value 2
setoption name Hash value 48
setoption name MultiPV value 3
setoption name Move Overhead value 100
```

The engine is configured for 2 threads, a 48 MB hash, and 100 ms move overhead. The default think time is 1500 ms (configurable from 300 to 3000 ms). UCI response waits are bounded; a stalled process is terminated and the service attempts to restart it. This repository has not run the Android Stockfish binary on a device.

---

## CI and APKs

`.github/workflows/android.yml` runs JVM tests and builds two ABI-split debug APKs for pull requests and pushes to `main`:

- `opencheps-arm64-v8a-debug` — arm64 devices
- `opencheps-armeabi-v7a-debug` — 32-bit ARM devices

The Stockfish download is cached between CI runs and SHA-256 verified before packaging.

---

## Permission flow on first launch

1. Open OpenCheps. **Pick your colour** (White or Black) — this is the most important setting in the app. Get it wrong and the arrows will be for your opponent.
2. Tap **Grant Overlay Permission** → system Settings → enable for OpenCheps → back to app.
3. Tap **Start Watching** → the system shows the standard *"OpenCheps will start capturing everything that's displayed on your screen"* dialog → tap Start now.
4. The activity sends itself to the background (`moveTaskToBack`), the floating panel appears, and the notification shows.
5. Open your chess app at the starting position. Within one or two sample cycles the panel should say "Calibrated • you play WHITE" (or BLACK).
6. Play normally. Arrows appear only on your turn.
7. If you flip the board or change its theme, tap the **blue circular arrow** button to recalibrate. Changing the selected side may require a matching board orientation.

---

## Building locally

Requirements: Android Studio with JDK 17, Android SDK 34, and the Gradle 8.7 wrapper included in this repository.

The CI workflow downloads the official Stockfish 18 Android binaries, verifies their SHA-256 digests, then installs them into the ABI-specific `jniLibs` directories. For a local build, obtain a compatible Stockfish Android binary for each target ABI and place it at `app/src/main/jniLibs/<abi>/libstockfish.so`. Then run:

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

CI uploads separate arm64-v8a and armeabi-v7a debug APK artifacts only after unit tests and the build succeed. Use the latest successful [Android CI run](https://github.com/contadopedro0302-hub/opencheps/actions/workflows/android.yml) to download them.

Artifacts for the current visual-refresh commit:

- [arm64-v8a debug APK](https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352/artifacts/17022244831)
- [armeabi-v7a debug APK](https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352/artifacts/17021938393)

---

## File layout

```
app/src/main/
├── AndroidManifest.xml                   # 4 permissions, 2 services, 1 activity
├── java/com/opencheps/
│   ├── capture/ScreenCaptureService.java # Foreground service. Orchestrates everything.
│   ├── engine/StockfishEngine.java       # UCI bridge to libstockfish.so
│   ├── engine/UciOutputReader.java       # Bounded asynchronous UCI stdout reader
│   ├── overlay/
│   │   ├── ArrowOverlayView.java         # Draws arrows + board frame
│   │   ├── BoardSelectionView.java       # Touch overlay for manual board selection
│   │   ├── FloatingPanel.java            # The draggable status panel
│   │   └── OverlayService.java           # Hosts both overlay windows
│   ├── ui/MainActivity.java              # Permission UI + settings sliders
│   ├── util/
│   │   ├── Prefs.java
│   │   └── Side.java
│   └── vision/
│       ├── BoardDetector.java            # Integral-image grid search
│       ├── ManualBoardRegion.java        # Persisted normalized board geometry
│       ├── FenBuilder.java               # 8x8 char grid → FEN
│       ├── MoveAnalyzer.java             # Detects piece moves between frames
│       ├── PieceClassifier.java          # Bootstrap + nearest-template
│       ├── PositionTurnTracker.java      # Reliable turn and resync state
│       └── SquareSampler.java            # Bulk-pixel feature extraction
├── jniLibs/<abi>/libstockfish.so         # Filled in by CI
└── res/                                  # Themes, layouts, the icon
```

---

## License

App code: MIT. Stockfish 18 binary: GPL-3.0 (license travels with the bundled binary).
