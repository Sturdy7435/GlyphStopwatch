package com.sudoplease.glyphstopwatch

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<View>(R.id.btn_open_glyph_tools).setOnClickListener {
            val activityName = if (com.nothing.ketchum.Common.is25111p()) {
                "com.nothing.thirdparty.matrix.toys.manager.AodToySelectActivity"
            } else {
                "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity"
            }
            try {
                val intent = Intent().apply {
                    component = ComponentName(
                        "com.nothing.thirdparty",
                        activityName
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed to open Glyph Toys: ${e.message}")
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "Could not open settings", Toast.LENGTH_SHORT).show()
                }
            }
        }

        findViewById<TextView>(R.id.version_text).text =
            getString(R.string.version, BuildConfig.VERSION_NAME)
    }
}