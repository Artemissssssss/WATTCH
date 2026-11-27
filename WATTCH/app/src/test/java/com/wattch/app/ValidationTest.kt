
package com.wattch.app

import com.wattch.app.data.DormInvites
import com.wattch.app.model.ApplianceCategory
import com.wattch.app.ui.screens.appliances.ApplianceValidation
import com.wattch.app.ui.screens.auth.AuthValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {

    companion object {
        private const val VALID_EMAIL = "test@example.com"
        private const val INVALID_EMAIL = "invalid-email"

        private const val VALID_NAME = "First Last"
        private const val INVALID_NAME = "First"

        private const val VALID_PASSWORD = "sample1234"
        private const val DIFFERENT_PASSWORD = "sample5678"

        private const val VALID_INVITE_CODE = "Z8KLKDFQ"
        private const val VALID_DORMITORY = "Sample Residence"
        private const val VALID_ROOM = "Room 1"
    }

    @Test
    fun emailValidation() {
        assertNull(AuthValidation.email(VALID_EMAIL))
        assertNotNull(AuthValidation.email(""))
        assertNotNull(AuthValidation.email(INVALID_EMAIL))
        assertNotNull(AuthValidation.email("invalid@"))
    }

    @Test
    fun nameAndPasswordValidation() {
        assertNull(AuthValidation.fullName(VALID_NAME))
        assertNotNull(AuthValidation.fullName(INVALID_NAME))
        assertNotNull(AuthValidation.fullName("First 123"))

        assertNull(AuthValidation.newPassword(VALID_PASSWORD))
        assertNotNull(AuthValidation.newPassword("short1"))
        assertNotNull(AuthValidation.newPassword("allletters"))

        assertNotNull(
            AuthValidation.confirmPassword(
                VALID_PASSWORD,
                DIFFERENT_PASSWORD
            )
        )

        assertNull(
            AuthValidation.confirmPassword(
                VALID_PASSWORD,
                VALID_PASSWORD
            )
        )
    }

    @Test
    fun dormInviteCodesAndRooms() {
        val invite = DormInvites.resolve(VALID_INVITE_CODE)

        assertNotNull(invite)
        assertEquals(VALID_ROOM, invite!!.room)

        val parsed = DormInvites.resolve(
            "$VALID_DORMITORY, $VALID_ROOM"
        )!!

        assertEquals(VALID_DORMITORY, parsed.dormitory)
        assertEquals(VALID_ROOM, parsed.room)

        assertNull(DormInvites.resolve(""))
        assertNull(DormInvites.resolve("!!!"))
    }

    @Test
    fun profileRoomNormalisation() {
        assertNull(AuthValidation.roomNumber("1"))
        assertNull(AuthValidation.roomNumber("rm 1"))
        assertNotNull(AuthValidation.roomNumber("abc"))

        assertEquals(
            "Room 1",
            AuthValidation.normalizeRoom("rm 1")
        )

        assertEquals(
            "Room 1",
            AuthValidation.normalizeRoom("1")
        )

        assertNull(AuthValidation.dormitoryName("Sample Hall"))
        assertNotNull(AuthValidation.dormitoryName("###"))
    }

    @Test
    fun applianceFieldValidation() {
        assertNull(ApplianceValidation.wattage("60"))
        assertNotNull(ApplianceValidation.wattage("0"))
        assertNotNull(ApplianceValidation.wattage("20001"))

        assertNull(ApplianceValidation.quantity("2"))
        assertNotNull(ApplianceValidation.quantity("100"))

        assertNull(ApplianceValidation.hours("2,5"))
        assertEquals(
            2.5,
            ApplianceValidation.parseHours("2,5")!!,
            0.0
        )

        assertNotNull(ApplianceValidation.hours("24.5"))
        assertNotNull(ApplianceValidation.hours("0"))

        assertNull(ApplianceValidation.days("31"))
        assertNotNull(ApplianceValidation.days("32"))

        assertNotNull(ApplianceValidation.category(null))
        assertNull(ApplianceValidation.category(ApplianceCategory.COOLING))

        assertEquals(
            ApplianceCategory.OTHER,
            ApplianceCategory.fromLabel("Charging")
        )
    }
}
