package com.thecrasho.crashflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.thecrasho.crashflow.databinding.ActivitySetupBinding

class SetupActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySetupBinding
    private lateinit var prefs: Prefs

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        Toast.makeText(
            this,
            if (granted) "Mic OK" else getString(R.string.need_mic),
            Toast.LENGTH_SHORT,
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)

        binding.apiKeyInput.setText(prefs.apiKey)
        binding.polishSwitch.isChecked = prefs.polish

        binding.saveButton.setOnClickListener {
            val key = binding.apiKeyInput.text?.toString().orEmpty().trim()
            if (key.isBlank()) {
                Toast.makeText(this, R.string.need_key, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.apiKey = key
            prefs.polish = binding.polishSwitch.isChecked
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        }

        binding.enableImeButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        binding.pickImeButton.setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        binding.micButton.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) {
                Toast.makeText(this, "Mic OK", Toast.LENGTH_SHORT).show()
            } else {
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
}
