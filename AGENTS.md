# AGENTS.md — CrossThreads Architectural Guidelines & Design System

## Project Overview
CrossThreads (`com.crossthreads.bible`) is a native Android Bible study and reader application built with Jetpack Compose, Kotlin, and the Berean Standard Bible (BSB).

---

## 🎨 Design System & Editorial Scriptorium Aesthetics

### 1. Palette & Typography
- **Primary Accent:** `AntiqueGold` (`#CFB53B`) with varying alpha overlays (`0.18f` for subtle badges, `0.45f` for hairline borders, `0.65f` for focused highlights).
- **Background Palette:** Dark Scriptorium (`#12141A` Midnight), Warm Parchment, and Sepia.
- **Typography:** `ScriptureFontFamily` for biblical text and reflections; `UiFontFamily` for labels, titles, and stats.

### 2. Illuminated Scene Artwork & Framing
- **Asset Location:** All scene, plan, and lens artwork reside in `app/src/main/res/drawable-nodpi/` as compressed `.webp` files.
- **Aspect Ratio:** Standard 4:3 aspect ratio (`aspectRatio(4f / 3f)`) with `ContentScale.Crop` and `RoundedCornerShape`.
- **Hairline Borders:** Crisp `1.dp` borders (`BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))`).
- **Artwork Rules:** No added human figures or text overlays in generated artwork.

### 3. Non-Bouncing Scriptorium Dialog Sheets
- Bottom-aligned `Dialog` pattern to replace bouncing modal bottom sheets:
  ```kotlin
  Dialog(
      onDismissRequest = onDismissRequest,
      properties = DialogProperties(
          usePlatformDefaultWidth = false,
          decorFitsSystemWindows = false
      )
  ) {
      Box(
          modifier = Modifier
              .fillMaxSize()
              .background(Color.Black.copy(alpha = 0.5f))
              .clickable { onDismissRequest() }
      ) {
          Surface(
              shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
              modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .fillMaxHeight(0.90f)
                  .clickable(enabled = false) {}
          ) {
              // LazyColumn content
          }
      }
  }
  ```

### 4. Wide-Screen & Foldable Illuminated Study Spreads
- Use `rememberIsWideStudySpread()` (`screenWidthDp >= 600`) to present responsive 2-column study spreads on tablets and foldables.

---

## ⚙️ Key Technical Rules & Safeguards

1. **Unique LazyColumn Item Keys:**
   - Every `item` or `items` block in `LazyColumn`/`LazyRow` MUST have a 100% unique key (e.g. `key = "chapter_scene_plate_${bookId}_${chapter}_${scene.id}"`) to prevent `IllegalArgumentException` duplicate key crashes.

2. **Off-Thread Bitmap & File I/O:**
   - Image sharing, canvas recording, and bitmap compression MUST run off the main thread using `coroutineScope.launch(Dispatchers.IO)`.

3. **100% Offline Resilience & Sync:**
   - All core features (reading plans, study notes, bookmarks, journal entries, study trails, illuminated scenes) must function 100% offline via local repositories (`SharedPreferences`, SQLite).

4. **Build Verification:**
   - Build using Gradle task `:app:assembleDebug` or `:app:installDebug`.
   - Never use shell commands for file modifications or reads; use IDE built-in tools (`write_file`, `replace_file_content`, `multi_replace_file_content`).
