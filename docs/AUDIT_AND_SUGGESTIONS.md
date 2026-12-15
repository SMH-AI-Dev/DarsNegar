# Audit 1.2.1 — bugs fixed and improvement suggestions

تاریخ بررسی: 2026-12-15 · برنچ: `fix/app-audit-apk` · نسخه: Android `1.2.1` (versionCode 4)

## Addendum 1.4.0 — 2026-12-15 (`fix/app-audit-apk`, versionCode 5)

### Why 1.2.1 would not install over the previous version

Android only allows an in-place update when the new APK is signed with the **same certificate** as the installed app. 1.2.1 was signed with a newly generated key because the original release keystore could not be located during that build, so the system reported that the current app must be deleted first. The original DarsNegar release keystore (PKCS12, used for 1.2.0 and the sibling 1.3.0 build; certificate SHA-256 `076984d6…bac26819`) was subsequently found in the maintainer's local signing folder outside this repo. 1.4.0 is signed with that original key and versionCode 5 > 4, so it installs over 1.2.0/1.3.0 directly. Only users who installed 1.2.1 (wrong/new key) must uninstall that single build once.

### User-reported issues addressed in 1.4.0

- **Empty library / confusing onboarding:** catalog grades are Persian words («پنجم») but the profile stored an Int (5), so `booksForGrade(5)` matched nothing; the onboarding grade dropdown could never be opened. Both fixed.
- **No free-text creation:** the wizard only built videos from bundled sample lessons. A "from my text" mode now turns teacher-entered text into verbatim editable scenes. Coming from a library lesson now prefills the wizard.
- **Identical videos every time:** the app always used the fixed lesson-hash seed, per-scene styles were never assigned/rendered and transitions were never consumed. Every build now takes a fresh seed and avoids the previous signature; the editor gained a "تنوع تازه بساز" re-roll that preserves edited texts; the renderer implements fade/slide/zoom/wipe/rotate/blur entry transitions and style-specific decoration.
- **Teacher voice unusable:** profiles could be recorded but no code ever turned them into selectable voices, and profile/device-default voices were rejected by `TtsEngine`. Profiles (pitch/tempo tuned from the sample) are now selectable in the wizard/editor/Voice Studio with preview and "use as default". This is delivery tuning, not generative cloning — the 10 female + 10 male cloud voices remain honestly unavailable until a provider is connected.
- **Pronunciation by recording:** overrides only respelled text. The editor now records the teacher reading the correct sentence and the exporter splices that recording in place of that scene's synthesised narration (localised rebuild; playback/delete included).
- **Confusing UI:** bottom bar reduced from 7 to 5 destinations (Guide/About/Settings/Assets via Home quick actions), animated NavHost transitions, direct "from my text" entry on Home, and approval no longer auto-starts rendering (the teacher explicitly builds MP4 from the Export tab).

## اشکالات پیدا و رفع‌شده در این نسخه

### Android

1. **`Models.kt` — redeclaration (خطای کامپایل قطعی):** توابع `Project.edited()` و `Project.scaledScenes()` دو بار تعریف شده بودند (خروجی معیوب patch قبلی). نسخه تکراری حذف و برای هر دو تابع تست واحد (`ModelsTest`) اضافه شد.
2. **`VideoExporter.encodeVideo` — unresolved reference (خطای کامپایل قطعی):** متغیر `completed` داخل حلقه while تعریف شده بود ولی در `finally` خوانده می‌شد. به بیرون try منتقل شد؛ چک نهایی (`check(completed && muxerStarted)`) بعد از پاک‌سازی codec/muxer انجام می‌شود تا خطای اصلی را نپوشاند.
3. **`VideoExporter.export` — نشت فضای ذخیره:** `try/finally { deleteRecursively() }` در patch قبلی به `run {}` تبدیل شده بود؛ پوشه موقت رندر (`cacheDir/render-<uuid>`) دیگر پاک نمی‌شد. `try/finally` برگردانده شد.
4. **`VideoExporter` drain — track index هاردکد `0`:** در `drain`/`drainAudio` نمونه‌ها همیشه روی ترک ۰ نوشته می‌شدند و نمونه‌های قبل از تغییر فرمت دور ریخته می‌شدند. حالا ترک از طریق `getTrack` خوانده می‌شود و تا قبل از آماده‌شدن ترک، نمونه‌ای نوشته نمی‌شود.
5. **`res/font/OFL.txt` — خطای بیلد قطعی:** فایل لایسنس داخل `res/font/` باعث خطای resource merger می‌شد («file name must end with .xml/.ttf/.ttc/.otf»). به `assets/fonts/OFL.txt` منتقل شد (همچنان داخل APK منتشر می‌شود).
6. **نشتی thumbnail:** هر فراخوانی `generateThumbnail` فایل با نام UUID جدید می‌ساخت و فایل قبلی یتیم می‌ماند؛ و در پایان export نتیجه‌اش دور ریخته می‌شد. نام فایل قطعی (`<projectId>.jpg`) شد و فراخوانی بی‌نتیجه در export حذف شد.
7. **Gradle Wrapper نبود:** ریپو فقط با `gradle` سراسری (که در README نسخه 9.9.3 ذکر شده بود) بیلد می‌شد و روی ماشین دیگر قابل بازتولید نبود. Wrapper ‏`8.11.1` اضافه شد (سازگار با AGP 8.10) و README به `gradlew` به‌روز شد.
8. **کد مرده:** `ai.darsstudio.app.MainActivity` یک UI نمایشی جدا از اپ اصلی بود، در Manifest استفاده نمی‌شد و گمراه‌کننده بود — حذف شد.
9. **deprecationها:** `window.statusBarColor/navigationBarColor` (در edge-to-edge بی‌اثر و deprecated) حذف؛ آیکون `LibraryBooks` به `AutoMirrored`؛ تنظیم deprecated ‏`android.defaults.buildfeatures.buildconfig` به `buildFeatures.buildConfig` در ماژول منتقل شد.

### Backend (FastAPI)

10. **`main.py` — کلاس ناتمام و mount ناامن:** کلاس `RenderExports` اضافه شده بود ولی استفاده نمی‌شد و همچنان کل `data_dir` (شامل متن منبع، JSON سناریو/timeline و دیتابیس SQLite) از طریق `/media` قابل خواندن بود. `RenderExports` درست پیاده و mount شد: فقط مسیر `projects/<uuid>/renders/<file>.mp4` سرو می‌شود.
11. **`tt.png`** — فایل تصویر بدون هیچ ارجاعی در ریشه backend حذف شد.
12. **فایل patch باقیمانده** — ‏`EditorViewModel.kt.rej` حذف و به `.gitignore` اضافه شد.

### تغییرات قبلی که بررسی و نگه داشته شدند

تغییرات کامیت‌نشده قبلی روی برنچ (اعتبارسنجی approved بودن سناریو قبل از timeline/render، invalidate شدن timeline با ویرایش متن، قفل‌های TTS با Mutex، ذخیره اتمیک پروژه با Mutex، عدم پیشنهاد خودکار صدای ناموجود، و…) از نظر منطقی درست بودند؛ اشکالات بالا مربوط به نحوه اعمال همان patchها بود. حذف `fallbackToDestructiveMigration` هم نگه داشته شد (اسکیما هنوز v1 است؛ قبل از bump نسخه اسکیما migration واقعی لازم است).

## پیشنهادهای بهبود (به ترتیب اولویت)

### P0 — قبل از انتشار گسترده

- **بکاپ امن keystore:** کلید امضای Release فقط روی دیسک محلی است (`android/signing.properties` + ‏`.jks`، هر دو در gitignore). اگر گم شود، آپدیت نصب‌شده روی گوشی کاربر با کلید جدید قابل نصب نیست. در password manager / محل امن جداگانه بکاپ بگیرید و فقط hash آن را نگه دارید؛ هرگز در GitHub قرار ندهید.
- **CI با GitHub Actions:** ‏`pytest` بک‌اند + ‏`gradlew testDebugUnitTest assembleDebug` روی هر PR. الان هیچ workflowای نیست و بیلد فقط دستی تأیید شده.
- **R8/obfuscation برای Release:** ‏`isMinifyEnabled = false` است. قبل از فعال‌کردن، تست رگرسیون با keep-rules لازم است (Room/serialization/Compose). حجم APK فعلی ~۲۳MB (debug).
- **احراز هویت و TLS بک‌اند:** API روی LAN بدون auth/TLS است (در KNOWN_LIMITATIONS هم ثبت شده). محدودسازی `/media` در این نسخه انجام شد، اما خود API هنوز برای شبکه غیرمطمئن مناسب نیست.
- **حذف/اختیاری‌کردن mirrorهای Aliyun** در `settings.gradle.kts`: منبع تأمین وابستگی‌ها باید قابل اعتماد و ترجیحاً فقط `google()` + `mavenCentral()` باشد، یا mirror به‌صورت property/CI-only تعریف شود. امروز روی شبکه‌هایی که `dl.google.com` مسدود است بیلد بدون mirror ممکن نیست — این را مستند و کنترل‌شده کنید.

### P1 — محصول و معماری

- **همگام‌سازی Android ↔ Backend (بزرگ‌ترین شکاف فعلی):** هر دو بخش ذخیره‌سازی جدا دارند و اپ هیچ jobای روی هاست اجرا نمی‌کند. قرارداد API موجود است؛ Retrofit/کار کلاینتی لازم دارد.
- **Room migration واقعی قبل از تغییر اسکیما** + بررسی خودکار diff فایل `schemas/1.json` در CI (حذف destructive fallback بدون migration یعنی کرش به‌جای حذف داده — تصمیم درست برای v1، ولی بدهی فنی).
- **Export ویدیو مقاوم‌تر:** خروجی گرفتن فعلاً در `viewModelScope` است؛ با بستن صفحه/مرگ پروسس کار گم می‌شود. انتقال به `WorkManager`، استریم‌کردن صدا به‌جای نگه‌داشتن کل PCM در حافظه (ویدیوی ۶۰ دقیقه‌ای ≈ صدها MB)، و ارزیابی `Media3 Transformer` به‌جای MediaCodec دستی.
- **صف job بک‌اند بعد از ری‌استارت:** رکورد job در SQLite می‌ماند ولی handlerها در حافظه‌اند؛ jobهای pending/running بعد از ری‌استارت یتیم می‌مانند. هنگام استارت، آن‌ها را re-queue یا failed علامت بزنید.
- **OCR فارسی برای PDF اسکن‌شده** و کاتالوگ رسمی کتاب (`chap.sch.ir`) با نسخه‌بندی — محتوای فعلی نمونه است و نباید به‌عنوان کتاب سال جاری ارائه شود (هم‌اکنون در README هشدار داده شده؛ حفظ شود).
- **صداهای فارسی واقعی:** کاتالوگ ۲۰ صدای هدف نباید تا اتصال provider واقعی به‌عنوان «در دسترس» نمایش داده شود؛ وضعیت فعلی honest است و باید همین بماند.
- **تصحیح تلفظ:** timestamp در سطح کلمه و بازتولید موضعی فایل صوتی هنوز نیست؛ override فعلی فقط جایگزینی متن هنگام رندر است.

### P2 — کیفیت و تجربه کاربری

- تست‌های instrumentation/Compose UI و تست روی دستگاه واقعی (الان فقط ۲ تست واحد قبلی + تست‌های جدید `ModelsTest` و ۱۰ تست بک‌اند).
- هشدار Pydantic: فیلد `schema` در `Scenario` سایه روی `BaseModel.schema` می‌اندازد؛ alias صریح بگذارید.
- پین‌کردن نسخه Python (`pyproject.toml`/`.python-version`) — README ‎3.11 می‌گوید ولی فایل پیکربندی نیست و تست‌ها روی نسخه‌های جدیدتر هم پاس شدند؛ یکی را رسمی کنید.
- زمان‌بندی جلالی برای تاریخ پروژه‌ها، تست TalkBack/فونت بزرگ/RTL، اشتراک‌گذاری مستقیم MP4 خروجی، و خروجی/ورودی JSON پروژه در خود اپ اندروید.
- `TtsEngine.shutdown()` هیچ‌جا صدا زده نمی‌شود؛ در `Application.onTerminate` قابل‌اعتماد نیست، پس یا در سطح `AppContainer` با lifecycle مشخص مدیریت شود یا به‌عنوان «به عمد» مستند شود.
- مستندسازی فرایند انتشار: تگ `vX.Y.Z`، چک‌سام SHA-256 کنار APK در Release notes، و چک‌لیست امضای Release.

## وضعیت صحت‌سنجی این نسخه

- `backend`: ‏`pytest -q` → ‏۱۰ پاس.
- `android`: ‏`gradlew testDebugUnitTest assembleDebug` و `assembleRelease` (امضای محلی) → موفق (بعد از رفع خطاهای بالا).
- تست روی دستگاه واقعی/emulator در این محیط انجام نشده است.
