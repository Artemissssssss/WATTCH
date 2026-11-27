
package com.wattch.app.data

import android.content.Context
import android.util.Log
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class SessionUser(
    val fullName: String,
    val email: String,
    val dormitory: String,
    val room: String,
    val householdId: String = "",
    val role: String = "member"
) {
    val firstName: String
        get() = fullName.trim().split(' ').firstOrNull().orEmpty()

    val initials: String
        get() = fullName.trim()
            .split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
}

sealed interface AuthState {
    data object Checking : AuthState
    data object LoggedOut : AuthState
    data class LoggedIn(val user: SessionUser) : AuthState
}

sealed interface ChangePasswordResult {
    data object Success : ChangePasswordResult
    data object WrongCurrent : ChangePasswordResult
    data object SameAsCurrent : ChangePasswordResult
    data object NotSignedIn : ChangePasswordResult
}

enum class AuthField {
    NAME, EMAIL, PASSWORD, CODE, GENERAL
}

sealed interface AuthResult {
    data class Success(val user: SessionUser) : AuthResult
    data class Error(val field: AuthField, val message: String) : AuthResult
}

class AuthRepository(context: Context) {

    private val appContext = context.applicationContext
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private class InvalidInviteException(message: String) :
        Exception(message)

    private class DeactivatedAccountException :
        Exception(
            "Your account has been deactivated. Please contact your dormitory administrator."
        )

    private data class InviteAssignment(
        val dormitory: String,
        val room: String,
        val householdId: String
    )

    private val prefs = appContext.getSharedPreferences(
        "wattch_auth",
        Context.MODE_PRIVATE
    )

    private val _authState =
        MutableStateFlow<AuthState>(AuthState.Checking)

    val authState: StateFlow<AuthState> =
        _authState.asStateFlow()

    val currentUser: SessionUser?
        get() = (_authState.value as? AuthState.LoggedIn)?.user

    val rememberedEmail: String
        get() = prefs.getString("remembered_email", "").orEmpty()

    private fun isAccountActive(document: DocumentSnapshot): Boolean {
        return document.getBoolean("active") != false
    }

    private fun sessionUserFromDocument(
        document: DocumentSnapshot,
        email: String
    ): SessionUser {

        val storedRole = document.getString("role")

        return SessionUser(
            fullName = document.getString("fullName").orEmpty(),
            email = email,
            dormitory = document.getString("dormitory").orEmpty(),
            room = document.getString("room").orEmpty(),
            householdId = document.getString("householdId").orEmpty(),
            role = if (storedRole == "admin") "admin" else "member"
        )
    }

    // AUTOMATIC AUTHENTICATION STATE LISTENER
    private val authStateListener =
        FirebaseAuth.AuthStateListener { firebaseAuth ->

            val firebaseUser = firebaseAuth.currentUser

            if (firebaseUser == null || !firebaseUser.isEmailVerified) {

                _authState.value = AuthState.LoggedOut

            } else {

                val uid = firebaseUser.uid

                _authState.value = AuthState.Checking

                db.collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener { document ->

                        if (auth.currentUser?.uid != uid) {
                            return@addOnSuccessListener
                        }

                        if (!document.exists()) {
                            _authState.value = AuthState.LoggedOut
                            auth.signOut()
                            return@addOnSuccessListener
                        }

                        if (!isAccountActive(document)) {
                            _authState.value = AuthState.LoggedOut
                            auth.signOut()
                            return@addOnSuccessListener
                        }

                        val currentFirebaseUser = auth.currentUser

                        if (
                            currentFirebaseUser == null ||
                            !currentFirebaseUser.isEmailVerified
                        ) {
                            _authState.value = AuthState.LoggedOut
                            return@addOnSuccessListener
                        }

                        val user = sessionUserFromDocument(
                            document,
                            currentFirebaseUser.email.orEmpty()
                        )

                        _authState.value = AuthState.LoggedIn(user)
                    }
                    .addOnFailureListener { error ->

                        Log.e(
                            "AuthRepository",
                            "Failed to verify account status",
                            error
                        )

                        if (auth.currentUser?.uid == uid) {
                            _authState.value = AuthState.LoggedOut
                            auth.signOut()
                        }
                    }
            }
        }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    // REGISTER
    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        codeOrRoom: String
    ): AuthResult = withContext(Dispatchers.IO) {

        val normalizedEmail = email.trim().lowercase()
        val inviteCode = codeOrRoom.trim().uppercase()
        val cleanName = fullName.trim().replace(Regex("""\s+"""), " ")

        var createdUid: String? = null
        var profileCreated = false

        try {

            // 1. Create Firebase Authentication account.
            val result = auth.createUserWithEmailAndPassword(
                normalizedEmail,
                password
            ).await()

            val firebaseUser = result.user
                ?: return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Account creation failed."
                )

            createdUid = firebaseUser.uid

            val inviteRef = db.collection("householdInvites")
                .document(inviteCode)

            val userRef = db.collection("users")
                .document(firebaseUser.uid)

            // 2. Validate invitation and save profile atomically.
            val assignment = db.runTransaction { transaction ->

                val inviteSnapshot = transaction.get(inviteRef)

                if (!inviteSnapshot.exists()) {
                    throw InvalidInviteException(
                        "Invitation code does not exist. Please check your code."
                    )
                }

                // A missing used field is treated as unused.
                if (inviteSnapshot.getBoolean("used") == true) {
                    throw InvalidInviteException(
                        "This invitation code has already been used."
                    )
                }

                val expiresAt = inviteSnapshot.getTimestamp("expiresAt")

                if (expiresAt == null) {
                    throw InvalidInviteException(
                        "This invitation has no valid expiration date. Please ask your administrator for a new code."
                    )
                }

                if (expiresAt.toDate().time <= System.currentTimeMillis()) {
                    throw InvalidInviteException(
                        "This invitation code has expired. Please ask for a new one."
                    )
                }

                val householdId =
                    inviteSnapshot.getString("householdId").orEmpty()

                val dormitory =
                    inviteSnapshot.getString("dormitory").orEmpty()

                val room =
                    inviteSnapshot.getString("room").orEmpty()

                if (
                    householdId.isBlank() ||
                    dormitory.isBlank() ||
                    room.isBlank()
                ) {
                    throw InvalidInviteException(
                        "This invitation contains incomplete household information."
                    )
                }

                val userData = hashMapOf<String, Any>(
                    "uid" to firebaseUser.uid,
                    "fullName" to cleanName,
                    "email" to normalizedEmail,
                    "dormitory" to dormitory,
                    "room" to room,
                    "householdId" to householdId,
                    "role" to "member",
                    "active" to true,
                    "inviteCode" to inviteCode,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                transaction.set(userRef, userData)

                transaction.update(
                    inviteRef,
                    mapOf(
                        "used" to true,
                        "usedBy" to firebaseUser.uid,
                        "usedAt" to FieldValue.serverTimestamp()
                    )
                )

                InviteAssignment(
                    dormitory = dormitory,
                    room = room,
                    householdId = householdId
                )
            }.await()

            // Transaction succeeded.
            profileCreated = true

            val user = SessionUser(
                fullName = cleanName,
                email = normalizedEmail,
                dormitory = assignment.dormitory,
                room = assignment.room,
                householdId = assignment.householdId,
                role = "member"
            )

            // 3. Send verification email after saving the profile.
            try {

                firebaseUser.sendEmailVerification().await()

            } catch (emailError: Exception) {

                Log.e(
                    "AuthRepository",
                    "Verification email failed",
                    emailError
                )

                // Keep the account and profile.
                // The user can resend the verification email.
                return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Your account was created, but the verification email could not be sent. Please try resending it."
                )
            }

            // 4. Registration completed.
            auth.signOut()

            AuthResult.Success(user)

        } catch (e: CancellationException) {

            if (!profileCreated) {
                try {
                    if (
                        createdUid != null &&
                        auth.currentUser?.uid == createdUid
                    ) {
                        auth.currentUser?.delete()?.await()
                    }
                } catch (cleanupError: Exception) {
                    Log.e(
                        "AuthRepository",
                        "Failed to clean up incomplete account",
                        cleanupError
                    )
                }
            }

            auth.signOut()
            throw e

        } catch (e: Exception) {

            if (!profileCreated) {
                try {
                    if (
                        createdUid != null &&
                        auth.currentUser?.uid == createdUid
                    ) {
                        auth.currentUser?.delete()?.await()
                    }
                } catch (cleanupError: Exception) {
                    Log.e(
                        "AuthRepository",
                        "Failed to clean up incomplete account",
                        cleanupError
                    )
                }
            }

            auth.signOut()

            val invalidInvite = generateSequence(e as Throwable?) {
                it.cause
            }.filterIsInstance<InvalidInviteException>()
                .firstOrNull()

            if (invalidInvite != null) {
                return@withContext AuthResult.Error(
                    AuthField.CODE,
                    invalidInvite.message
                        ?: "Invalid invitation code."
                )
            }

            Log.e("AuthRepository", "Registration failed", e)

            AuthResult.Error(
                AuthField.GENERAL,
                friendlyError(e)
            )
        }
    }

    // LOGIN
    suspend fun login(
        email: String,
        password: String,
        rememberMe: Boolean
    ): AuthResult = withContext(Dispatchers.IO) {

        val normalizedEmail = email.trim().lowercase()

        try {

            val result = auth.signInWithEmailAndPassword(
                normalizedEmail,
                password
            ).await()

            val firebaseUser = result.user
                ?: return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Login failed."
                )

            firebaseUser.reload().await()

            val refreshedUser = auth.currentUser
                ?: return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Login session expired. Please try again."
                )

            if (!refreshedUser.isEmailVerified) {

                auth.signOut()

                return@withContext AuthResult.Error(
                    AuthField.EMAIL,
                    "Please verify your email before logging in. Check your inbox."
                )
            }

            val document = db.collection("users")
                .document(refreshedUser.uid)
                .get()
                .await()

            if (!document.exists()) {

                auth.signOut()

                return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Your account profile could not be found. Please contact support."
                )
            }

            if (!isAccountActive(document)) {

                auth.signOut()
                _authState.value = AuthState.LoggedOut

                return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Your account has been deactivated. Please contact your dormitory administrator."
                )
            }

            val user = sessionUserFromDocument(
                document,
                refreshedUser.email.orEmpty()
            )

            prefs.edit().apply {
                if (rememberMe) {
                    putString("remembered_email", normalizedEmail)
                } else {
                    remove("remembered_email")
                }
            }.apply()

            if (auth.currentUser?.uid != refreshedUser.uid) {
                return@withContext AuthResult.Error(
                    AuthField.GENERAL,
                    "Your login session changed. Please try again."
                )
            }

            _authState.value = AuthState.LoggedIn(user)

            AuthResult.Success(user)

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {

            auth.signOut()
            _authState.value = AuthState.LoggedOut

            Log.e("AuthRepository", "Login failed", e)

            AuthResult.Error(
                AuthField.EMAIL,
                friendlyError(e)
            )
        }
    }

    // RESEND EMAIL VERIFICATION
    suspend fun resendVerificationEmail(): AuthResult =
        withContext(Dispatchers.IO) {

            try {

                val firebaseUser = auth.currentUser
                    ?: return@withContext AuthResult.Error(
                        AuthField.GENERAL,
                        "Please register again or log in to resend the verification email."
                    )

                firebaseUser.reload().await()

                val refreshedUser = auth.currentUser
                    ?: return@withContext AuthResult.Error(
                        AuthField.GENERAL,
                        "Your session has expired."
                    )

                if (refreshedUser.isEmailVerified) {
                    return@withContext AuthResult.Error(
                        AuthField.EMAIL,
                        "Your email is already verified."
                    )
                }

                refreshedUser.sendEmailVerification().await()

                AuthResult.Success(
                    SessionUser(
                        fullName = "",
                        email = refreshedUser.email.orEmpty(),
                        dormitory = "",
                        room = ""
                    )
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e(
                    "AuthRepository",
                    "Failed to resend verification email",
                    e
                )

                AuthResult.Error(
                    AuthField.EMAIL,
                    friendlyError(e)
                )
            }
        }

    // CHECK EMAIL VERIFICATION
    suspend fun checkEmailVerification(): Boolean =
        withContext(Dispatchers.IO) {

            try {

                val firebaseUser = auth.currentUser
                    ?: return@withContext false

                firebaseUser.reload().await()

                val refreshedUser = auth.currentUser
                    ?: return@withContext false

                if (!refreshedUser.isEmailVerified) {
                    return@withContext false
                }

                val document = db.collection("users")
                    .document(refreshedUser.uid)
                    .get()
                    .await()

                if (!document.exists()) {
                    auth.signOut()
                    _authState.value = AuthState.LoggedOut
                    return@withContext false
                }

                if (!isAccountActive(document)) {
                    auth.signOut()
                    _authState.value = AuthState.LoggedOut
                    return@withContext false
                }

                val user = sessionUserFromDocument(
                    document,
                    refreshedUser.email.orEmpty()
                )

                _authState.value = AuthState.LoggedIn(user)

                true

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e(
                    "AuthRepository",
                    "Failed to check email verification",
                    e
                )

                false
            }
        }

    // PASSWORD RESET
    suspend fun resetPassword(
        email: String,
        newPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {

        val normalizedEmail = email.trim().lowercase()

        try {

            auth.sendPasswordResetEmail(normalizedEmail).await()

            AuthResult.Success(
                SessionUser("", normalizedEmail, "", "")
            )

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {

            Log.e("AuthRepository", "Password reset failed", e)

            AuthResult.Error(
                AuthField.EMAIL,
                friendlyError(e)
            )
        }
    }

    // CHANGE PASSWORD
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String
    ): ChangePasswordResult = withContext(Dispatchers.IO) {

        val firebaseUser = auth.currentUser
            ?: return@withContext ChangePasswordResult.NotSignedIn

        if (currentPassword == newPassword) {
            return@withContext ChangePasswordResult.SameAsCurrent
        }

        val email = firebaseUser.email
            ?: return@withContext ChangePasswordResult.NotSignedIn

        try {

            val credential = EmailAuthProvider.getCredential(
                email,
                currentPassword
            )

            firebaseUser.reauthenticate(credential).await()
            firebaseUser.updatePassword(newPassword).await()

            ChangePasswordResult.Success

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {

            Log.e("AuthRepository", "Change password failed", e)

            if (
                e is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ||
                e is com.google.firebase.auth.FirebaseAuthInvalidUserException
            ) {
                ChangePasswordResult.WrongCurrent
            } else {
                ChangePasswordResult.NotSignedIn
            }
        }
    }

    // LOGOUT
    fun logout() {
        auth.signOut()
        _authState.value = AuthState.LoggedOut
    }

    // FRIENDLY FIREBASE ERROR MESSAGES
    private fun friendlyError(e: Exception): String {

        return when (e) {

            is DeactivatedAccountException ->
                "Your account has been deactivated. Please contact your dormitory administrator."

            is com.google.firebase.auth.FirebaseAuthUserCollisionException ->
                "An account with this email already exists. Try logging in instead."

            is com.google.firebase.auth.FirebaseAuthInvalidUserException ->
                "No account found for this email."

            is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ->
                "Invalid email or password. Please check your details."

            is com.google.firebase.auth.FirebaseAuthWeakPasswordException ->
                "Your password is too weak. Choose a stronger password."

            is com.google.firebase.firestore.FirebaseFirestoreException -> {
                when (e.code) {
                    com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Permission denied by Firestore. Please check your database security rules."

                    com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ->
                        "Cannot connect to the server. Check your internet connection."

                    else -> e.localizedMessage
                        ?: "A database error occurred. Please try again."
                }
            }

            else -> e.localizedMessage
                ?: "Something went wrong. Please try again."
        }
    }
}
