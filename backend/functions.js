/**
 * Cloud Functions v2 (Requires Firebase Blaze Plan)
 * 1. onPlayEventCreated: Safely increments playCount / playsToday / playsWeek / playsMonth on `/songs/{songId}`.
 * 2. onSongPublished: Broadcasts FCM notification to topic `new_releases` when a song transitions to published.
 */
const { onDocumentCreated, onDocumentWritten } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
const { FieldValue, getFirestore } = require("firebase-admin/firestore");

if (!admin.apps.length) {
  admin.initializeApp();
}

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-resonanc-c1cc7e01-6239-406b-a478-dca03276f3cd";

exports.onPlayEventCreated = onDocumentCreated(
  {
    document: "playEvents/{eventId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    const songId = data?.songId;
    if (!songId) return;

    const db = getFirestore(DATABASE_ID);
    await db
      .collection("songs")
      .doc(songId)
      .update({
        playCount: FieldValue.increment(1),
        playsToday: FieldValue.increment(1),
        playsWeek: FieldValue.increment(1),
        playsMonth: FieldValue.increment(1),
      });
  }
);

exports.onSongPublished = onDocumentWritten(
  {
    document: "songs/{songId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!after || after.isPublished !== true) return;
    if (before && before.isPublished === true) return;

    await admin.messaging().send({
      topic: "new_releases",
      notification: {
        title: "New Composition Released",
        body: `${after.title} by ${after.artistName} is now streaming on Resonance.`,
      },
      data: {
        songId: event.params.songId,
      },
    });
  }
);
