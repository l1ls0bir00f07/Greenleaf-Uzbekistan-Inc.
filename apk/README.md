# APK сборки Greenleaf

Сам файл `greenleaf-debug.apk` весит ~131 МБ (из-за встроенных карт Yandex MapKit для всех архитектур), поэтому GitHub не принимает его напрямую в обычный репозиторий (лимит — 100 МБ на файл).

## Как скачать готовый APK из GitHub

1. Откройте ваш репозиторий на GitHub.
2. Перейдите в раздел **Releases** (справа) → **Latest debug APK** и скачайте `greenleaf-debug.apk` в один клик прямо на телефон или ПК.
3. Либо откройте вкладку **Actions** → **Build APK** → выберите последний запуск → блок **Artifacts** → `greenleaf-debug-apk`.

Если нужно пересобрать APK вручную: **Actions** → **Build APK** → **Run workflow**.

> Необязательно: чтобы на картах в сборке с GitHub работал реальный ключ Yandex MapKit, добавьте его в настройках репозитория: **Settings → Secrets and variables → Actions → New repository secret** с именем `YANDEX_MAPKIT_API_KEY`.
