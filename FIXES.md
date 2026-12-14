# Build Fixes Applied

## Changes for Kotlin compile / CI

1. Added `androidx.fragment:fragment-ktx` (required by FragmentActivity + BiometricPrompt)
2. Pinned `security-crypto` to stable 1.0.0
3. Added Gradle Wrapper properties (Gradle 8.11.1)
4. Fixed icon imports (WarningAmber / ErrorOutline / Refresh)
5. WarriorBackground on all screens with balanced braces
6. Path/PathEffect covered via graphics.* import

## If CI still fails

Look for lines starting with `e: file://` in the **compile** section (not the long Java stacktrace).
Those lines name the exact .kt file and error.

Common remaining issues after rename to "DARK HUNTER AI":
- Package name / applicationId mismatch
- Missing `google()` repository
- Namespace in AndroidManifest vs build.gradle

## Local build

```bash
# From project root
chmod +x gradlew   # after generating wrapper in Android Studio
./gradlew :app:assembleDebug
```

Or open in Android Studio → Sync → Build.
