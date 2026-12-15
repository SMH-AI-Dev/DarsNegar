# درس‌نگار هوشمند

اپلیکیشن فارسی اندروید برای ساخت محتوای آموزشی، همراه با یک میزبان محلی اختیاری برای سناریوسازی با Ollama و رندر ویدیو. اپ اندروید می‌تواند بدون سرور هم با محتوای نمونه کار کند. کاتالوگ داخلی، نمونهٔ آموزشی است و کتاب رسمی/سال جاری تأییدشده نیست.

## وضعیت نسخهٔ فعلی

- Android: رابط راست‌به‌چپ Jetpack Compose، پروژه‌های محلی Room، سناریوی آموزشی نمونه، ویرایش صحنه، ضبط نمونهٔ صدا، تنظیم صداهای واقعی نصب‌شدهٔ دستگاه، و خروجی محلی MP4.
- Local host: FastAPI، SQLite، ورود متن، استخراج متن از PDFهای دارای متن، سناریوسازی از راه Ollama، تأیید سناریو، timeline و رندر متحرک FFmpeg.
- اتصال و همگام‌سازی Android با API میزبان کامل نشده است؛ این دو بخش در حال حاضر ذخیره‌سازی جدا دارند.
- OCR برای PDF اسکن‌شده، TTS فارسی سرور، voice cloning واقعی، کلونینگ به‌عنوان سرویس، و مدیریت رسمی کتاب‌ها هنوز آماده نیست.

## ساخت APK اندروید

پروژه با Android Gradle Plugin `8.10.0` و Kotlin `2.1.20` تنظیم شده است. از Gradle Wrapper داخل ریپو (`8.11.1`، سازگار با AGP 8.10) استفاده کنید؛ نصب سراسری Gradle لازم نیست. JDK 17 لازم است (JDK 21 هم تست شده).

```powershell
cd android
# local.properties باید sdk.dir را به Android SDK نصب‌شده تنظیم کند (در Git نیست).
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat assembleRelease # با android/signing.properties محلی؛ بدون آن APK خروجی امضانشده است
```

فایل‌های APK در `android/app/build/outputs/apk/` ساخته می‌شوند. Release این نسخه با کلید خصوصی محلی امضا شده است؛ keystore و رمز آن نباید به GitHub فرستاده شوند.

## اجرای میزبان محلی در ویندوز

```powershell
cd backend
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements-dev.txt
Copy-Item .env.example .env
uvicorn app.main:app --host 0.0.0.0 --port 8787
```

- سلامت: `http://127.0.0.1:8787/health`
- مستندات API: `http://127.0.0.1:8787/docs`
- وضعیت مدل محلی: `http://127.0.0.1:8787/api/v1/runtime/status`

برای ساخت سناریوی مدل‌محور، Ollama و یک مدل محلی باید جداگانه نصب/آماده باشند. سرویس ابری به‌طور پیش‌فرض خاموش است.

## مستندات

- [مشخصات کامل پروژه](APP.md)
- [مشخصات اصلی](docs/MASTER_PROJECT_SPEC.md)
- [مرور ده پروژهٔ متن‌باز](docs/RESEARCH.md)
- [معماری](docs/ARCHITECTURE.md)
- [قرارداد API](docs/API_SPECIFICATION.md)
- [مدل داده](docs/DATABASE_SCHEMA.md)
- [سامانهٔ صدا](docs/VOICE_SYSTEM.md)
- [رندر ویدیویی](docs/VIDEO_RENDERING.md)
- [محتوای آموزشی](docs/EDUCATIONAL_CONTENT.md)
- [حریم خصوصی](docs/SECURITY_AND_PRIVACY.md)
- [برنامهٔ آزمون](docs/TESTING_PLAN.md)
- [محدودیت‌ها](docs/KNOWN_LIMITATIONS.md)
- [نقشهٔ راه](docs/ROADMAP.md)

## ساختار

```text
android/   اپ Jetpack Compose و منابع Android
backend/   API و سرویس‌های محلی FastAPI
schemas/   قرارداد timeline و پروژه
docs/      مشخصات، پژوهش، تصمیم‌ها و وضعیت پیاده‌سازی
```
