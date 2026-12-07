# TripDirect – Deployment Guide

## 1. Deploy the backend (Render, free tier)
1. Push the project to GitHub (`backend/`, `render.yaml` must be in the repo).
2. Render dashboard → **New → Blueprint** → pick the repo. It creates the `tripdirect-api`
   web service and a `tripdirect-db` Postgres database, and auto-generates `JWT_SECRET_KEY`.
3. When it is live, open `https://<your-service>.onrender.com/docs` and `/api/v1/health`.
4. Note the URL. (Free services sleep after inactivity; the first request can take ~30-60 s.)
   Avatar uploads use local disk, which is wiped on redeploy on the free plan; attach a
   persistent disk on `/app/uploads` or move to object storage before real users.
5. Optional: seed content with `python -m app.db_seed_social_content` (Render shell).

## 2. Point the app at the backend
Add to `local.properties` (not committed) or pass `-PPROD_BACKEND_URL=...`:
```
PROD_BACKEND_URL=https://<your-service>.onrender.com/
```
Debug builds still use the emulator/LAN URL; release builds use `PROD_BACKEND_URL` over HTTPS only.

## 3. Create a signing key (once, keep it safe - losing it blocks updates)
```
keytool -genkey -v -keystore tripdirect-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tripdirect
```
Copy `keystore.properties.example` to `keystore.properties` and fill it in. Never commit either file.

## 4. Build the release
```
./gradlew testDebugUnitTest      # run unit tests
./gradlew assembleRelease        # APK  -> app/build/outputs/apk/release/
./gradlew bundleRelease          # AAB  -> app/build/outputs/bundle/release/  (for Play Store)
```
Install the APK on a real phone and test login, AI planner, maps and trips against the live backend.

## 5. Publish
- **Quick share:** send the signed APK directly.
- **Google Play:** create a developer account (one-time US$25), upload the `.aab`, add
  screenshots, a short and full description, a privacy-policy URL, the content rating and
  data-safety forms, then submit for review.
- Restrict the Google Maps/Places API key to package `com.tripdirect` + your release SHA-1
  in Google Cloud Console.
