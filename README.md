# Convertly

## Run (Phase 1)
1. Use Android Studio Quail 4 (2026.1.4) or newer.
2. Install Android SDK Platform 37.1 from the SDK Manager.
3. Open this folder and let Gradle sync.
4. Run the `app` configuration. You should see "Convertly" centred on screen.

The Gradle wrapper scripts and JAR are not included. Android Studio reads
`gradle-wrapper.properties`; to add the scripts, run the `wrapper` Gradle task.

## Status
Phases 1 to 4 , 5A, 5B and 6 (JPG/PNG/WEBP to PDF), plus a code-review polish pass for 7 written, not yet built or tested. Debug builds show unfinished tools; release builds hide them.

## Verify and build
Run the `wrapper` Gradle task once, then:

    ./gradlew assembleDebug testDebugUnitTest lintDebug   # APK, tests, lint
    ./gradlew bundleRelease                               # AAB (sign before upload)

For a signed release APK or AAB, use Build > Generate Signed App Bundle / APK.
Without Android Studio, push this folder to a GitHub repository; the
"Android build" action uploads the debug APK.

## Add a tool
1. Implement `FileConverter`.
2. Register it in `ToolRegistry` with `available = true`.
3. Route it in `ConversionViewModel`, which currently calls only the image-to-PDF
   converter, and update `FileInfo.targets`, the picker types and the save/open MIME type.
4. Add tests.

## Not done
Other converters, PDF input, thumbnails, drag-and-drop, conversion options,
History rename/delete/convert again, Compose UI tests, most previews,
Hindi and Gujarati translations.
