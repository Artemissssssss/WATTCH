
package com.wattch.app.navigation

/**
 * Routes for the appliance screens that sit on top of the Appliances tab.
 */
object ApplianceRoutes {
    const val ARG_ID = "id"
    const val NEW = "appliance/new"
    const val DETAIL = "appliance/{id}"
    const val EDIT = "appliance/{id}/edit"

    fun detail(key: String) = "appliance/$key"
    fun edit(key: String) = "appliance/$key/edit"
}
