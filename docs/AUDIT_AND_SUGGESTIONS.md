# Audit 1.2.1 — bugs fixed and improvement suggestions

تاریخ بررسی: 2026-12-15 · برنچ: `fix/app-audit-apk` · نسخه: Android `1.2.1` (versionCode 4)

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
