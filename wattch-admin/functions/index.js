const { setGlobalOptions } = require("firebase-functions");
const { defineSecret } = require("firebase-functions/params");
const { onCall, HttpsError } = require("firebase-functions/v2/https");

const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

setGlobalOptions({ maxInstances: 10 });

initializeApp();

const auth = getAuth();
const db = getFirestore();

const USERS_COLLECTION = "users";
const INVITES_COLLECTION = "householdInvites";

const SUPER_ADMIN_UID = "DUPkDWzX0dcvSnSqtOZ6aSG5XvB2";

// Firebase Web API key for password verification.
const firebaseWebApiKey = defineSecret("FIREBASE_WEB_API_KEY");

/* =========================================
   AUTHENTICATION HELPERS
========================================= */

function requireAuthentication(request) {
  if (!request.auth) {
    throw new HttpsError(
      "unauthenticated",
      "You must be logged in to perform this action.",
    );
  }

  return request.auth.uid;
}

function requireRecentLogin(request) {
  const authTime = request.auth?.token?.auth_time;

  if (!authTime) {
    throw new HttpsError(
      "unauthenticated",
      "Please log in again before continuing.",
    );
  }

  const elapsed = Math.floor(Date.now() / 1000) - authTime;

  if (elapsed < 0 || elapsed > 300) {
    throw new HttpsError(
      "failed-precondition",
      "For security, please log in again before performing this action.",
    );
  }
}

async function getUserProfile(uid) {
  const userRef = db.collection(USERS_COLLECTION).doc(uid);
  const snapshot = await userRef.get();

  if (!snapshot.exists) {
    throw new HttpsError("not-found", "User profile could not be found.");
  }

  return {
    ref: userRef,
    data: snapshot.data(),
  };
}

async function requireAdmin(uid) {
  const profile = await getUserProfile(uid);

  if (
    profile.data.role !== "admin" ||
    !profile.data.householdId ||
    profile.data.active === false ||
    profile.data.mustChangePassword === true
  ) {
    throw new HttpsError(
      "permission-denied",
      "Only an active household administrator can perform this action.",
    );
  }

  return profile;
}

async function requireSuperAdmin(uid) {
  const profile = await getUserProfile(uid);

  if (uid !== SUPER_ADMIN_UID || profile.data.role !== "superadmin") {
    throw new HttpsError(
      "permission-denied",
      "Only the Super Admin can perform this action.",
    );
  }

  return profile;
}

function validateString(value, fieldName, maxLength = 200) {
  if (
    typeof value !== "string" ||
    !value.trim() ||
    value.trim().length > maxLength
  ) {
    throw new HttpsError(
      "invalid-argument",
      `Please provide a valid ${fieldName}.`,
    );
  }

  return value.trim();
}

async function verifyHouseholdExists(householdId) {
  const snapshot = await db
    .collection(USERS_COLLECTION)
    .where("householdId", "==", householdId)
    .limit(1)
    .get();

  if (snapshot.empty) {
    throw new HttpsError("not-found", "The selected household does not exist.");
  }
}

/* =========================================
   ACCOUNT CLEANUP
========================================= */

async function deleteUserCompletely(uid) {
  const userRef = db.collection(USERS_COLLECTION).doc(uid);

  try {
    await auth.deleteUser(uid);
  } catch (error) {
    if (error.code !== "auth/user-not-found") {
      throw error;
    }
  }

  await db.recursiveDelete(userRef);
}

/* =========================================
   ONE-TIME SUPER ADMIN SETUP
========================================= */

exports.bootstrapSuperAdmin = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);

  if (uid !== SUPER_ADMIN_UID) {
    throw new HttpsError(
      "permission-denied",
      "You are not authorized to initialize the Super Admin account.",
    );
  }

  const userRef = db.collection(USERS_COLLECTION).doc(uid);
  const snapshot = await userRef.get();

  if (!snapshot.exists) {
    throw new HttpsError(
      "not-found",
      "Your user profile does not exist. Create the user profile before continuing.",
    );
  }

  const currentProfile = snapshot.data();

  if (currentProfile.role === "superadmin") {
    return {
      success: true,
      message: "Your account is already the Super Admin.",
    };
  }

  await userRef.update({
    role: "superadmin",
    superAdminInitializedAt: FieldValue.serverTimestamp(),
  });

  return {
    success: true,
    message: "Super Admin access initialized successfully.",
  };
});

/* =========================================
   LIST HOUSEHOLDS
========================================= */

exports.listHouseholds = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);
  await requireSuperAdmin(uid);

  const snapshot = await db.collection(USERS_COLLECTION).get();

  const households = new Map();

  snapshot.docs.forEach((document) => {
    const data = document.data();
    const householdId = data.householdId;

    if (!householdId) return;

    if (!households.has(householdId)) {
      households.set(householdId, {
        householdId,
        dormitory: data.dormitory || householdId,
        memberCount: 0,
      });
    }

    households.get(householdId).memberCount += 1;
  });

  return {
    success: true,
    households: Array.from(households.values()),
  };
});

/* =========================================
   LIST ADMINISTRATORS
========================================= */

exports.listAdministrators = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);
  await requireSuperAdmin(uid);

  const snapshot = await db
    .collection(USERS_COLLECTION)
    .where("role", "==", "admin")
    .get();

  const administrators = snapshot.docs.map((document) => {
    const data = document.data();

    return {
      uid: document.id,
      fullName: data.fullName || data.name || "",
      email: data.email || "",
      householdId: data.householdId || "",
      dormitory: data.dormitory || "",
    };
  });

  return {
    success: true,
    administrators,
  };
});

/* =========================================
   LIST HOUSEHOLD MEMBERS
========================================= */

exports.listHouseholdMembers = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);
  await requireSuperAdmin(uid);

  const householdId = validateString(request.data?.householdId, "household ID");

  const snapshot = await db
    .collection(USERS_COLLECTION)
    .where("householdId", "==", householdId)
    .where("role", "==", "member")
    .get();

  const members = snapshot.docs.map((document) => {
    const data = document.data();

    return {
      uid: document.id,
      fullName: data.fullName || data.name || "",
      email: data.email || "",
      householdId: data.householdId || "",
      dormitory: data.dormitory || "",
      room: data.room || "",
    };
  });

  return {
    success: true,
    members,
  };
});

/* =========================================
   CREATE ADMINISTRATOR
========================================= */

exports.createAdministrator = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);
  await requireSuperAdmin(uid);

  const fullName = validateString(request.data?.fullName, "full name");

  const email = validateString(request.data?.email, "email", 254).toLowerCase();

  const password = validateString(request.data?.password, "password", 128);

  const householdId = validateString(request.data?.householdId, "household ID");

  if (password.length < 8) {
    throw new HttpsError(
      "invalid-argument",
      "The administrator password must contain at least 8 characters.",
    );
  }

  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new HttpsError(
      "invalid-argument",
      "Please enter a valid email address.",
    );
  }

  await verifyHouseholdExists(householdId);

  let newUser = null;

  try {
    newUser = await auth.createUser({
      email,
      password,
      displayName: fullName,
      emailVerified: false,
    });

    await db.collection(USERS_COLLECTION).doc(newUser.uid).set({
      uid: newUser.uid,
      fullName,
      email,
      role: "admin",
      householdId,
      dormitory: "",
      room: "",

      // Force password change on first login.
      mustChangePassword: true,

      createdAt: FieldValue.serverTimestamp(),
      createdBy: uid,
    });
  } catch (error) {
    if (newUser) {
      await auth.deleteUser(newUser.uid).catch(() => {});
    }

    if (error instanceof HttpsError) {
      throw error;
    }

    if (error.code === "auth/email-already-exists") {
      throw new HttpsError(
        "already-exists",
        "An account with this email already exists.",
      );
    }

    throw new HttpsError(
      "internal",
      "Unable to create the administrator account.",
    );
  }

  return {
    success: true,
    uid: newUser.uid,
    message: "Administrator account created successfully.",
  };
});

/* =========================================
   PROMOTE MEMBER TO ADMIN
========================================= */

exports.promoteMemberToAdmin = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);
  await requireSuperAdmin(uid);

  const targetUid = validateString(
    request.data?.targetUid,
    "member account ID",
  );

  const targetProfile = await getUserProfile(targetUid);

  if (targetProfile.data.role !== "member") {
    throw new HttpsError(
      "failed-precondition",
      "Only regular members can be promoted.",
    );
  }

  if (!targetProfile.data.householdId) {
    throw new HttpsError(
      "failed-precondition",
      "This member does not have a valid household assignment.",
    );
  }

  await targetProfile.ref.update({
    role: "admin",
    mustChangePassword: false,
    promotedAt: FieldValue.serverTimestamp(),
    promotedBy: uid,
  });

  return {
    success: true,
    message: "Member successfully promoted to administrator.",
  };
});

/* =========================================
   REVOKE ADMIN ACCESS
========================================= */

exports.revokeAdministrator = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);
  await requireSuperAdmin(uid);

  const targetUid = validateString(
    request.data?.targetUid,
    "administrator account ID",
  );

  if (targetUid === SUPER_ADMIN_UID) {
    throw new HttpsError(
      "permission-denied",
      "The Super Admin account cannot be demoted.",
    );
  }

  if (targetUid === uid) {
    throw new HttpsError(
      "failed-precondition",
      "You cannot revoke your own Super Admin access.",
    );
  }

  const targetProfile = await getUserProfile(targetUid);

  if (targetProfile.data.role !== "admin") {
    throw new HttpsError(
      "failed-precondition",
      "The selected account is not an administrator.",
    );
  }

  await targetProfile.ref.update({
    role: "member",
    adminRevokedAt: FieldValue.serverTimestamp(),
    adminRevokedBy: uid,
  });

  return {
    success: true,
    message: "Administrator access revoked successfully.",
  };
});

/* =========================================
   DELETE OWN ACCOUNT
========================================= */

exports.deleteMyAccount = onCall(
  {
    enforceAppCheck: false,
  },
  async (request) => {
    const uid = requireAuthentication(request);
    requireRecentLogin(request);

    const profile = await getUserProfile(uid);

    if (profile.data.role === "superadmin") {
      throw new HttpsError(
        "permission-denied",
        "The Super Admin account cannot be deleted through this function.",
      );
    }

    const householdId = profile.data.householdId;

    if (!householdId) {
      throw new HttpsError(
        "failed-precondition",
        "Your account does not have a valid household assignment.",
      );
    }

    if (profile.data.role === "admin") {
      const householdSnapshot = await db
        .collection(USERS_COLLECTION)
        .where("householdId", "==", householdId)
        .get();

      const otherUsers = householdSnapshot.docs.filter(
        (document) => document.id !== uid,
      );

      if (otherUsers.length > 0) {
        throw new HttpsError(
          "failed-precondition",
          "You must transfer household ownership or remove all other members before deleting your account.",
        );
      }

      const invitationsSnapshot = await db
        .collection(INVITES_COLLECTION)
        .where("householdId", "==", householdId)
        .get();

      const batchLimit = 450;

      for (let i = 0; i < invitationsSnapshot.docs.length; i += batchLimit) {
        const batch = db.batch();

        invitationsSnapshot.docs
          .slice(i, i + batchLimit)
          .forEach((document) => {
            batch.delete(document.ref);
          });

        await batch.commit();
      }
    }

    await deleteUserCompletely(uid);

    return {
      success: true,
      message: "Your account has been deleted successfully.",
    };
  },
);

/* =========================================
   TRANSFER HOUSEHOLD OWNERSHIP
========================================= */

exports.transferHouseholdAdmin = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);

  const targetUid = request.data?.targetUid;

  if (typeof targetUid !== "string" || !targetUid.trim() || targetUid === uid) {
    throw new HttpsError(
      "invalid-argument",
      "Please select a valid household member.",
    );
  }

  const adminProfile = await requireAdmin(uid);
  const householdId = adminProfile.data.householdId;

  const adminRef = db.collection(USERS_COLLECTION).doc(uid);
  const targetRef = db.collection(USERS_COLLECTION).doc(targetUid);

  await db.runTransaction(async (transaction) => {
    const adminSnapshot = await transaction.get(adminRef);
    const targetSnapshot = await transaction.get(targetRef);

    if (!adminSnapshot.exists || !targetSnapshot.exists) {
      throw new HttpsError(
        "not-found",
        "The administrator or selected member could not be found.",
      );
    }

    const currentAdmin = adminSnapshot.data();
    const targetMember = targetSnapshot.data();

    if (
      currentAdmin.role !== "admin" ||
      currentAdmin.householdId !== householdId ||
      currentAdmin.mustChangePassword === true ||
      currentAdmin.active === false
    ) {
      throw new HttpsError(
        "permission-denied",
        "You are no longer authorized to manage this household.",
      );
    }

    if (
      targetMember.role !== "member" ||
      targetMember.householdId !== householdId
    ) {
      throw new HttpsError(
        "failed-precondition",
        "The selected account must be a member of your household.",
      );
    }

    transaction.update(targetRef, {
      role: "admin",
      mustChangePassword: false,
    });

    transaction.update(adminRef, {
      role: "member",
    });
  });

  return {
    success: true,
    message: "Household ownership transferred successfully.",
  };
});

/* =========================================
   ADMIN REMOVES A HOUSEHOLD MEMBER
========================================= */

exports.removeHouseholdMember = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);

  const targetUid = request.data?.targetUid;

  if (typeof targetUid !== "string" || !targetUid.trim() || targetUid === uid) {
    throw new HttpsError(
      "invalid-argument",
      "Please select a valid member account.",
    );
  }

  const adminProfile = await requireAdmin(uid);
  const householdId = adminProfile.data.householdId;

  const targetProfile = await getUserProfile(targetUid);

  if (
    targetProfile.data.role !== "member" ||
    targetProfile.data.householdId !== householdId
  ) {
    throw new HttpsError(
      "permission-denied",
      "You can only remove members belonging to your household.",
    );
  }

  await deleteUserCompletely(targetUid);

  return {
    success: true,
    message: "Household member removed successfully.",
  };
});

/* =========================================
   CHANGE ADMIN PASSWORD
========================================= */

exports.changeAdminPassword = onCall(
  {
    secrets: [firebaseWebApiKey],
  },
  async (request) => {
    const uid = requireAuthentication(request);

    const currentPassword = request.data?.currentPassword;
    const newPassword = request.data?.newPassword;

    if (
      typeof currentPassword !== "string" ||
      typeof newPassword !== "string" ||
      !currentPassword ||
      !newPassword
    ) {
      throw new HttpsError(
        "invalid-argument",
        "Please complete both password fields.",
      );
    }

    if (newPassword.length < 6) {
      throw new HttpsError(
        "invalid-argument",
        "Your new password must contain at least 6 characters.",
      );
    }

    if (currentPassword === newPassword) {
      throw new HttpsError(
        "invalid-argument",
        "Your new password must be different from your current password.",
      );
    }

    const userRecord = await auth.getUser(uid);

    if (!userRecord.email) {
      throw new HttpsError(
        "failed-precondition",
        "Your account does not have an email address.",
      );
    }

    const profile = await getUserProfile(uid);

    if (profile.data.role !== "admin" || profile.data.active === false) {
      throw new HttpsError(
        "permission-denied",
        "This operation is only available to active household administrators.",
      );
    }

    // Verify the current password through Firebase Authentication.
    const verificationResponse = await fetch(
      `https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${firebaseWebApiKey.value()}`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          email: userRecord.email,
          password: currentPassword,
          returnSecureToken: false,
        }),
      },
    );

    if (!verificationResponse.ok) {
      const verificationError = await verificationResponse.json();
      const errorCode = verificationError?.error?.message;

      if (
        errorCode === "INVALID_PASSWORD" ||
        errorCode === "INVALID_LOGIN_CREDENTIALS" ||
        errorCode === "EMAIL_NOT_FOUND"
      ) {
        throw new HttpsError(
          "unauthenticated",
          "Your current password is incorrect.",
        );
      }

      console.error("Password verification failed:", errorCode);

      throw new HttpsError(
        "internal",
        "Unable to verify your current password.",
      );
    }

    // Update Firebase Authentication password.
    await auth.updateUser(uid, {
      password: newPassword,
    });

    // Remove the first-login requirement.
    await profile.ref.update({
      mustChangePassword: false,
      passwordChangedAt: FieldValue.serverTimestamp(),
    });

    return {
      success: true,
      message: "Password updated successfully.",
    };
  },
);
