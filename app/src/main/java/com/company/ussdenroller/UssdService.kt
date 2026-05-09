package com.company.ussdenroller

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlin.random.Random

class UssdService : Service() {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var job: Job? = null

    // Updated callback: (index, success, failed, itemStatus, isSuccess, overallStatus)
    var onUpdate: ((Int, Int, Int, String?, Boolean?, String?) -> Unit)? = null
    var onFinished: (() -> Unit)? = null

    private var phoneList: List<String> = emptyList()
    private var selectedSimId: Int = -1
    private var isRunning = false

    inner class LocalBinder : Binder() {
        fun getService(): UssdService = this@UssdService
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = createNotification("Service started...")
        startForeground(1, notification)
        return START_STICKY
    }

    fun startProcessing(phones: List<String>, simId: Int) {
        if (isRunning) return
        this.phoneList = phones
        this.selectedSimId = simId
        isRunning = true
        
        job = serviceScope.launch {
            try {
                val processedPhones = LogRepository.getProcessedPhones(this@UssdService)
                var successCount = 0
                var failedCount = 0
                var sessionAttemptCount = 0

                for (index in phoneList.indices) {
                    val phone = phoneList[index]
                    val maskedPhone = maskPhone(phone)
                    
                    if (processedPhones.contains(phone)) {
                        onUpdate?.invoke(index, successCount, failedCount, "Skipped", null, "Processing ${index + 1}/${phoneList.size}")
                        continue
                    }

                    updateNotification("Processing ${index + 1}/${phoneList.size}: $maskedPhone")
                    onUpdate?.invoke(index, successCount, failedCount, "Processing...", null, "Processing ${index + 1}/${phoneList.size}")
                    
                    try {
                        RateLimiter.beforeNext(this@UssdService, 10)
                    } catch (e: Exception) {
                        break
                    }

                    var attempt = 0
                    var finalResponse = "Failed"
                    var isEnrolled = false

                    while (attempt < 2 && !isEnrolled) {
                        attempt++
                        val deferred = CompletableDeferred<Pair<String, Boolean>>()
                        UssdManager.dialUssd(this@UssdService, selectedSimId, phone) { res, _ ->
                            deferred.complete(Pair(res, true))
                        }
                        val (res, _) = deferred.await()
                        finalResponse = res
                        val norm = res.lowercase()
                        isEnrolled = norm.contains("successful") || norm.contains("already existed") || norm.contains("not enrolled")
                        if (!isEnrolled && attempt < 2) delay(3000)
                    }

                    val isActuallySuccess = finalResponse.lowercase().contains("successful")
                    if (isActuallySuccess) successCount++ else failedCount++

                    onUpdate?.invoke(index, successCount, failedCount, finalResponse, isActuallySuccess, "Processing ${index + 1}/${phoneList.size}")
                    
                    LogRepository.log(this@UssdService, phone, "*894*97*...", 
                        if (isActuallySuccess) "SUCCESS" else "FAILED", finalResponse)
                    
                    RateLimiter.recordResult(this@UssdService)
                    sessionAttemptCount++

                    if (sessionAttemptCount > 0 && sessionAttemptCount % 10 == 0 && index < phoneList.size - 1) {
                        val breakTime = Random.nextInt(8, 17)
                        for (i in breakTime downTo 1) {
                            updateNotification("Break: ${i}s remaining")
                            // Pass null for itemStatus so the last number's result isn't overwritten
                            onUpdate?.invoke(index, successCount, failedCount, null, null, "Break: ${i}s")
                            delay(1000)
                        }
                    }
                }
                updateNotification("Finished")
            } catch (e: Exception) {
                updateNotification("Interrupted: ${e.message}")
            } finally {
                isRunning = false
                onFinished?.invoke()
                stopForeground(true)
                stopSelf()
            }
        }
    }

    private fun maskPhone(phone: String): String {
        return if (phone.length >= 7) {
            phone.substring(0, 4) + "*****" + phone.substring(phone.length - 2)
        } else {
            phone
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                "USSD_SERVICE_CHANNEL",
                "USSD Enrollment Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun createNotification(content: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, "USSD_SERVICE_CHANNEL")
            .setContentTitle("Ussd Enroller Running")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(content: String) {
        val notification = createNotification(content)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        job?.cancel()
    }
}
