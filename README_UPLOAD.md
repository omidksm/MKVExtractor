# راهنمای آپلود فایل‌های تخت (بدون پوشه)

## مرحله ۱: ساختن فایل workflow
1. در مخزن گیت‌هاب: Add file -> Create new file
2. در کادر اسم فایل دقیقا بنویس:
   .github/workflows/build.yml
3. محتوای فایل flat_upload_build.yml را کامل کپی و در کادر بزرگ Paste کن
4. Commit changes

## مرحله ۲: آپلود بقیه فایل‌ها
1. برو به آدرس: https://github.com/omidksm/MKVExtractor/upload/main
2. هر ۱۹ فایل پوشه flat_upload را یکجا انتخاب و آپلود کن
3. Commit changes بزن

## مرحله ۳: بیلد
- تب Actions را باز کن؛ بیلد Build APK خودکار شروع می‌شود
- بعد از سبز شدن روی بیلد کلیک کن و از بخش Artifacts فایل MKVExtractor-APK را دانلود کن
