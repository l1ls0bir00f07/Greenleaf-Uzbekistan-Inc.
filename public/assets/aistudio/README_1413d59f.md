<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/a8ac6be2-b2e7-4c60-98e7-10d087705844

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.

## Telegram phone verification on Render

Set these Render environment variables for the backend service:

- `TELEGRAM_BOT_TOKEN`: token issued by BotFather.
- `TELEGRAM_BOT_USERNAME`: bot username without `@`.
- `TELEGRAM_WEBHOOK_SECRET`: a private random secret of 1–256 characters (letters, digits, `_`, or `-`).
- `FIREBASE_PROJECT_ID`: Firebase project ID used to validate app ID tokens.

After deploying, register the webhook using the Render backend URL and the same secret configured above:

```sh
curl -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
  --data-urlencode "url=https://YOUR-RENDER-SERVICE.onrender.com/api/v1/telegram/webhook" \
  --data-urlencode "secret_token=${TELEGRAM_WEBHOOK_SECRET}"
```

In the Android project's `.env`, set `GREENLEAF_BACKEND_BASE_URL` to the HTTPS Render service base URL and rebuild the app. Keep bot credentials only in Render's environment settings; never put them in the Android app.
