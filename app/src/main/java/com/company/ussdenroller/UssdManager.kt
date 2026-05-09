package com.company.ussdenroller

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

object UssdManager {

    /**
     * Returns available SIM subscription IDs (for dual-SIM phones)
     */
    fun getActiveSubscriptions(context: Context): List<Int> {
        val subManager =
            context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager

        val subs = subManager.activeSubscriptionInfoList ?: return emptyList()
        return subs.map { it.subscriptionId }
    }

    /**
     * Dial USSD on a specific SIM and return the network response.
     *
     * @param subscriptionId SIM to use
     * @param phone Phone number to enroll
     * @param callback (responseText, success)
     */
    fun dialUssd(
        context: Context,
        subscriptionId: Int,
        phone: String,
        callback: (String, Boolean) -> Unit
    ) {
        val ussdCode = "*894*97*$phone#"

        val baseTm =
            context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        val tmForSim = baseTm.createForSubscriptionId(subscriptionId)

        tmForSim.sendUssdRequest(
            ussdCode,
            object : TelephonyManager.UssdResponseCallback() {

                override fun onReceiveUssdResponse(
                    telephonyManager: TelephonyManager,
                    request: String,
                    response: CharSequence
                ) {
                    callback(response.toString(), true)
                }

                override fun onReceiveUssdResponseFailed(
                    telephonyManager: TelephonyManager,
                    request: String,
                    failureCode: Int
                ) {
                    callback("FAILED_CODE_$failureCode", false)
                }
            },
            Handler(Looper.getMainLooper())
        )
    }
}
