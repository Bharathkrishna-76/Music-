# Resonance Backend & Deployment Guide

## 1. Two Streaming Modes Explained
Resonance separates **Production Backend Mode** from **Public Drive-Link Testing Mode**:

1. **Production Backend Mode (Recommended for private original music)**:
   - Your MP3 files remain **private** in your Google Drive.
   - `/songSources/{songId}` in Firestore stores the Google Drive file IDs and is readable/writable **only by Admins** via `firestore.rules`.
   - The Cloud Run proxy (`server.js`) verifies the listener's Firebase Auth ID token, checks that `songs/{songId}.isPublished == true`, fetches the audio bytes from Google Drive using a backend Service Account, and forwards HTTP `206 Partial Content` range responses to Media3 ExoPlayer.
   - Public users and the Android APK never see private Drive links, Drive IDs, or OAuth credentials.

2. **Public Drive-Link Testing Mode (Prototype / Spark testing only)**:
   - Allows immediate end-to-end streaming tests in the APK without deploying Cloud Run.
   - Requires the Admin to toggle **Public Drive-Link Testing Mode** in Admin Studio and mark individual tracks as `Public Test` with publicly shared Drive files (`Anyone with the link`).

## 2. Firebase Billing Note (Blaze Plan)
- Deploying Cloud Functions (`functions.js`) and Cloud Run (`server.js`) that call the external Google Drive API requires the **Firebase Blaze (Pay-as-you-go)** billing plan on your Google Cloud project (`gen-lang-client-0916654373`), which includes a generous monthly free tier.

## 3. Setup Steps
1. **Grant Admin Custom Claim**:
   ```bash
   cd backend && npm install
   GOOGLE_APPLICATION_CREDENTIALS=/path/to/service-account.json node setAdminClaim.js your-admin@gmail.com
   ```
   (Sign out and sign back in inside the Android app to refresh your ID token claims.)

2. **Deploy Production Streaming Proxy (Cloud Run)**:
   - Share your private Google Drive music folder (Read-only) with the Cloud Run service account email.
   - Deploy `server.js` to Cloud Run and paste the resulting `https://...run.app` URL into **Admin Studio -> Production Streaming Backend URL**.

3. **Deploy Firestore Rules**:
   ```bash
   firebase deploy --only firestore:rules
   ```

4. **Push Notifications (FCM)**:
   - Enable Firebase Cloud Messaging in the Firebase Console and deploy `onSongPublished` from `functions.js` to broadcast new releases to the `new_releases` topic.
