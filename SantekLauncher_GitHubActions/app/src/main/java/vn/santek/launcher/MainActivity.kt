package vn.santek.launcher

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Rect
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var sidebar: LinearLayout
    private lateinit var speedVal: TextView
    private lateinit var reverseBanner: TextView
    private lateinit var liveViewContainer: View

    private lateinit var btnP: Button
    private lateinit var btnR: Button
    private lateinit var btnN: Button
    private lateinit var btnD: Button

    private var currentGear = "P"

    private val canbusActions = listOf(
        "com.mtk.canbus.ACTION_UPDATE",
        "android.intent.action.CANBUS_DATA",
        "com.microntek.canbus.receive",
        "com.xyauto.canbus.DATA",
        "com.syu.canbus.DATA"
    )

    private val canbusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val extras = intent?.extras ?: return
            val speed = (extras.get("speed") as? Int)
                ?: (extras.get("vehicle_speed") as? Int)
                ?: 0
            val rawGear = (extras.get("gear") as? String)
                ?: (extras.get("gear_state") as? String)
                ?: currentGear

            runOnUiThread {
                updateSpeed(speed)
                updateGear(rawGear)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        setContentView(R.layout.activity_main)

        sidebar = findViewById(R.id.sidebar)
        speedVal = findViewById(R.id.speedVal)
        reverseBanner = findViewById(R.id.reverseBanner)
        liveViewContainer = findViewById(R.id.liveViewContainer)

        btnP = findViewById(R.id.gearP)
        btnR = findViewById(R.id.gearR)
        btnN = findViewById(R.id.gearN)
        btnD = findViewById(R.id.gearD)

        btnP.setOnClickListener { updateGear("P") }
        btnR.setOnClickListener { updateGear("R") }
        btnN.setOnClickListener { updateGear("N") }
        btnD.setOnClickListener { updateGear("D") }

        val tabMap = findViewById<Button>(R.id.tabMap)
        val tabYoutube = findViewById<Button>(R.id.tabYoutube)
        val tabCarplay = findViewById<Button>(R.id.tabCarplay)

        tabMap.setOnClickListener {
            highlightTab(tabMap, tabYoutube, tabCarplay)
            launchInRightPane("com.google.android.apps.maps")
        }
        tabYoutube.setOnClickListener {
            highlightTab(tabYoutube, tabMap, tabCarplay)
            launchInRightPane("com.google.android.youtube")
        }
        tabCarplay.setOnClickListener {
            highlightTab(tabCarplay, tabMap, tabYoutube)
            launchCarlink()
        }

        findViewById<Button>(R.id.dockMap).setOnClickListener { tabMap.performClick() }
        findViewById<Button>(R.id.dockYoutube).setOnClickListener { tabYoutube.performClick() }
        findViewById<Button>(R.id.dockCarplay).setOnClickListener { tabCarplay.performClick() }
        findViewById<Button>(R.id.dockSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }

        updateGear("P")
        registerCanbusReceiver()
    }

    private fun highlightTab(active: Button, inactive1: Button, inactive2: Button) {
        active.setBackgroundColor(Color.parseColor("#0284C7"))
        inactive1.setBackgroundColor(Color.parseColor("#1E293B"))
        inactive2.setBackgroundColor(Color.parseColor("#1E293B"))
    }

    private fun updateSpeed(kmh: Int) {
        speedVal.text = kmh.coerceIn(0, 260).toString()
    }

    private fun updateGear(raw: String) {
        val next = when (raw.trim().uppercase()) {
            "P", "PARK", "1" -> "P"
            "R", "REVERSE", "2" -> "R"
            "N", "NEUTRAL", "3" -> "N"
            "D", "DRIVE", "4" -> "D"
            else -> currentGear
        }

        val prev = currentGear
        currentGear = next

        val defaultColor = Color.parseColor("#1E293B")
        val activeColor = Color.parseColor("#0284C7")
        val reverseColor = Color.parseColor("#DC2626")

        btnP.setBackgroundColor(if (next == "P") activeColor else defaultColor)
        btnN.setBackgroundColor(if (next == "N") activeColor else defaultColor)
        btnD.setBackgroundColor(if (next == "D") activeColor else defaultColor)
        btnR.setBackgroundColor(if (next == "R") reverseColor else defaultColor)

        if (next == "R") {
            reverseBanner.visibility = View.VISIBLE
            sidebar.setBackgroundColor(Color.parseColor("#2A0A0A"))
            if (prev == "D") {
                playReverseSound()
            }
        } else {
            reverseBanner.visibility = View.GONE
            sidebar.setBackgroundColor(Color.parseColor("#0F1726"))
        }
    }

    private fun playReverseSound() {
        val resId = resources.getIdentifier("so_lui", "raw", packageName)
        if (resId != 0) {
            try {
                val mp = MediaPlayer.create(this, resId)
                mp?.setOnCompletionListener { it.release() }
                mp?.start()
            } catch (_: Exception) {}
        }
    }

    private fun launchInRightPane(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val loc = IntArray(2)
        liveViewContainer.getLocationOnScreen(loc)
        val bounds = Rect(
            loc[0],
            loc[1],
            loc[0] + liveViewContainer.width,
            loc[1] + liveViewContainer.height
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && bounds.width() > 0 && bounds.height() > 0) {
                val options = ActivityOptions.makeBasic().setLaunchBounds(bounds)
                startActivity(intent, options.toBundle())
                return
            }
        } catch (_: Exception) {}
        startActivity(intent)
    }

    private fun launchCarlink() {
        val candidates = listOf(
            "com.carlink.app",
            "com.zjinnova.zlink",
            "cn.manstep.phonemirrorBox"
        )
        val pkg = candidates.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null }
        if (pkg != null) launchInRightPane(pkg)
    }

    private fun registerCanbusReceiver() {
        val filter = IntentFilter().apply {
            canbusActions.forEach { addAction(it) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(canbusReceiver, filter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(canbusReceiver, filter)
        }
    }

    private fun hideSystemBars() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
    }

    override fun onDestroy() {
        unregisterReceiver(canbusReceiver)
        super.onDestroy()
    }
}
