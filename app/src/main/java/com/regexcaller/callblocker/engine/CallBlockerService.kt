package com.regexcaller.callblocker.engine

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import com.regexcaller.callblocker.data.db.AppDatabase
import com.regexcaller.callblocker.data.db.BlockRule
import com.regexcaller.callblocker.data.model.BlockAction
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Screens incoming calls against the user's rules.
 *
 * onScreenCall runs on the main thread, so the lookup happens on a background dispatcher and
 * the response is sent asynchronously (allowed by the CallScreeningService contract). Every
 * path responds exactly once; on error or timeout the call is allowed through.
 */
class CallBlockerService : CallScreeningService() {

    companion object {
        private const val TAG = "CallBlockerService"

        /** Telecom gives screening apps ~5s; answer well before that. */
        private const val SCREENING_TIMEOUT_MS = 3_000L

        /** Real phone numbers are far shorter; bounds regex work on malformed handles. */
        private const val MAX_NUMBER_LENGTH = 32

        /**
         * Process-wide scope so bookkeeping (match counts) that runs after we respond is not
         * cancelled when Telecom unbinds and destroys the service.
         */
        private val scope = CoroutineScope(
            SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, e ->
                Log.e(TAG, "Unhandled error while screening", e)
            }
        )
    }

    override fun onScreenCall(callDetails: Call.Details) {
        val responded = AtomicBoolean(false)
        fun respondOnce(decision: Decision) {
            if (responded.compareAndSet(false, true)) {
                try {
                    respondToCall(callDetails, decision.toResponse())
                } catch (e: Exception) {
                    Log.e(TAG, "respondToCall failed", e)
                }
            }
        }

        // Only screen incoming calls; outgoing calls (API 29+) are always allowed.
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondOnce(Decision.ALLOW)
            return
        }

        val incomingNumber = callDetails.handle?.schemeSpecificPart?.trim().orEmpty()
            .take(MAX_NUMBER_LENGTH)
        if (incomingNumber.isBlank()) {
            respondOnce(Decision.ALLOW)
            return
        }

        scope.launch {
            try {
                // Run the lookup in its own job and only *await* it under the timeout: matching
                // is CPU-bound and not cancellable, but awaiting is, so we always answer in time.
                val lookup = async {
                    val rules = withContext(Dispatchers.IO) {
                        AppDatabase.getInstance(applicationContext)
                            .blockRuleDao()
                            .getEnabledRules()
                    }
                    PatternMatcher.findMatchingRule(incomingNumber, rules)
                }
                val matchingRule = withTimeoutOrNull(SCREENING_TIMEOUT_MS) { lookup.await() }
                if (matchingRule == null) lookup.cancel()
                val decision = decisionFor(matchingRule)
                respondOnce(decision)

                if (matchingRule != null && decision != Decision.ALLOW) {
                    withContext(Dispatchers.IO) {
                        AppDatabase.getInstance(applicationContext)
                            .blockRuleDao()
                            .incrementMatchCount(matchingRule.id)
                    }
                }
                Log.d(TAG, "Screened call: decision=$decision ruleId=${matchingRule?.id}")
            } catch (e: Exception) {
                Log.e(TAG, "Error while screening call; allowing", e)
                respondOnce(Decision.ALLOW)
            }
        }
    }

    private fun decisionFor(rule: BlockRule?): Decision =
        when (rule?.action?.trim()?.uppercase()) {
            BlockAction.BLOCK -> Decision.BLOCK
            BlockAction.SILENCE -> Decision.SILENCE
            else -> Decision.ALLOW
        }

    private enum class Decision { ALLOW, SILENCE, BLOCK }

    private fun Decision.toResponse(): CallResponse {
        val block = this == Decision.BLOCK
        return CallResponse.Builder()
            .setDisallowCall(block)
            .setRejectCall(block)
            .setSilenceCall(this == Decision.SILENCE)
            .setSkipCallLog(false)          // Always log so the user can review
            .setSkipNotification(block)     // Hide the missed-call notification only for blocks
            .build()
    }
}
