/**
 * Resonance Production Streaming Proxy (Cloud Run / Node.js Express)
 *
 * Security & Credential Isolation Architecture:
 * 1. All private credentials (Firebase Admin SDK, Google Drive Service Account, Admin Allowlist)
 *    are read exclusively from server-side `process.env` or GCP Application Default Credentials.
 * 2. Verifies the caller's Firebase ID token (`Authorization: Bearer <token>`) on every protected route.
 * 3. Validates inputs strictly (alphanumeric IDs, valid byte ranges) and sets defensive headers.
 * 4. Reads private Google Drive file IDs exclusively from server-protected `/songSources/{songId}`.
 * 5. Never exposes Drive service account credentials, private file IDs, or admin allowlists to clients.
 */
const express = require("express");
const admin = require("firebase-admin");
const { getFirestore } = require("firebase-admin/firestore");
const { google } = require("googleapis");

function initializeFirebaseAdmin() {
  if (admin.apps.length) return;
  const firebaseCredJson = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
  if (firebaseCredJson && firebaseCredJson.trim()) {
    admin.initializeApp({
      credential: admin.credential.cert(JSON.parse(firebaseCredJson)),
    });
  } else {
    // Uses GCP Application Default Credentials on Cloud Run / Cloud Functions
    admin.initializeApp();
  }
}

initializeFirebaseAdmin();

const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "(default)";
const db = DATABASE_ID === "(default)" ? getFirestore() : getFirestore(DATABASE_ID);

const SAFE_DOC_ID_RE = /^[a-zA-Z0-9_-]{1,128}$/;
const ALLOWED_ORIGINS = new Set(
  String(process.env.ALLOWED_ORIGINS || "")
    .split(",")
    .map((v) => v.trim())
    .filter(Boolean)
);
const SERVER_ADMIN_EMAILS = new Set(
  String(process.env.ADMIN_EMAILS || "")
    .split(",")
    .map((v) => v.trim().toLowerCase())
    .filter(Boolean)
);

// Cached Google Drive client built strictly from server-side credentials
let cachedDriveClient = null;
function getDriveClient() {
  if (cachedDriveClient) return cachedDriveClient;
  const credentialsJson = process.env.GOOGLE_DRIVE_SERVICE_ACCOUNT_JSON;
  const auth =
    credentialsJson && credentialsJson.trim()
      ? new google.auth.GoogleAuth({
          credentials: JSON.parse(credentialsJson),
          scopes: ["https://www.googleapis.com/auth/drive.readonly"],
        })
      : new google.auth.GoogleAuth({
          scopes: ["https://www.googleapis.com/auth/drive.readonly"],
        });
  cachedDriveClient = google.drive({ version: "v3", auth });
  return cachedDriveClient;
}

async function resolveIsAdmin(decodedToken) {
  if (!decodedToken || !decodedToken.uid) return false;
  if (decodedToken.admin === true) return true;
  if (
    decodedToken.email_verified === true &&
    typeof decodedToken.email === "string" &&
    SERVER_ADMIN_EMAILS.has(decodedToken.email.trim().toLowerCase())
  ) {
    return true;
  }
  const adminSnap = await db.collection("admins").doc(decodedToken.uid).get();
  return adminSnap.exists;
}

async function requireFirebaseAuth(req, res, next) {
  try {
    const authHeader = String(req.headers.authorization || "");
    const match = authHeader.match(/^Bearer\s+([^\s]+)$/i);
    if (!match) {
      return res.status(401).json({ error: "Missing Firebase ID token" });
    }
    const decoded = await admin.auth().verifyIdToken(match[1], true);
    if (decoded.firebase && decoded.firebase.sign_in_provider === "anonymous") {
      return res.status(403).json({ error: "Signed-in Google account required" });
    }
    req.user = decoded;
    return next();
  } catch (_err) {
    return res.status(401).json({ error: "Invalid or expired authentication token" });
  }
}

const app = express();
app.disable("x-powered-by");

// Strict security headers and allowlisted CORS (never wildcard '*' on authenticated endpoints)
app.use((req, res, next) => {
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("Referrer-Policy", "no-referrer");
  const origin = req.headers.origin;
  if (origin && ALLOWED_ORIGINS.has(origin)) {
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
    res.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type, Range");
    res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
  }
  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }
  return next();
});

app.get("/health", (_req, res) => {
  res.setHeader("Cache-Control", "no-store");
  res.status(200).json({ status: "ok", service: "resonance-streaming-proxy" });
});

app.get("/api/admin/status", requireFirebaseAuth, async (req, res) => {
  try {
    const isAdmin = await resolveIsAdmin(req.user);
    res.setHeader("Cache-Control", "no-store");
    return res.status(200).json({ isAdmin });
  } catch (_err) {
    return res.status(500).json({ error: "Unable to verify admin status" });
  }
});

app.get("/api/stream/:songId", requireFirebaseAuth, async (req, res) => {
  try {
    const isAdmin = await resolveIsAdmin(req.user);
    const songId = String(req.params.songId || "").trim();
    const quality = String(req.query.quality || "HIGH").toUpperCase();

    if (!SAFE_DOC_ID_RE.test(songId)) {
      return res.status(400).json({ error: "Invalid songId" });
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

    if (!fileId || !SAFE_DOC_ID_RE.test(String(fileId))) {
      return res.status(404).json({ error: "Audio source unavailable" });
    }

    const drive = getDriveClient();
    const meta = await drive.files.get({
      fileId,
      fields: "size,mimeType",
      supportsAllDrives: true,
    });

    const totalSize = Number(meta.data.size || 0);
    const contentType = meta.data.mimeType || "audio/mpeg";
    const rangeHeader = req.headers.range;

    if (rangeHeader && totalSize > 0) {
      const rangeMatch = /^bytes=(\d*)-(\d*)$/.exec(String(rangeHeader).trim());
      if (!rangeMatch) {
        return res.status(416).json({ error: "Invalid Range header" });
      }
      const start = rangeMatch[1] ? parseInt(rangeMatch[1], 10) : 0;
      const end = rangeMatch[2]
        ? Math.min(parseInt(rangeMatch[2], 10), totalSize - 1)
        : totalSize - 1;
      if (Number.isNaN(start) || Number.isNaN(end) || start < 0 || start >= totalSize || end < start) {
        res.setHeader("Content-Range", `bytes */${totalSize}`);
        return res.status(416).end();
      }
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
        "Cache-Control": "private, no-store",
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
        "Cache-Control": "private, no-store",
      };
      if (totalSize > 0) headers["Content-Length"] = totalSize;
      res.writeHead(200, headers);
      streamResp.data.pipe(res);
    }
  } catch (err) {
    console.error("Stream proxy error:", err && err.code ? err.code : "INTERNAL_ERROR");
    if (!res.headersSent) {
      res.status(500).json({ error: "Unable to stream composition" });
    }
  }
});

const port = process.env.PORT || 8080;
app.listen(port, () => {
  console.log(`Resonance streaming proxy listening on port ${port}`);
});
