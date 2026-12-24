package com.hyouka56.contacts_flutter

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlin.concurrent.thread

private const val READ = 1
private const val WRITE = 2
private const val ADD = 3

class MainActivity : Activity() {
    private var all = listOf<Contact>()
    private var shown = listOf<Contact>()
    private var loading = true
    private var pendingDelete: Contact? = null

    private lateinit var search: EditText
    private lateinit var count: TextView
    private lateinit var list: ListView
    private lateinit var refresh: SwipeRefreshLayout
    private lateinit var state: FrameLayout

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = shown[position].id
        override fun getView(position: Int, convertView: View?, parent: ViewGroup) = row(shown[position])
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(layout())
        if (granted(Manifest.permission.READ_CONTACTS)) load()
        else requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), READ)
    }

    override fun onResume() {
        super.onResume()
        // Picks up access granted from system settings.
        if (::list.isInitialized && granted(Manifest.permission.READ_CONTACTS) && !loading) load()
    }

    private fun granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun layout(): View {
        search = EditText(this).apply {
            hint = "Search contacts or numbers"
            textSize = 15f
            isSingleLine = true
            setTextColor(Color.WHITE)
            setHintTextColor(Color.WHITE)
            background = fieldBackground()
            setPadding(dp(12), dp(16), dp(48), dp(16))
            compoundDrawablePadding = dp(12)
            val glass = getDrawable(R.drawable.ic_search)
            setCompoundDrawablesRelativeWithIntrinsicBounds(glass, null, null, null)
        }
        val clear = icon(R.drawable.ic_close).apply {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            visibility = View.GONE
            contentDescription = "Clear search"
            setOnClickListener { search.text.clear() }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, c: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, c: Int) = Unit
            override fun afterTextChanged(s: Editable) {
                clear.visibility = if (s.isEmpty()) View.GONE else View.VISIBLE
                filter()
            }
        })
        val searchBox = FrameLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), dp(20))
            addView(search, FrameLayout.LayoutParams(-1, -2))
            addView(clear, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.END or Gravity.CENTER_VERTICAL))
        }
        count = label("0", 13f, medium())
        val heading = LinearLayout(this).apply {
            setPadding(dp(22), 0, dp(22), dp(10))
            addView(label("ALL CONTACTS", 12f, bold()).apply { letterSpacing = 0.1f }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(count)
        }
        list = ListView(this).apply {
            divider = null
            clipToPadding = false
            setPadding(dp(16), 0, dp(16), dp(24))
            adapter = this@MainActivity.adapter
            setOnItemClickListener { _, _, position, _ -> details(shown[position]) }
            setOnItemLongClickListener { _, _, position, _ -> confirmDelete(shown[position]); true }
        }
        refresh = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(Color.WHITE)
            setProgressBackgroundColorSchemeColor(AVATAR)
            addView(list)
            setOnRefreshListener { load() }
        }
        state = FrameLayout(this)
        val body = FrameLayout(this).apply {
            addView(refresh)
            addView(state)
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label("Contacts", 28f, bold()).apply { setPadding(dp(16), dp(12), dp(16), dp(8)) })
            addView(searchBox)
            addView(heading)
            addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val add = icon(R.drawable.ic_add, Color.BLACK).apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = box(Color.WHITE, 16)
            contentDescription = "Add contact"
            setOnClickListener {
                startActivityForResult(Intent(context, AddContactActivity::class.java), ADD)
            }
        }
        return FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            fitsSystemWindows = true
            isFocusableInTouchMode = true
            addView(column)
            addView(add, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM or Gravity.END).apply {
                setMargins(0, 0, dp(16), dp(16))
            })
        }
    }

    private fun load() {
        loading = true
        if (all.isEmpty()) render()
        thread {
            val result = runCatching { contentResolver.loadContacts() }
            runOnUiThread {
                loading = false
                refresh.isRefreshing = false
                result.onSuccess { all = it }
                filter()
            }
        }
    }

    private fun filter() {
        val query = search.text.toString().trim().lowercase()
        val digits = query.replace(" ", "")
        shown = if (query.isEmpty()) all else all.filter { c ->
            c.name.lowercase().contains(query) || c.phones.any { it.replace(" ", "").contains(digits) }
        }
        render()
    }

    private fun render() {
        count.text = shown.size.toString()
        adapter.notifyDataSetChanged()
        state.removeAllViews()
        val searching = search.text.isNotBlank()
        when {
            !granted(Manifest.permission.READ_CONTACTS) -> empty(
                R.drawable.ic_contacts, "Contacts permission needed",
                "Allow contacts access to show the numbers saved on your phone.", retry = true,
            )
            loading && all.isEmpty() -> state.addView(ProgressBar(this), FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER))
            shown.isEmpty() -> empty(
                R.drawable.ic_person_search,
                if (searching) "No matching contacts" else "No contacts found",
                if (searching) "Try another name or phone number." else "Contacts saved on your phone will appear here.",
            )
        }
    }

    private fun empty(image: Int, title: String, message: String, retry: Boolean = false) {
        state.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(32), dp(32), dp(32))
            addView(icon(image), LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(label(title, 18f, bold()).apply { gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(8)) })
            addView(label(message, 14f).apply { gravity = Gravity.CENTER })
            if (retry) addView(Button(context, null, android.R.attr.borderlessButtonStyle).apply {
                text = "Try again"
                setOnClickListener { requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), READ) }
            }, LinearLayout.LayoutParams(-2, -2))
        }, FrameLayout.LayoutParams(-1, -1))
    }

    private fun row(contact: Contact): View {
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, 0, 0)
            addView(label(contact.name, 16f, medium()).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            val numbers = contact.phones.joinToString(" · ").ifEmpty { "No phone number" }
            addView(label(numbers, 13f).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
        }
        val content = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(72)
            setPadding(dp(6), dp(8), dp(6), dp(8))
            addView(avatar(contact.initials, 16f), LinearLayout.LayoutParams(dp(50), dp(50)))
            addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(content)
            addView(View(context).apply { setBackgroundColor(LINE) }, LinearLayout.LayoutParams(-1, 1).apply {
                marginStart = dp(76)
                marginEnd = dp(8)
            })
        }
    }

    private fun details(contact: Contact) {
        val dialog = Dialog(this, android.R.style.Theme_Material_Dialog)
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(16), dp(24), dp(28))
            addView(View(context).apply { background = box(BORDER, 10) }, LinearLayout.LayoutParams(dp(40), dp(4)))
            addView(avatar(contact.initials, 24f), LinearLayout.LayoutParams(dp(76), dp(76)).apply { topMargin = dp(24) })
            addView(label(contact.name, 23f, bold()).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(14), 0, dp(24))
            })
            addView(label("PHONE NUMBERS", 12f, bold()).apply { letterSpacing = 0.1f }, LinearLayout.LayoutParams(-1, -2))
            if (contact.phones.isEmpty()) {
                addView(label("No phone numbers saved", 14f).apply { setPadding(0, dp(26), 0, dp(18)) })
            }
            contact.phones.forEach { number ->
                addView(phoneRow(number), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            }
        }
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setContentView(ScrollView(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                val r = dp(28).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            addView(sheet)
        })
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.BOTTOM)
        }
        dialog.show()
        dialog.window?.setLayout(-1, -2)
    }

    private fun phoneRow(number: String) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = box(Color.BLACK, 14, LINE)
        setPadding(dp(16), dp(4), dp(4), dp(4))
        addView(label(number, 17f, medium()).apply { setTextIsSelectable(true) }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(icon(R.drawable.ic_phone).apply {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            contentDescription = "Call $number"
            setOnClickListener { dial(number) }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    /** Opens the number in the user's own dialer, falling back to any dialer. */
    private fun dial(number: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        for (app in listOf("com.tomas.phone", "com.dailer.phone", null)) {
            try {
                startActivity(Intent(intent).setPackage(app))
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
        toast("No phone app found")
    }

    private fun confirmDelete(contact: Contact) {
        val dialog = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Delete contact?")
            .setMessage("Delete ${contact.name} from your contacts? This cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                if (granted(Manifest.permission.WRITE_CONTACTS)) delete(contact)
                else {
                    pendingDelete = contact
                    requestPermissions(arrayOf(Manifest.permission.WRITE_CONTACTS), WRITE)
                }
            }
            .show()
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.rgb(255, 82, 82))
    }

    private fun delete(contact: Contact) {
        val deleted = runCatching { contentResolver.deleteContact(contact.id) }.getOrDefault(false)
        toast(if (deleted) "Deleted ${contact.name}" else "Could not delete contact. Try again.")
        load()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        val ok = results.firstOrNull() == PackageManager.PERMISSION_GRANTED
        if (requestCode == READ) {
            loading = false
            if (ok) load() else render()
        } else if (requestCode == WRITE) {
            val contact = pendingDelete ?: return
            pendingDelete = null
            if (ok) delete(contact) else toast("Allow contacts write access to delete contacts.")
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == ADD && resultCode == RESULT_OK) {
            toast("Contact saved")
            load()
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
