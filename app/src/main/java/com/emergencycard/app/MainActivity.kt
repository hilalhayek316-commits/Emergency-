package com.emergencycard.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private val boxes = mutableMapOf<String, EditText>()

    private val askPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { CardNotifier.show(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = CardNotifier.prefs(this)
        val pad = (16 * resources.displayMetrics.density).toInt()

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        column.addView(TextView(this).apply {
            text = "Emergency Card"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
        })
        column.addView(TextView(this).apply {
            text = "Shown on your lock screen so anyone can help in an emergency. Saved only on this phone."
            setPadding(0, pad / 2, 0, pad / 2)
        })

        for ((key, label) in CardNotifier.FIELDS) {
            column.addView(TextView(this).apply {
                text = label
                setPadding(0, pad / 2, 0, 0)
            })
            val box = EditText(this).apply {
                setText(prefs.getString(key, ""))
                if (key == "phone") inputType = InputType.TYPE_CLASS_PHONE
            }
            boxes[key] = box
            column.addView(box)
        }

        val toggle = SwitchCompat(this).apply {
            text = "Show on lock screen"
            isChecked = prefs.getBoolean("enabled", true)
            setPadding(0, pad, 0, pad)
        }
        column.addView(toggle)

        column.addView(Button(this).apply {
            text = "Save"
            setOnClickListener {
                val editor = prefs.edit()
                boxes.forEach { (k, v) -> editor.putString(k, v.text.toString()) }
                editor.putBoolean("enabled", toggle.isChecked).apply()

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
        })

        column.addView(TextView(this).apply {
            text = "Tip: in Settings > Notifications > Lock screen, choose \"Show all notification content\" so the card is readable when locked."
            textSize = 12f
            setPadding(0, pad, 0, 0)
        })

        val scroll = ScrollView(this).apply { addView(column) }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }
        setContentView(scroll)
    }
}
