package com.sarotech.launcher.ui

import android.graphics.Color
import android.os.Bundle
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.sarotech.launcher.data.LauncherPrefs
import com.sarotech.launcher.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: LauncherPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = LauncherPrefs(this)

        // Load saved Accent Hex
        binding.etAccentHex.setText(prefs.accentHex)
        binding.btnApplyHex.setOnClickListener {
            val hex = binding.etAccentHex.text.toString().trim()
            try {
                Color.parseColor(hex)
                prefs.accentHex = hex
                Toast.makeText(this, "Accent saved: $hex", Toast.LENGTH_SHORT).show()
            } catch (e: IllegalArgumentException) {
                Toast.makeText(this, "Invalid Hex Code (e.g. #3B82F6)", Toast.LENGTH_SHORT).show()
            }
        }

        // Icon Color Saturation (0% to 200%)
        val currentSat = (prefs.globalSaturation * 100).toInt()
        binding.seekSaturation.progress = currentSat
        binding.tvSaturationLabel.text = "Icon Color Saturation: $currentSat%"

        binding.seekSaturation.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvSaturationLabel.text = "Icon Color Saturation: $progress%"
                prefs.globalSaturation = progress / 100f
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Animation Speed (50ms - 300ms mapped to slider)
        val currentMs = prefs.animDurationMs
        binding.seekAnimSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val ms = (progress.coerceAtLeast(1) * 18L)
                prefs.animDurationMs = ms
                binding.tvAnimSpeed.text = "Animation Duration: ${ms}ms"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        binding.tvAnimSpeed.text = "Animation Duration: ${currentMs}ms"
    }
}
