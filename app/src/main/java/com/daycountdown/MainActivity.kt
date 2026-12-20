package com.daycountdown

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private fun label(text: String) = TextView(this).apply {
        textSize = 18f
        this.text = text
        setPadding(0, (16 * resources.displayMetrics.density).toInt(), 0, 0)
    }

    private fun radioGroup(
        names: List<String>,
        idBase: Int,
        selected: Int,
        onPick: (Int) -> Unit
    ) = RadioGroup(this).apply {
        orientation = RadioGroup.VERTICAL
        names.forEachIndexed { i, name ->
            addView(RadioButton(this@MainActivity).apply {
                id = idBase + i
                text = name
                textSize = 18f
                isChecked = (i == selected)
            })
        }
        setOnCheckedChangeListener { _, checkedId ->
            onPick(checkedId - idBase)
            CountdownScheduler.apply(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()

        val info = TextView(this).apply {
            textSize = 18f
            text = "The countdown is running as a notification.\n\n" +
                "From 7 am it counts down your 17 waking hours to 12 am and can also count up the time " +
                "passed since 7 am. From 12 am to 7 am it counts down to the next morning. " +
                "It resets by itself every day.\n\n" +
                "If you swipe the notification away it comes straight back.\n\n" +
                "To see it on the lock screen, open Settings > Notifications > Notifications on lock screen " +
                "and choose to show all content."
        }

        val styleGroup = radioGroup(
            listOf("Clean bar", "Big percent", "Solid colour card", "Night blue"),
            100, CountdownScheduler.getStyle(this)
        ) { CountdownScheduler.setStyle(this, it) }

        val modeGroup = radioGroup(
            listOf(
                "Both: time left and time passed",
                "Countdown only (time left)",
                "Count-up only (time passed since 7 am)"
            ),
            200, CountdownScheduler.getMode(this)
        ) { CountdownScheduler.setMode(this, it) }

        val modeNote = TextView(this).apply {
            textSize = 14f
            text = "Between 12 am and 7 am only the countdown to morning is shown."
        }

        val refresh = Button(this).apply {
            text = "Restart countdown"
            setOnClickListener { CountdownScheduler.apply(this@MainActivity) }
        }

        setContentView(ScrollView(this).apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(pad, pad, pad, pad)
                addView(info)
                addView(label("Pick a style:"))
                addView(styleGroup)
                addView(label("What to show:"))
                addView(modeGroup)
                addView(modeNote)
                addView(refresh)
            })
        })

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else {
            CountdownScheduler.apply(this)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        CountdownScheduler.apply(this)
    }
}
