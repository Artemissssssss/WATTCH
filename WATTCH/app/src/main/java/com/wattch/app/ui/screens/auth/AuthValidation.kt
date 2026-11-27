
package com.wattch.app.ui.screens.auth

/**
 * Input validation shared by login, registration and password reset forms.
 */
object AuthValidation {

    private val emailRegex = Regex(
        "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)*\\.[A-Za-z]{2,}$"
    )

    fun fullName(value: String): String? {
        val text = value.trim()

        return when {
            text.isEmpty() -> "Enter your full name."
            text.length > 60 -> "Name is too long. Use 60 characters or fewer."
            !text.all {
                it.isLetter() || it == ' ' || it == '.' ||
                        it == '\'' || it == '-'
            } -> "Use letters only. Spaces, periods, hyphens and apostrophes are fine."
            text.split(Regex("\\s+")).size < 2 ->
                "Enter your first and last name."
            else -> null
        }
    }

    fun email(value: String): String? {
        val text = value.trim()

        return when {
            text.isEmpty() -> "Enter your email address."
            !emailRegex.matches(text) ->
                "That doesn't look like a valid email. Example: name@university.edu"
            else -> null
        }
    }

    fun loginPassword(value: String): String? =
        if (value.isEmpty()) "Enter your password." else null

    fun newPassword(value: String): String? = when {
        value.isEmpty() -> "Create a password."
        value.length < 8 -> "Use at least 8 characters."
        value.length > 64 -> "Use 64 characters or fewer."
        !value.any { it.isLetter() } || !value.any { it.isDigit() } ->
            "Include at least one letter and one number."
        else -> null
    }

    fun confirmPassword(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Re-enter your password to confirm it."
        confirm != password -> "Passwords don't match."
        else -> null
    }

    // NEW FIRESTORE INVITATION CODE VALIDATION
    fun dormCode(value: String): String? {
        val code = value.trim().uppercase()

        return when {
            code.isEmpty() ->
                "Enter your invitation code."

            !code.matches(Regex("^[A-Z0-9]{8}$")) ->
                "Enter a valid 8-character invitation code."

            else -> null
        }
    }

    private val roomRegex = Regex(
        "^(?:room|rm\\.?|#)?\\s*([A-Za-z]?\\d{1,4}[A-Za-z]?)$",
        RegexOption.IGNORE_CASE
    )

    fun dormitoryName(value: String): String? {
        val text = value.trim().replace(Regex("\\s+"), " ")

        return when {
            text.isEmpty() -> "Enter your dormitory name."
            text.length < 2 -> "Dormitory name is too short."
            text.length > 40 ->
                "Dormitory name is too long. Use 40 characters or fewer."
            !text.any { it.isLetter() } ->
                "Dormitory name needs at least one letter."
            !text.all {
                it.isLetterOrDigit() || it == ' ' || it == '.' ||
                        it == '\'' || it == '-' || it == '&'
            } ->
                "Use letters, numbers, spaces, periods, hyphens and apostrophes only."
            else -> null
        }
    }

    fun roomNumber(value: String): String? =
        if (value.isBlank()) {
            "Enter your room number."
        } else if (!roomRegex.matches(value.trim())) {
            "Enter a room number like 304 or Room 304."
        } else {
            null
        }

    /**
     * "304", "rm 304" and "Room 304" become "Room 304".
     */
    fun normalizeRoom(value: String): String {
        val number = roomRegex.matchEntire(value.trim())
            ?.groupValues?.get(1) ?: value.trim()

        return "Room ${number.uppercase()}"
    }

    fun terms(accepted: Boolean): String? =
        if (accepted) null
        else "You need to accept the Terms and Conditions to register."
}
