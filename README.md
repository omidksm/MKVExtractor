# MKV Extractor (اندروید)

اپلیکیشن اندروید برای جدا کردن صدا و زیرنویس از فایل‌های MKV — مشابه کاری که MKVToolNix انجام می‌دهد.

## قابلیت‌ها
- انتخاب فایل MKV از حافظه‌ی دستگاه
- شناسایی خودکار همه‌ی استریم‌ها (ویدیو / صدا / زیرنویس) با کدک، زبان و عنوان هر کدام
- تیک زدن هر استریم که می‌خواهید و استخراج جداگانه‌ی هر کدام
- خروجی‌ها در پوشه‌ی `Downloads/MKVExtractor` ذخیره می‌شوند:
  - صدا → `.mka`
  - زیرنویس متن → `.srt` / `.ass`
  - زیرنویس تصویری (PGS/DVB) → `.sup`
  - ویدیو → `.mkv`
- دکمه‌ی لغو در میانه‌ی کار
- بدون تغییر کیفیت (stream copy، بدون re-encode)

## پیش‌نیازهای ساخت
- Android Studio (Latest Koala یا جدیدتر)
- JDK 17 (Android Studio همراه خودش دارد)
- Android SDK 35

## مراحل ساخت
1. پوشه‌ی `MKVExtractor` را در Android Studio باز کنید (`File > Open`).
2. صبر کنید Gradle sync تمام شود (اولین بار کتابخانه‌ی ffmpeg-kit را دانلود می‌کند، حجم حدود 200MB).
3. از منو: `Build > Build Bundle(s)/APK(s) > Build APK(s)`.
4. APK آماده در `app/build/outputs/apk/debug/app-debug.apk` قرار می‌گیرد.
5. برای نسخه‌ی امضاشده (release): `Build > Generate Signed Bundle / APK`.

## اجرای مستقیم روی گوشی
1. در گوشی: `Settings > About Phone` → روی `Build Number` هفت بار بزنید تا Developer Options فعال شود.
2. `Developer Options > USB Debugging` را روشن کنید.
3. گوشی را با USB وصل کنید و در Android Studio دکمه‌ی `Run ▶` را بزنید.

## معماری کد
```
app/src/main/java/com/mkvextractor/app/
├── MainActivity.kt   → UI، انتخاب فایل، کپی به کش، اجرای استخراج
├── MkvParser.kt      → ffprobe (خواندن استریم‌ها) + ساخت دستور ffmpeg
├── Track.kt          → مدل داده‌ی هر استریم
└── TrackAdapter.kt   → آداپتور لیست استریم‌ها
```

## کتابخانه‌ی استفاده‌شده
- **FFmpegKit** (فورک نگهداری‌شده `dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.7`)
  API یکسان با `com.arthenica:ffmpeg-kit-full` قبلی دارد و روی Maven Central منتشر شده است.
  https://github.com/ffmpegkit-maintained/ffmpeg

## مجوزهای اندروید
- `READ_MEDIA_VIDEO` / `READ_MEDIA_AUDIO` (اندروید ۱۳+)
- `READ_EXTERNAL_STORAGE` (اندروید ≤ ۱۲)
- نوشتن خروجی در Downloads از طریق `MediaStore` یا دسترسی مستقیم (بسته به نسخه‌ی اندروید)

## نکته‌ها
- فایل ورودی برای اینکه ffmpeg بتواند بخواندش ابتدا در cache داخلی برنامه کپی می‌شود؛ پس برای فایل‌های خیلی بزرگ کمی حافظه‌ی خالی لازم است.
- زیرنویس‌های تصویری (مثل PGS) قابل تبدیل به srt نیستند؛ به همان فرمت `.sup` ذخیره می‌شوند.
