/**
 * One-time script to grant `{ admin: true }` Firebase Custom Claim to your studio owner account.
 * Run with GOOGLE_APPLICATION_CREDENTIALS pointing to your Firebase Admin SDK JSON (never commit it).
 *
 * Usage:
 *   GOOGLE_APPLICATION_CREDENTIALS=./service-account.json node setAdminClaim.js owner@example.com
 */
const admin = require("firebase-admin");

admin.initializeApp();

async function run() {
  const email = process.argv[2];
  if (!email) {
    console.error("Usage: node setAdminClaim.js <admin-email>");
    process.exit(1);
  }
  const user = await admin.auth().getUserByEmail(email);
  await admin.auth().setCustomUserClaims(user.uid, { admin: true });
  console.log(`Granted { admin: true } custom claim to ${email} (uid=${user.uid}).`);
  console.log("Have the user sign out and sign back in to refresh their ID token.");
}

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
