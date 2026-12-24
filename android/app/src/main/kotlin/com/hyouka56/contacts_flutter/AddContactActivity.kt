package com.hyouka56.contacts_flutter

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class AddContactActivity : Activity() {
    private lateinit var name: EditText
    private lateinit var phone: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val words = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        name = field("Name", R.drawable.ic_person, words, EditorInfo.IME_ACTION_NEXT).apply { id = 1 }
        phone = field("Phone number", R.drawable.ic_phone, InputType.TYPE_CLASS_PHONE, EditorInfo.IME_ACTION_DONE).apply {
            id = 2
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_DONE) save()
                false
            }
        }
        val bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(16), dp(4))
            addView(icon(R.drawable.ic_back).apply {
                setPadding(dp(12), dp(12), dp(12), dp(12))
                contentDescription = "Back"
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(label("New contact", 24f, bold()).apply { setPadding(dp(8), 0, 0, 0) })
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            addView(icon(R.drawable.ic_person_add).apply {
                setPadding(dp(18), dp(18), dp(18), dp(18))
                background = box(AVATAR, 100)
            }, LinearLayout.LayoutParams(dp(68), dp(68)))
            addView(label("Add to contacts", 22f, bold()).apply { setPadding(0, dp(20), 0, dp(8)) })
            addView(label("Enter a name and phone number. The contact will be saved to your phone.", 14f).apply {
                gravity = Gravity.CENTER
            })
            addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(28) })
            addView(phone, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        }
        val button = label("Save contact", 14f, medium()).apply {
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = box(Color.WHITE, 16)
            setOnClickListener { save() }
        }
        val footer = FrameLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), dp(16))
            addView(button, FrameLayout.LayoutParams(-1, dp(54)))
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            fitsSystemWindows = true
            addView(bar)
            addView(ScrollView(context).apply { addView(form) }, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(footer)
        })
    }

    private fun field(title: String, image: Int, type: Int, action: Int) = EditText(this).apply {
        hint = title
        inputType = type
        imeOptions = action
        setTextColor(Color.WHITE)
        setHintTextColor(Color.WHITE)
        background = fieldBackground()
        setPadding(dp(12), dp(16), dp(16), dp(16))
        compoundDrawablePadding = dp(12)
        setCompoundDrawablesRelativeWithIntrinsicBounds(getDrawable(image), null, null, null)
    }

    private fun save() {
        val fullName = name.text.toString().trim()
        val number = phone.text.toString().trim()
        if (fullName.isEmpty()) name.error = "Enter a name"
        if (number.isEmpty()) phone.error = "Enter a phone number"
        if (fullName.isEmpty() || number.isEmpty()) return
        if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_CONTACTS), 1)
            return
        }
        try {
            contentResolver.addContact(fullName, number)
            setResult(RESULT_OK)
            finish()
        } catch (_: Exception) {
            toast("Could not save contact. Check permission and try again.")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) save()
        else toast("Allow contacts write access to save this contact.")
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
