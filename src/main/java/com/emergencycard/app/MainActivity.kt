package com.emergencycard.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class MainActivity : AppCompatActivity() {

    private val boxes = mutableMapOf<String, TextInputEditText>()
    private lateinit var toggle: MaterialSwitch

    private val askPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { CardNotifier.show(this) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun params(top: Int = 0) =
        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top) }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun hideKeyboard() {
        currentFocus?.let {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(it.windowToken, 0)
            it.clearFocus()
        }
    }

    private fun saveFields() {
        val editor = CardNotifier.prefs(this).edit()
        boxes.forEach { (k, v) -> editor.putString(k, v.text?.toString() ?: "") }
        editor.putBoolean("enabled", toggle.isChecked).apply()
    }

    private fun outlinedButton(label: String, onClick: () -> Unit) =
        MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = label
            isAllCaps = false
            cornerRadius = dp(28)
            setOnClickListener { onClick() }
        }

    private fun setLockWallpaper() {
        val dm = resources.displayMetrics
        val bmp = WallpaperMaker.make(this, dm.widthPixels, dm.heightPixels)
        try {
            WallpaperManager.getInstance(this)
                .setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
            toast("Done. Lock your phone to see the card.")
        } catch (e: Exception) {
            toast("Couldn't set the lock screen wallpaper on this phone.")
        }
    }

    private fun openEmergencyInfo() {
        try {
            startActivity(Intent("android.settings.EDIT_EMERGENCY_INFO"))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
            } catch (e2: Exception) {
                toast("Open Settings > About phone > Emergency information.")
            }
        }
    }

    private fun openNotificationSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        } catch (e: Exception) {
            toast("Open Settings > Notifications.")
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = CardNotifier.prefs(this)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(24))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_logo)
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
        })
        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        titles.addView(TextView(this).apply {
            text = "Emergency Card"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        })
        titles.addView(TextView(this).apply {
            text = "Saved only on this phone."
            textSize = 13f
            alpha = 0.7f
        })
        header.addView(titles, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        column.addView(header, params(0))

        val fields = CardNotifier.FIELDS
        fields.forEachIndexed { i, (key, label) ->
            val layout = TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle).apply {
                hint = label
                val r = dp(12).toFloat()
                setBoxCornerRadii(r, r, r, r)
            }
            val edit = TextInputEditText(layout.context).apply {
                setText(prefs.getString(key, ""))
                inputType = if (key == "phone") InputType.TYPE_CLASS_PHONE
                else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                maxLines = 3
                setHorizontallyScrolling(false)
                imeOptions = if (i == fields.lastIndex) EditorInfo.IME_ACTION_DONE else EditorInfo.IME_ACTION_NEXT
                setOnEditorActionListener { _, actionId, _ ->
                    if (actionId == EditorInfo.IME_ACTION_DONE) { hideKeyboard(); true } else false
                }
            }
            layout.addView(edit)
            boxes[key] = edit
            column.addView(layout, params(if (i == 0) 24 else 12))
        }

        // Where the card is shown
        column.addView(TextView(this).apply {
            text = "Make it visible without unlocking"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }, params(28))

        column.addView(TextView(this).apply {
            text = "1. Lock screen wallpaper: the most reliable. Anyone can read it on the locked screen."
            textSize = 13f
            alpha = 0.8f
        }, params(8))
        column.addView(outlinedButton("Set card as lock screen wallpaper") {
            if (boxes.values.all { it.text.isNullOrBlank() }) {
                toast("Fill in your details first.")
            } else {
                hideKeyboard()
                saveFields()
                AlertDialog.Builder(this)
                    .setTitle("Set lock screen wallpaper?")
                    .setMessage("This replaces your current lock screen wallpaper with your emergency card. Anyone can read it without unlocking the phone.")
                    .setPositiveButton("Set it") { _, _ -> setLockWallpaper() }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)).apply { topMargin = dp(8) })

        column.addView(TextView(this).apply {
            text = "2. Phone's built-in Emergency information: paramedics are trained to check it from the Emergency button on the lock screen."
            textSize = 13f
            alpha = 0.8f
        }, params(20))
        column.addView(outlinedButton("Open phone's Emergency information") { openEmergencyInfo() },
            LinearLayout.LayoutParams(MATCH_PARENT, dp(52)).apply { topMargin = dp(8) })

        column.addView(TextView(this).apply {
            text = "3. Lock screen notification: depends on your phone's notification settings."
            textSize = 13f
            alpha = 0.8f
        }, params(20))

        toggle = MaterialSwitch(this).apply {
            text = "Show as notification"
            textSize = 16f
            isChecked = prefs.getBoolean("enabled", true)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val card = MaterialCardView(this, null, com.google.android.material.R.attr.materialCardViewOutlinedStyle).apply {
            radius = dp(12).toFloat()
            addView(toggle, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        column.addView(card, params(8))
        column.addView(outlinedButton("Notification settings") { openNotificationSettings() },
            LinearLayout.LayoutParams(MATCH_PARENT, dp(52)).apply { topMargin = dp(8) })

        val scroll = ScrollView(this).apply {
            addView(column)
            setOnTouchListener { _, e ->
                if (e.action == MotionEvent.ACTION_DOWN) hideKeyboard()
                false
            }
        }

        val save = MaterialButton(this).apply {
            text = "Save"
            textSize = 16f
            cornerRadius = dp(28)
            setOnClickListener {
                hideKeyboard()
                saveFields()
                if (!toggle.isChecked) {
                    CardNotifier.hide(this@MainActivity)
                } else if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    CardNotifier.show(this@MainActivity)
                }
                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show()
            }
        }
        val bar = LinearLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), dp(12))
            addView(save, LinearLayout.LayoutParams(MATCH_PARENT, dp(56)))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(bar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(root)
    }
}
