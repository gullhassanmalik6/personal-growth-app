package com.ghm.personalgrowth

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import com.skydoves.colorpickerview.ColorPickerView
import com.skydoves.colorpickerview.listeners.ColorListener
import com.skydoves.colorpickerview.sliders.AlphaSlideBar
import com.skydoves.colorpickerview.sliders.BrightnessSlideBar

class CustomizationDialog(
    context: Context,
    private var onCustomize: (textColor: Int, textSize: Float, backgroundColor: Int, backgroundImage: Int?) -> Unit,
    private var onSaveOriginal: () -> Unit
) : Dialog(context) {

    private lateinit var textColorPicker: ColorPickerView
    private lateinit var textSizeSeekBar: SeekBar
    private lateinit var backgroundColorPicker: ColorPickerView
    private lateinit var textSizeValue: TextView
    private lateinit var textColorPreview: TextView
    private lateinit var backgroundColorPreview: TextView

    private var selectedTextColor: Int = Color.BLACK
    private var selectedTextSize: Float = 16f
    private var selectedBackgroundColor: Int = Color.WHITE
    private var selectedBackgroundImage: Int? = null

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Remove the title bar
        requestWindowFeature(Window.FEATURE_NO_TITLE)

        // Set the dialog to full screen
        window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)

        // Set the dialog content view
        setContentView(R.layout.dialog_customization)

        initializeViews()
        setupColorPickers()
        setupTextSizeSeekBar()
        setupButtons()
    }

    private fun initializeViews() {
        textColorPicker = findViewById(R.id.textColorPicker)
        textSizeSeekBar = findViewById(R.id.textSizeSeekBar)
        backgroundColorPicker = findViewById(R.id.backgroundColorPicker)
        textSizeValue = findViewById(R.id.textSizeValue)
        textColorPreview = findViewById(R.id.textColorPreview)
        backgroundColorPreview = findViewById(R.id.backgroundColorPreview)
    }

    private fun setupColorPickers() {
        // Enhanced text color picker with sliders
        textColorPicker.setColorListener(ColorListener { color, _ ->
            selectedTextColor = color
            textColorPreview.setTextColor(color)
            textColorPreview.text = "Text Color Preview"
        })

        // Add brightness slider for text color
        val brightnessSlideBar = BrightnessSlideBar(context)
        textColorPicker.attachBrightnessSlider(brightnessSlideBar)

        // Enhanced background color picker with sliders
        backgroundColorPicker.setColorListener(ColorListener { color, _ ->
            selectedBackgroundColor = color
            backgroundColorPreview.setBackgroundColor(color)
            backgroundColorPreview.text = "Background Preview"
        })

        // Add alpha slider for background color
        val alphaSlideBar = AlphaSlideBar(context)
        backgroundColorPicker.attachAlphaSlider(alphaSlideBar)
    }

    private fun setupTextSizeSeekBar() {
        textSizeSeekBar.max = 50 // Max 50sp
        textSizeSeekBar.progress = 16 // Default 16sp
        
        textSizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                selectedTextSize = progress.toFloat()
                textSizeValue.text = "${progress}sp"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        
        // Set initial value
        textSizeValue.text = "${textSizeSeekBar.progress}sp"
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.applyButton).setOnClickListener {
            onCustomize(selectedTextColor, selectedTextSize, selectedBackgroundColor, selectedBackgroundImage)
            dismiss()
        }

        findViewById<Button>(R.id.saveOriginalButton).setOnClickListener {
            onSaveOriginal()
            dismiss()
        }
    }
}