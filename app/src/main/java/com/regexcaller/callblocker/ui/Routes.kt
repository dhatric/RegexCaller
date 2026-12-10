package com.regexcaller.callblocker.ui

/** Navigation routes for the single-activity Compose app. */
object Routes {
    const val HOME = "home"
    const val ADD_RULE = "add_rule"
    const val ARG_RULE_ID = "id"
    const val EDIT_RULE = "edit_rule/{$ARG_RULE_ID}"
    const val TEST = "test"
    const val SETTINGS = "settings"
    const val ONBOARDING = "onboarding"

    fun editRule(id: Long) = "edit_rule/$id"
}
