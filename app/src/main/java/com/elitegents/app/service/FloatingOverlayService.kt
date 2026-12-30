package com.elitegents.app.service

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.elitegents.app.ElitegentsApplication
import com.elitegents.app.MainActivity

class FloatingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var panelView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = false

    override fun onCreate() {
        super.onCreate()
        AgentForegroundService.ensureChannels(this)
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                OVERLAY_NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(OVERLAY_NOTIF_ID, notification)
        }

        attachOverlay()
    }

    private fun buildForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, AgentForegroundService.CHANNEL_AGENTS)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Elitegents Overlay Active")
            .setContentText("Tap the floating bubble to issue offline agent commands")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun attachOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 260
        }
        layoutParams = params

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        val bubble = TextView(this).apply {
            text = "EG"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(34, 28, 34, 28)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#5B3DF5"))
                setStroke(4, Color.parseColor("#00E5D1"))
            }
        }

        val panel = buildQuickCommandPanel()
        panel.visibility = View.GONE
        panelView = panel

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    windowManager?.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel(params, container)
                    true
                }
                else -> false
            }
        }

        container.addView(bubble)
        container.addView(panel)
        rootView = container
        windowManager?.addView(container, params)
    }

    private fun buildQuickCommandPanel(): LinearLayout {
        val app = application as ElitegentsApplication
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
            background = GradientDrawable().apply {
                cornerRadius = 42f
                setColor(Color.parseColor("#F0181528"))
                setStroke(2, Color.parseColor("#5B3DF5"))
            }

            val title = TextView(context).apply {
                text = "Elitegents Quick Run"
                setTextColor(Color.WHITE)
                textSize = 15f
                setPadding(0, 0, 0, 12)
            }
            addView(title)

            val input = EditText(context).apply {
                hint = "e.g., open camera, status..."
                setHintTextColor(Color.parseColor("#9E9CB5"))
                setTextColor(Color.WHITE)
                textSize = 14f
                minWidth = 520
                setPadding(20, 16, 20, 16)
                background = GradientDrawable().apply {
                    cornerRadius = 24f
                    setColor(Color.parseColor("#2A2642"))
                }
            }
            addView(input)

            val actionsRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 16, 0, 0)
            }

            val runBtn = Button(context).apply {
                text = "Run"
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 40f
                    setColor(Color.parseColor("#5B3DF5"))
                }
                setOnClickListener {
                    val cmd = input.text.toString().trim()
                    if (cmd.isNotEmpty()) {
                        app.executionEngine.submitQuickCommand(cmd)
                        input.setText("")
                        layoutParams?.let { lp -> rootView?.let { rv -> togglePanel(lp, rv) } }
                    }
                }
            }

            val stopBtn = Button(context).apply {
                text = "Stop All"
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 40f
                    setColor(Color.parseColor("#FF4B4B"))
                }
                setOnClickListener { app.executionEngine.emergencyStopAll() }
            }

            val openBtn = Button(context).apply {
                text = "Open App"
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 40f
                    setColor(Color.parseColor("#00A99D"))
                }
                setOnClickListener {
                    startActivity(
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    )
                    layoutParams?.let { lp -> rootView?.let { rv -> togglePanel(lp, rv) } }
                }
            }

            actionsRow.addView(runBtn)
            actionsRow.addView(stopBtn)
            actionsRow.addView(openBtn)
            addView(actionsRow)
        }
    }

    private fun togglePanel(params: WindowManager.LayoutParams, container: View) {
        isExpanded = !isExpanded
        panelView?.visibility = if (isExpanded) View.VISIBLE else View.GONE
        params.flags = if (isExpanded) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        windowManager?.updateViewLayout(container, params)
    }

    override fun onDestroy() {
        rootView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootView = null
        panelView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val OVERLAY_NOTIF_ID = 4102

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingOverlayService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FloatingOverlayService::class.java))
            }
        }
    }
}
