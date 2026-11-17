/**
 * Resonance Production Streaming Proxy (Cloud Run / Node.js Express)
 *
 * Security & Architecture:
 * 1. Verifies Firebase ID token on every request (`Authorization: Bearer <token>`).
 * 2. Checks Firestore `/songs/{songId}` to confirm `isPublished == true` (or caller has `admin === true` claim).
 * 3. Reads private Google Drive file ID exclusively from `/songSources/{songId}`.
 * 4. Streams audio bytes from Google Drive using a backend Service Account or OAuth2 client,
 *    supporting HTTP Range requests (`206 Partial Content`) for ExoPlayer seeking.
 *
 * Never expose Drive service account keys or private file IDs to the Android APK.
 */
const express = require("express");
const admin = require("firebase-admin");
const { getFirestore } = require("firebase-admin/firestore");
const { google } = require("googleapis");

admin.initializeApp();

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-resonanc-c1cc7e01-6239-406b-a478-dca03276f3cd";
const db = getFirestore(DATABASE_ID);

// Uses Google Application Default Credentials or GOOGLE_DRIVE_SERVICE_ACCOUNT_JSON env var on Cloud Run
function getDriveClient() {
  const credentialsJson = process.env.GOOGLE_DRIVE_SERVICE_ACCOUNT_JSON;
  const auth = credentialsJson
    ? new google.auth.GoogleAuth({
        credentials: JSON.parse(credentialsJson),
        scopes: ["https://www.googleapis.com/auth/drive.readonly"],
      })
    : new google.auth.GoogleAuth({
        scopes: ["https://www.googleapis.com/auth/drive.readonly"],
      });
  return google.drive({ version: "v3", auth });
}

const app = express();

app.get("/health", (_req, res) => {
  res.status(200).json({ status: "ok", service: "resonance-streaming-proxy" });
});

app.get("/api/stream/:songId", async (req, res) => {
  try {
    const authHeader = req.headers.authorization || "";
    const match = authHeader.match(/^Bearer\s+(.+)$/i);
    if (!match) {
      return res.status(401).json({ error: "Missing Firebase ID token" });
    }

    const decoded = await admin.auth().verifyIdToken(match[1]);
    const isAdmin = decoded.admin === true;
    const songId = String(req.params.songId || "").trim();
    const quality = String(req.query.quality || "HIGH").toUpperCase();

    if (!songId) {
      return res.status(400).json({ error: "Missing songId" });
    }

    const songSnap = await db.collection("songs").doc(songId).get();
    if (!songSnap.exists) {
      return res.status(404).json({ error: "Song not found" });
    }
    const songData = songSnap.data() || {};
    if (!songData.isPublished && !isAdmin) {
      return res.status(403).json({ error: "Composition is not published" });
    }

    const sourceSnap = await db.collection("songSources").doc(songId).get();
    if (!sourceSnap.exists) {
      return res.status(404).json({ error: "Audio source missing" });
    }
    const sourceData = sourceSnap.data() || {};
    let fileId = sourceData.driveFileId;
    if (quality === "LOW" && sourceData.lowQualityFileId) {
      fileId = sourceData.lowQualityFileId;
    } else if (quality === "MEDIUM" && sourceData.mediumQualityFileId) {
      fileId = sourceData.mediumQualityFileId;
    } else if (quality === "HIGH" && sourceData.highQualityFileId) {
      fileId = sourceData.highQualityFileId;
    }

    if (!fileId) {
      return res.status(404).json({ error: "Drive file ID unavailable" });
    }

    const drive = getDriveClient();
    const meta = await drive.files.get({
      fileId,
      fields: "size,mimeType,name",
      supportsAllDrives: true,
    });

    const totalSize = Number(meta.data.size || 0);
    const contentType = meta.data.mimeType || "audio/mpeg";
    const rangeHeader = req.headers.range;

    if (rangeHeader && totalSize > 0) {
      const parts = rangeHeader.replace(/bytes=/, "").split("-");
      const start = parseInt(parts[0], 10) || 0;
      const end = parts[1] ? Math.min(parseInt(parts[1], 10), totalSize - 1) : totalSize - 1;
      const chunkSize = end - start + 1;

      const streamResp = await drive.files.get(
        { fileId, alt: "media", supportsAllDrives: true },
        {
          responseType: "stream",
          headers: { Range: `bytes=${start}-${end}` },
        }
      );

      res.writeHead(206, {
        "Content-Range": `bytes ${start}-${end}/${totalSize}`,
        "Accept-Ranges": "bytes",
        "Content-Length": chunkSize,
        "Content-Type": contentType,
        "Cache-Control": "private, max-age=300",
      });
      streamResp.data.pipe(res);
    } else {
      const streamResp = await drive.files.get(
        { fileId, alt: "media", supportsAllDrives: true },
        { responseType: "stream" }
      );
      const headers = {
        "Accept-Ranges": "bytes",
        "Content-Type": contentType,
        "Cache-Control": "private, max-age=300",
      };
      if (totalSize > 0) headers["Content-Length"] = totalSize;
      res.writeHead(200, headers);
      streamResp.data.pipe(res);
    }
  } catch (err) {
    console.error("Stream proxy error:", err);
    if (!res.headersSent) {
      res.status(500).json({ error: "Unable to stream composition" });
    }
  }
});

const port = process.env.PORT || 8080;
app.listen(port, () => {
  console.log(`Resonance streaming proxy listening on port ${port}`);
});
