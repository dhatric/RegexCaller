package com.regexcaller.callblocker.util

import android.app.role.RoleManager
import android.content.Context

/**
 * Whether this app holds ROLE_CALL_SCREENING. The role lets RingBlock screen calls without
 * replacing the user's default Phone app. minSdk is 29, so RoleManager is always available.
 */
fun hasCallScreeningRole(context: Context): Boolean {
    val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
    return roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
        roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
}
