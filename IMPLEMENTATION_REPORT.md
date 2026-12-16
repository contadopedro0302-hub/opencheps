# OpenCheps Implementation Report

## Delivered

The implementation preserves the existing Android service, MediaProjection, overlay,
board detector, classifier, FEN builder, and Stockfish architecture. The repository
now includes fixes for stale recommendations, uncertain resynchronization, and
blocked UCI reads.

The app also has a refreshed graphite/teal interface, a draggable collapsible live
panel, and automatic/manual board selection. Manual mode provides an interactive
screen overlay for dragging a square around the board, saves the normalized region,
and reuses it at later launches. The classifier now reads the frame pixels once per
board and compares contrast-normalized shape samples to reduce sensitivity to square
brightness and theme.

## Visual refresh delivery

- Refreshed the main screen and floating panel with a graphite/teal design, draggable
  positioning, compact collapse mode, clearer analysis controls, and Auto/Manual
  board selection.
- Manual mode opens a touch overlay with an 8×8 guide; the chosen square is stored in
  normalized screen coordinates and reused until changed. Changing selection or mode
  clears recommendations and resets calibration.
- Piece sampling now reads the captured frame pixels in one bulk operation and uses
  contrast-normalized grayscale shape features. This improves efficiency and
  brightness tolerance, but does not replace a trained recognition model.
- The Android CI run for app commit `d01ac1e` passed all 18 unit tests, verified both
  Stockfish binaries, built both debug APKs, and uploaded them. Subsequent changes
  were documentation-only:
  [CI run](https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352).
- Repository policy marked automatic `pull_request` runs as `action_required`; the
  same workflow was explicitly dispatched and completed successfully.
- APKs: [arm64-v8a](https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352/artifacts/17022244831)
  and [armeabi-v7a](https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352/artifacts/17021938393).
  Both artifacts were downloaded and their APK ZIP containers validated locally.
- Pull request remains open for review and was not merged:
  [#1](https://github.com/contadopedro0302-hub/opencheps/pull/1).
- Work session: 2026-12-16, approximately 16:18–16:32 UTC (about 14 minutes).

## Bugs found and fixed

1. **Stale arrow after unclear position**
   - Unclear board frames now invalidate the engine position state.
   - Visible arrows and evaluation text are cleared immediately.
   - Stale `currentArrows` and cached engine FEN state are cleared.

2. **Turn assumed after forced resynchronization**
   - Forced resync now sets the side-to-move to unknown.
   - `PositionTurnTracker` prevents recommendations until an observed move
     establishes the next turn.

3. **Blocking Stockfish reads**
   - Added an asynchronous stdout queue with bounded `readLine` waits.
   - Analysis operations stop a stalled process and destroy it when needed.
   - Stale analysis results are rejected using a generation counter.
   - Startup and restart failures clear engine state and attempt a controlled restart.

4. **Overlay and service edge cases**
   - Duplicate service starts are ignored after MediaProjection is active.
   - Restart intents without a valid capture grant stop instead of crashing or
     starting an uninitialized projection.
   - Overlay attachment failures are logged and do not leave invalid view state.

## Files changed

- `app/src/main/java/com/opencheps/capture/ScreenCaptureService.java`
- `app/src/main/java/com/opencheps/engine/StockfishEngine.java`
- `app/src/main/java/com/opencheps/engine/UciOutputReader.java`
- `app/src/main/java/com/opencheps/overlay/BoardSelectionView.java`
- `app/src/main/java/com/opencheps/overlay/FloatingPanel.java`
- `app/src/main/java/com/opencheps/overlay/OverlayService.java`
- `app/src/main/java/com/opencheps/ui/MainActivity.java`
- `app/src/main/java/com/opencheps/util/Prefs.java`
- `app/src/main/java/com/opencheps/vision/BoardDetector.java`
- `app/src/main/java/com/opencheps/vision/FenBuilder.java`
- `app/src/main/java/com/opencheps/vision/ManualBoardRegion.java`
- `app/src/main/java/com/opencheps/vision/PieceClassifier.java`
- `app/src/main/java/com/opencheps/vision/PositionTurnTracker.java`
- `app/src/main/java/com/opencheps/vision/SquareSampler.java`
- `app/src/test/java/com/opencheps/vision/ManualBoardRegionTest.java`
- `app/src/test/java/com/opencheps/vision/SquareSamplerTest.java`
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle`
- `.github/workflows/android.yml`
- `gradlew` and `gradle/wrapper/*`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout/floating_panel.xml`
- `app/src/main/res/drawable/*` and `app/src/main/res/values/*`
- `README.md`

## Automated tests

JUnit 4 tests cover:

- verified starting turn
- unclear and recovered position states
- forced resync without assumed turn
- observed mover and next side-to-move
- starting-position FEN generation
- missing/adjacent kings and pawn back-rank invalidity
- malformed ranks and unknown pieces
- quiet and ambiguous move classification
- UCI reader success, timeout, end-of-stream, and communication failure
- normalized manual board selection geometry and bounds checks
- stability of normalized board-square features under brightness changes

The original stabilization suite had 13 tests. The refreshed branch now passes all
18 tests locally via JUnit 4.13.2 and in the Gradle-based GitHub Actions run. The local
Gradle invocation could not resolve the Android Gradle Plugin from the configured
Maven repositories, so the complete Android build validation was performed in CI.

The initial stabilization CI run passed the same checks. The latest complete Android
run for the app code and its artifacts are linked in the section above:

- https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352

## APK files

Artifacts from the final successful run:

- arm64-v8a:
  https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352/artifacts/17022244831
- armeabi-v7a:
  https://github.com/contadopedro0302-hub/opencheps/actions/runs/49846590352/artifacts/17021938393

The downloaded APK sizes are approximately 82 MB each. Both package an executable
ELF Stockfish binary for their target ABI. The embedded engines match the
repository-expected SHA-256 values.

No release APK is produced because no release signing keystore or signing secrets
are configured. Creating a keystore is intentionally avoided: it would introduce
credentials into source control or require an authorization/configuration boundary
not provided to this task.

## Pull request

No merge was performed:

- https://github.com/contadopedro0302-hub/opencheps/pull/1

## Successfully validated

- Android Gradle build
- JVM unit logic
- GitHub Actions setup
- Stockfish download/digest verification
- APK creation for arm64-v8a and armeabi-v7a
- Stockfish binary architecture and SHA-256 inside both APKs
- Stale overlay state and unknown-turn logic with automated unit tests

## Not validated on physical hardware

- MediaProjection authorization and live capture
- Real floating overlay permissions and lifecycle
- Board detection across device resolutions and themes
- Piece recognition accuracy
- Turn detection from real move sequences
- Native Stockfish startup and UCI exchange on Android
- Installation and runtime behavior on physical ARM devices

## Required image evidence

Before production recognition can be considered validated, the repository needs
labeled screenshots containing:

- starting position in both orientations
- multiple board themes and screen resolutions
- several known mid-game positions with ground-truth FEN
- capture, promotion, castling, and en-passant frames
- chess animations, occlusion, and partial frames
- no-board and random-screen negative samples
