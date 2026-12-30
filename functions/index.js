const crypto = require("node:crypto");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { onRequest } = require("firebase-functions/v2/https");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-gliderma-d39a4cf5-7c70-41c6-8242-88b9efe479d7";
const GLIDER_DOMAIN = "@glider.top";
const OTP_TTL_MS = 10 * 60 * 1000;

const db = getFirestore(DATABASE_ID);

function sha256Base64(input) {
  return crypto.createHash("sha256").update(input, "utf8").digest("base64");
}

function timingSafeEqualBase64(a, b) {
  const bufA = Buffer.from(a || "", "utf8");
  const bufB = Buffer.from(b || "", "utf8");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function normalizeUsername(raw) {
  return String(raw || "")
    .trim()
    .toLowerCase()
    .replace(GLIDER_DOMAIN, "")
    .trim();
}

async function authenticateDevApp(req, res) {
  const appId = String(req.get("x-glider-app-id") || "").trim();
  const rawToken = String(req.get("x-glider-token") || "").trim();

  if (!appId || !rawToken) {
    res.status(401).json({ error: "Missing x-glider-app-id or x-glider-token header." });
    return null;
  }

  const snap = await db.collection("devApps").doc(appId).get();
  if (!snap.exists) {
    res.status(401).json({ error: "Unknown appId." });
    return null;
  }

  const devApp = snap.data();
  if (!devApp.active) {
    res.status(403).json({ error: "This app token is paused or revoked." });
    return null;
  }

  const incomingHash = sha256Base64(rawToken);
  if (!timingSafeEqualBase64(incomingHash, devApp.tokenHash)) {
    res.status(401).json({ error: "Invalid API token." });
    return null;
  }

  return { ref: snap.ref, data: devApp };
}

/**
 * POST /requestOtp
 * Headers: x-glider-app-id, x-glider-token
 * Body: { "email": "mdsumon@glider.top" }
 */
exports.requestOtp = onRequest({ cors: true }, async (req, res) => {
  if (req.method !== "POST") {
    return res.status(405).json({ error: "Use POST." });
  }

  try {
    const authApp = await authenticateDevApp(req, res);
    if (!authApp) return;

    const username = normalizeUsername(req.body?.email);
    if (!username) {
      return res.status(400).json({ error: "Provide a valid @glider.top email." });
    }

    const handleSnap = await db.collection("handles").doc(username).get();
    if (!handleSnap.exists) {
      return res.status(404).json({ error: `No mailbox found for ${username}${GLIDER_DOMAIN}.` });
    }

    const handle = handleSnap.data();
    const challengeId = `otp_${crypto.randomBytes(10).toString("hex")}`;
    const code = String(crypto.randomInt(100000, 1000000));
    const codeHash = sha256Base64(`${challengeId}:${code}`);
    const expiresAtMillis = Date.now() + OTP_TTL_MS;

    await db.collection("otpChallenges").doc(challengeId).set({
      ownerUid: handle.ownerUid,
      requesterUid: `devapp_${authApp.data.appId}`,
      targetEmail: handle.gliderEmail,
      appId: authApp.data.appId,
      appName: authApp.data.name,
      codeHash,
      expiresAtMillis,
      used: false,
      createdAt: FieldValue.serverTimestamp(),
    });

    const mailId = `msg_${crypto.randomBytes(10).toString("hex")}`;
    await db.collection("mail").doc(mailId).set({
      recipientUid: handle.ownerUid,
      senderUid: `devapp_${authApp.data.appId}`,
      recipientEmail: handle.gliderEmail,
      senderName: authApp.data.name,
      senderEmail: `verify@${authApp.data.appId.toLowerCase()}.glider.top`,
      senderColorHex: authApp.data.accentColorHex || 0xff0b63f6,
      subject: `Your verification code for ${authApp.data.name} is ${code}`,
      body:
        `Hi ${handle.displayName},\n\n` +
        `${authApp.data.name} requested a sign-in for ${handle.gliderEmail}.\n\n` +
        `6-Digit Verification Code: ${code}\n\n` +
        `This code expires in 10 minutes and works only once.`,
      category: "OTP",
      otpCode: code,
      appId: authApp.data.appId,
      appName: authApp.data.name,
      read: false,
      starred: false,
      createdAt: FieldValue.serverTimestamp(),
    });

    await authApp.ref.update({
      otpSentCount: FieldValue.increment(1),
      lastUsedAt: FieldValue.serverTimestamp(),
    });

    return res.status(200).json({
      ok: true,
      challengeId,
      email: handle.gliderEmail,
      expiresAtMillis,
    });
  } catch (err) {
    console.error("requestOtp error:", err);
    return res.status(500).json({ error: "Failed to send OTP." });
  }
});

/**
 * POST /verifyOtp
 * Headers: x-glider-app-id, x-glider-token
 * Body: { "email": "mdsumon@glider.top", "challengeId": "otp_...", "code": "482910" }
 */
exports.verifyOtp = onRequest({ cors: true }, async (req, res) => {
  if (req.method !== "POST") {
    return res.status(405).json({ error: "Use POST." });
  }

  try {
    const authApp = await authenticateDevApp(req, res);
    if (!authApp) return;

    const challengeId = String(req.body?.challengeId || "").trim();
    const code = String(req.body?.code || "").replace(/\D/g, "");
    const username = normalizeUsername(req.body?.email);

    if (!challengeId || code.length !== 6) {
      return res.status(400).json({ error: "Provide challengeId and 6-digit code." });
    }

    const challengeRef = db.collection("otpChallenges").doc(challengeId);
    const result = await db.runTransaction(async (tx) => {
      const snap = await tx.get(challengeRef);
      if (!snap.exists) return { status: 404, error: "Challenge not found." };

      const chal = snap.data();
      if (chal.appId !== authApp.data.appId) {
        return { status: 403, error: "Challenge does not belong to this app." };
      }
      if (username && chal.targetEmail !== `${username}${GLIDER_DOMAIN}`) {
        return { status: 400, error: "Email mismatch." };
      }
      if (chal.used) return { status: 409, error: "Code already used." };
      if (Date.now() > chal.expiresAtMillis) return { status: 410, error: "Code expired." };

      const candidateHash = sha256Base64(`${challengeId}:${code}`);
      if (!timingSafeEqualBase64(candidateHash, chal.codeHash)) {
        return { status: 401, error: "Incorrect 6-digit code." };
      }

      tx.update(challengeRef, { used: true });
      return {
        status: 200,
        body: {
          verified: true,
          email: chal.targetEmail,
          ownerUid: chal.ownerUid,
          appId: chal.appId,
          appName: chal.appName,
        },
      };
    });

    if (result.error) {
      return res.status(result.status).json({ error: result.error });
    }

    // Send real-time security confirmation to mailbox owner
    const mailId = `msg_${crypto.randomBytes(10).toString("hex")}`;
    await db.collection("mail").doc(mailId).set({
      recipientUid: result.body.ownerUid,
      senderUid: `devapp_${authApp.data.appId}`,
      recipientEmail: result.body.email,
      senderName: "Glider Security",
      senderEmail: "security@glider.top",
      senderColorHex: 0xff00897b,
      subject: `New sign-in to ${authApp.data.name} verified`,
      body:
        `${authApp.data.name} verified a 6-digit OTP login for ${result.body.email} using your API token.`,
      category: "SECURITY",
      appId: authApp.data.appId,
      appName: authApp.data.name,
      read: false,
      starred: false,
      createdAt: FieldValue.serverTimestamp(),
    });

    return res.status(200).json(result.body);
  } catch (err) {
    console.error("verifyOtp error:", err);
    return res.status(500).json({ error: "Failed to verify OTP." });
  }
});
