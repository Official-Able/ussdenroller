package com.company.ussdenroller

import android.Manifest
import android.app.Dialog
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var spinnerSim: Spinner
    private lateinit var btnUpload: Button
    private lateinit var btnSingleEnroll: Button
    private lateinit var btnOneDrive: Button
    private lateinit var btnStart: Button
    private lateinit var btnPause: Button
    private lateinit var btnStop: Button
    private lateinit var txtStatus: TextView
    private lateinit var listResults: ListView
    private lateinit var layoutSummary: LinearLayout
    private lateinit var txtSuccessCount: TextView
    private lateinit var txtFailedCount: TextView

    private var phoneList: MutableList<String> = mutableListOf()
    private var selectedSimId: Int = -1
    
    private val results = mutableListOf<UssdResult>()
    private lateinit var resultAdapter: ResultAdapter

    private var ussdService: UssdService? = null
    private var isBound = false

    data class UssdResult(val phone: String, var status: String, var isSuccess: Boolean)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as UssdService.LocalBinder
            ussdService = binder.getService()
            isBound = true
            
            ussdService?.onUpdate = { index, success, failed, itemStatus, isSuccess, overallStatus ->
                runOnUiThread {
                    overallStatus?.let { txtStatus.text = it }
                    if (itemStatus != null && index < results.size) {
                        results[index].status = itemStatus
                        isSuccess?.let { results[index].isSuccess = it }
                        resultAdapter.notifyDataSetChanged()
                        listResults.smoothScrollToPosition(index)
                    }
                    txtSuccessCount.text = "Success: $success"
                    txtFailedCount.text = "Failed: $failed"
                }
            }
            
            ussdService?.onFinished = {
                runOnUiThread {
                    btnStart.isEnabled = true
                    btnPause.isEnabled = false
                    txtStatus.text = "Finished"
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            ussdService = null
        }
    }

    // ---------------- Pickers & Permissions ----------------

    private val csvPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                processLoadedFile(uri)
            }
        }

    private fun processLoadedFile(uri: Uri) {
        val loaded = CsvImporter.loadPhones(this, uri)
        phoneList.clear()
        phoneList.addAll(loaded)
        txtStatus.text = "Loaded ${phoneList.size} numbers"
        results.clear()
        phoneList.forEach { results.add(UssdResult(it, "Pending", false)) }
        resultAdapter.notifyDataSetChanged()
        layoutSummary.visibility = View.GONE
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_PHONE_STATE] == true) {
            setupSimSpinner()
        }
    }

    // ---------------- Lifecycle ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spinnerSim = findViewById(R.id.spinnerSim)
        btnUpload = findViewById(R.id.btnUpload)
        btnSingleEnroll = findViewById(R.id.btnSingleEnroll)
        btnOneDrive = findViewById(R.id.btnOneDrive)
        btnStart = findViewById(R.id.btnStart)
        btnPause = findViewById(R.id.btnPause)
        btnStop = findViewById(R.id.btnStop)
        txtStatus = findViewById(R.id.txtStatus)
        listResults = findViewById(R.id.listResults)
        layoutSummary = findViewById(R.id.layoutSummary)
        txtSuccessCount = findViewById(R.id.txtSuccessCount)
        txtFailedCount = findViewById(R.id.txtFailedCount)

        resultAdapter = ResultAdapter(this, results)
        listResults.adapter = resultAdapter

        checkAndRequestPermissions()
        setupSimSpinner()

        btnUpload.setOnClickListener { csvPicker.launch(arrayOf("text/*", "text/comma-separated-values")) }
        
        btnSingleEnroll.setOnClickListener {
            showSingleEnrollDialog()
        }

        btnOneDrive.setOnClickListener {
            // Placeholder for OneDrive picker
            Toast.makeText(this, "Opening OneDrive picker...", Toast.LENGTH_SHORT).show()
            simulateOneDriveSelection()
        }

        btnStart.setOnClickListener { startProcessing() }
        btnPause.setOnClickListener { togglePause() }
        btnStop.setOnClickListener { stopProcessing() }
    }

    private fun showSingleEnrollDialog() {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_single_enroll)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val txtDisplay = dialog.findViewById<TextView>(R.id.txtDisplayNumber)
        val btnEnroll = dialog.findViewById<Button>(R.id.btnEnrollNow)
        
        var currentInput = ""

        val keyIds = intArrayOf(
            R.id.key0, R.id.key1, R.id.key2, R.id.key3, R.id.key4,
            R.id.key5, R.id.key6, R.id.key7, R.id.key8, R.id.key9
        )

        for (id in keyIds) {
            dialog.findViewById<Button>(id).setOnClickListener {
                if (currentInput.length < 15) {
                    currentInput += (it as Button).text
                    txtDisplay.text = currentInput
                }
            }
        }

        dialog.findViewById<Button>(R.id.keyClear).setOnClickListener {
            currentInput = ""
            txtDisplay.text = ""
        }

        dialog.findViewById<Button>(R.id.keyDel).setOnClickListener {
            if (currentInput.isNotEmpty()) {
                currentInput = currentInput.substring(0, currentInput.length - 1)
                txtDisplay.text = currentInput
            }
        }

        btnEnroll.setOnClickListener {
            if (currentInput.length < 10) {
                Toast.makeText(this, "Please enter a valid number", Toast.LENGTH_SHORT).show()
            } else {
                enrollSingleNumber(currentInput)
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun enrollSingleNumber(number: String) {
        // Clear previous results and add this one
        phoneList.clear()
        phoneList.add(number)
        
        results.clear()
        results.add(UssdResult(number, "Pending...", false))
        resultAdapter.notifyDataSetChanged()
        
        txtStatus.text = "Ready to enroll single number"
        
        // Auto-start the process
        startProcessing()
    }

    private fun simulateOneDriveSelection() {
        // In the final version, this will call Microsoft Graph API
        txtStatus.text = "Fetching from OneDrive..."
        btnOneDrive.postDelayed({
            txtStatus.text = "File selected from OneDrive: staff_list.csv"
            Toast.makeText(this, "OneDrive file synced successfully", Toast.LENGTH_SHORT).show()
        }, 2000)
    }

    private fun checkAndRequestPermissions() {
        val perms = mutableListOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        
        if (perms.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) {
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    private fun setupSimSpinner() {
        val subs = UssdManager.getActiveSubscriptions(this)
        if (subs.isEmpty()) {
            txtStatus.text = "No SIM detected - check permissions"
            return
        }

        val labels = subs.mapIndexed { index, _ -> "SIM ${index + 1}" }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSim.adapter = adapter

        spinnerSim.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                selectedSimId = subs[pos]
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
        selectedSimId = subs[0]
        spinnerSim.isEnabled = subs.size > 1
    }

    private fun startProcessing() {
        if (phoneList.isEmpty() && !txtStatus.text.contains("OneDrive")) {
            Toast.makeText(this, "Select a CSV, OneDrive file, or enter a number", Toast.LENGTH_SHORT).show()
            return
        }

        RateLimiter.resetSession()
        btnStart.isEnabled = false
        btnPause.isEnabled = true
        btnPause.visibility = View.VISIBLE
        btnPause.text = "PAUSE"
        layoutSummary.visibility = View.VISIBLE
        
        val intent = Intent(this, UssdService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        
        txtStatus.postDelayed({
            ussdService?.startProcessing(phoneList, selectedSimId)
        }, 500)
    }

    private fun togglePause() {
        val paused = !RateLimiter.isPaused()
        RateLimiter.setPaused(paused)
        btnPause.text = if (paused) "RESUME" else "PAUSE"
        txtStatus.text = if (paused) "Paused" else "Running..."
    }

    private fun stopProcessing() {
        RateLimiter.stopManually()
        ussdService?.stopSelf()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        btnStart.isEnabled = true
        btnPause.isEnabled = false
        btnPause.visibility = View.GONE
        txtStatus.text = "Stopped"
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
    }

    private class ResultAdapter(context: Context, val list: List<UssdResult>) : 
        ArrayAdapter<UssdResult>(context, 0, list) {
        
        private fun maskPhone(phone: String): String {
            return if (phone.length >= 7) {
                phone.substring(0, 4) + "*****" + phone.substring(phone.length - 2)
            } else {
                phone
            }
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_2, parent, false)
            val item = getItem(position)
            view.findViewById<TextView>(android.R.id.text1).apply {
                text = maskPhone(item?.phone ?: "")
                setTextColor(ContextCompat.getColor(context, R.color.navy))
            }
            view.findViewById<TextView>(android.R.id.text2).apply {
                text = item?.status
                setTextColor(if (item?.isSuccess == true) android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.parseColor("#C62828"))
            }
            return view
        }
    }
}
