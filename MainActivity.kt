package com.velfincorp.lock

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.Locale

/**
 * Vel Fin Corp lock app screen.
 * LOCKED  : logo, red banner, EMI + late fee + total, UPI QR, "Pay with UPI app" and "Call" buttons.
 * UNLOCKED: friendly status card (+ small test details on test phones).
 */
class MainActivity : Activity() {

    companion object {
        @Volatile var visible = false
        @Volatile private var current: MainActivity? = null

        /** Called by the background sync the moment the server changes lock <-> unlock. */
        fun poke() {
            val a = current ?: return
            a.runOnUiThread { if (!a.isFinishing) a.refresh() }
        }

        private val NAVY = Color.parseColor("#0B2A4A")
        private val GOLD = Color.parseColor("#C9A24B")
        private val RED = Color.parseColor("#B3202A")
        private val GREEN = Color.parseColor("#1E7B45")
        private val CREAM = Color.parseColor("#FAF9F5")
        private val GREY = Color.parseColor("#5B6573")
    }

    private lateinit var scroll: ScrollView
    private lateinit var root: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val pollTask = Runnable { syncNow() }
    private var resumed = false
    private var qrText = ""
    private var qrBitmap: Bitmap? = null

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setPadding(dp(20), dp(28), dp(20), dp(28))
        scroll = ScrollView(this)
        scroll.setBackgroundColor(CREAM)
        scroll.addView(root, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(scroll)

        if (Policy.isOwner(this)) {
            Policy.prepare(this)
            CheckinJobService.schedule(this)
        }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        visible = true
        current = this
        if (Policy.isLocked(this)) Notifier.clear(this)
        refresh()
        syncNow()
    }

    override fun onPause() {
        super.onPause()
        resumed = false
        visible = false
        if (current === this) current = null
        handler.removeCallbacks(pollTask)
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onBackPressed() {
        if (!Policy.isLocked(this)) super.onBackPressed()
    }

    /** Asks the server in the background, then redraws; repeats while this screen is open. */
    private fun syncNow() {
        handler.removeCallbacks(pollTask)
        val ctx = applicationContext
        Thread {
            try {
                Sync.run(ctx)
            } catch (e: Exception) {
                Policy.setNote(ctx, "Error: " + e.javaClass.simpleName)
            }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                refresh()
                if (resumed) handler.postDelayed(pollTask, Policy.pollSeconds(this) * 1000L)
            }
        }.start()
    }

    // ------------------------------------------------------------------ small view helpers

    private fun box(fill: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.cornerRadius = dp(radiusDp).toFloat()
        if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor)
        return g
    }

    private fun label(text: String, sp: Float, color: Int, bold: Boolean = false, serif: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = sp
        t.setTextColor(color)
        t.gravity = Gravity.CENTER
        val family = if (serif) "serif" else "sans-serif"
        t.typeface = Typeface.create(family, if (bold) Typeface.BOLD else Typeface.NORMAL)
        return t
    }

    private fun addView(v: View, topDp: Int = 0, widthMatch: Boolean = true) {
        val lp = LinearLayout.LayoutParams(
            if (widthMatch) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(topDp)
        root.addView(v, lp)
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER_HORIZONTAL
        c.setPadding(dp(18), dp(16), dp(18), dp(16))
        c.background = box(Color.WHITE, 16, GOLD, 1)
        return c
    }

    private fun bigButton(text: String, fill: Int, textColor: Int, stroke: Int = 0, action: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 17f
        b.setTextColor(textColor)
        b.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        b.background = box(fill, 14, stroke, if (stroke != 0) 2 else 0)
        b.minimumHeight = dp(54)
        b.setOnClickListener { action() }
        return b
    }

    private fun addLogo(heightDp: Int) {
        val iv = ImageView(this)
        iv.setImageResource(R.drawable.logo_full)
        iv.adjustViewBounds = true
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp))
        root.addView(iv, lp)
    }

    private fun fmtDate(iso: String): String {
        return try {
            val d = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10))
            java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(d!!)
        } catch (e: Exception) { iso }
    }

    private fun money(v: Int): String = "Rs " + String.format(Locale.US, "%,d", v)

    private fun makeQr(text: String): Bitmap? {
        if (text == qrText && qrBitmap != null) return qrBitmap
        return try {
            val hints = HashMap<EncodeHintType, Any>()
            hints[EncodeHintType.MARGIN] = 1
            hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.M
            val size = 520
            val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
            val px = IntArray(size * size)
            for (y in 0 until size) for (x in 0 until size) px[y * size + x] = if (m.get(x, y)) NAVY else Color.WHITE
            val bmp = Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
            qrText = text
            qrBitmap = bmp
            bmp
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------ actions

    private fun callSupport(phone: String) {
        try {
            val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            val pkg = Policy.dialerPackage(this)
            if (pkg != null) i.setPackage(pkg)
            Policy.allowLockTask(this)
            Policy.setAway(this)
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, "Please call $phone from another phone", Toast.LENGTH_LONG).show()
        }
    }

    private fun payWithUpi(url: String) {
        try {
            Policy.allowLockTask(this)
            val pm = packageManager
            val apps = pm.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse(url)), 0)
            if (apps.isEmpty()) {
                Toast.makeText(this, "No UPI app found. Scan the QR code from another phone.", Toast.LENGTH_LONG).show()
                return
            }
            val go = { pkg: String ->
                try {
                    val x = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    x.setPackage(pkg)
                    Policy.setAway(this)
                    startActivity(x)
                } catch (e: Exception) {
                    Toast.makeText(this, "Could not open that app", Toast.LENGTH_LONG).show()
                }
            }
            if (apps.size == 1) {
                go(apps[0].activityInfo.packageName)
            } else {
                val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("Pay with")
                    .setItems(names) { _, w -> go(apps[w].activityInfo.packageName) }
                    .show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open UPI", Toast.LENGTH_LONG).show()
        }
    }

    /** Customer typed the 6-digit offline code that the office read out. */
    private fun askCode() {
        val box = android.widget.EditText(this)
        box.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        box.hint = "6-digit code"
        box.textSize = 22f
        box.gravity = Gravity.CENTER
        AlertDialog.Builder(this)
            .setTitle("Unlock code")
            .setMessage("Enter the 6-digit code given by Vel Fin Corp after your payment.")
            .setView(box)
            .setPositiveButton("UNLOCK") { _, _ -> tryCode(box.text.toString().trim()) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun tryCode(code: String) {
        val now = System.currentTimeMillis()
        if (now < Policy.pinBlockedUntil(this)) {
            val mins = ((Policy.pinBlockedUntil(this) - now) / 60000L) + 1
            Toast.makeText(this, "Too many wrong codes. Try again after $mins minute(s).", Toast.LENGTH_LONG).show()
            return
        }
        val tok = Policy.token(this)
        val last = Policy.smsCtr(this)
        if (code.length == 6) {
            for (ctr in (last + 1)..(last + 30)) {
                if (Codes.pin(tok, "U", ctr) == code) {
                    Policy.setSmsCtr(this, ctr)
                    Policy.setPinFails(this, 0)
                    val app = applicationContext
                    Thread { try { Sync.sms(app, false) } catch (e: Throwable) { } }.start()
                    Toast.makeText(this, "Unlocked. Thank you!", Toast.LENGTH_LONG).show()
                    return
                }
            }
        }
        val fails = Policy.pinFails(this) + 1
        if (fails >= 5) {
            Policy.setPinFails(this, 0)
            Policy.setPinBlockedUntil(this, now + 10 * 60 * 1000L)
            Toast.makeText(this, "Wrong code 5 times. Locked for 10 minutes.", Toast.LENGTH_LONG).show()
        } else {
            Policy.setPinFails(this, fails)
            Toast.makeText(this, "Wrong code. " + (5 - fails) + " tries left.", Toast.LENGTH_LONG).show()
        }
    }

    /** "Message from Vel Fin Corp" box (sent from the website). */
    private fun addMessageCard() {
        val text = Policy.state(this)?.optJSONObject("alert")?.optString("text", "") ?: ""
        if (text.isEmpty()) return
        val c = card()
        c.addView(label("MESSAGE FROM VEL FIN CORP", 12f, GREY, bold = true))
        c.addView(label(text, 16f, Color.parseColor("#222B36")))
        addView(c, 14)
    }

    private fun confirmRelease() {
        AlertDialog.Builder(this)
            .setMessage("Remove Device Owner and all restrictions from this phone?")
            .setPositiveButton("YES, REMOVE") { _, _ ->
                try { stopLockTask() } catch (e: Exception) { }
                Policy.release(this)
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ------------------------------------------------------------------ screens

    fun refresh() {
        val owner = Policy.isOwner(this)
        val locked = owner && Policy.isLocked(this)
        root.removeAllViews()
        try {
            if (Build.VERSION.SDK_INT >= 27) {
                setShowWhenLocked(locked)
                setTurnScreenOn(locked)
            }
        } catch (e: Exception) { }

        if (!owner) {
            try { stopLockTask() } catch (e: Exception) { }
            addLogo(170)
            addView(label("This phone is not managed by Vel Fin Corp yet.", 17f, GREY), 16)
            return
        }

        if (locked) {
            showLocked()
            Policy.allowLockTask(this)
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
                try { startLockTask() } catch (e: Exception) { }
            }
        } else {
            try { stopLockTask() } catch (e: Exception) { }
            showUnlocked()
        }
    }

    private fun showLocked() {
        val st = Policy.state(this)
        val sc = st?.optJSONObject("screen")
        val support = st?.optString("support", "9486886293") ?: "9486886293"
        val vpa = st?.optString("upi", "velfincorp@sbi") ?: "velfincorp@sbi"
        val pay = sc?.optInt("pay_now", 0) ?: 0
        val loan = sc?.optString("loan", "") ?: ""

        addLogo(150)

        val banner = LinearLayout(this)
        banner.orientation = LinearLayout.VERTICAL
        banner.gravity = Gravity.CENTER
        banner.setPadding(dp(16), dp(14), dp(16), dp(14))
        banner.background = box(RED, 14)
        banner.addView(label("PHONE LOCKED", 24f, Color.WHITE, bold = true, serif = true))
        val late = sc?.optInt("overdue", 0) ?: 0
        banner.addView(label(
            if (late > 0) "EMI $late நாள் தாமதம் - அதனால் இந்த phone பூட்டப்பட்டுள்ளது" else "இந்த phone Vel Fin Corp-ஆல் பூட்டப்பட்டுள்ளது",
            14f, Color.parseColor("#FFE3E3")))
        addView(banner, 6)

        val amounts = card()
        val lines = sc?.optJSONArray("lines")
        if (lines != null && lines.length() > 0) {
            for (i in 0 until lines.length()) {
                amounts.addView(label(lines.optString(i), 16f, Color.parseColor("#222B36")), ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
        } else {
            amounts.addView(label("Please contact Vel Fin Corp to unlock this phone.", 16f, Color.parseColor("#222B36")))
        }
        if (pay > 0) {
            val line = View(this)
            line.setBackgroundColor(GOLD)
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
            lp.topMargin = dp(12)
            lp.bottomMargin = dp(10)
            amounts.addView(line, lp)
            amounts.addView(label("TOTAL TO PAY NOW", 13f, GREY, bold = true))
            amounts.addView(label(money(pay), 34f, NAVY, bold = true, serif = true))
        }
        addView(amounts, 14)

        if (pay > 0) {
            // exactly the same format as the borrower portal's QR (that one is known to work with the SBI account)
            var upi = "upi://pay?pa=" + Uri.encode(vpa) + "&pn=" + Uri.encode("VEL FIN CORP") + "&am=" + String.format(Locale.US, "%.2f", pay.toDouble()) + "&cu=INR"
            upi += "&tn=" + Uri.encode(if (loan.isNotEmpty()) "EMI $loan" else "EMI")
            val qrCard = card()
            val bmp = makeQr(upi)
            if (bmp != null) {
                val iv = ImageView(this)
                iv.setImageBitmap(bmp)
                iv.scaleType = ImageView.ScaleType.FIT_CENTER
                qrCard.addView(iv, LinearLayout.LayoutParams(dp(210), dp(210)))
            }
            qrCard.addView(label("Scan with any UPI app", 14f, GREY, bold = true))
            qrCard.addView(label(vpa, 13f, GREY))
            addView(qrCard, 14)
            addView(bigButton("PAY NOW WITH UPI APP", NAVY, Color.WHITE) { payWithUpi(upi) }, 14)
        }

        addMessageCard()
        addView(bigButton("CALL VEL FIN CORP  $support", Color.WHITE, NAVY, NAVY) { callSupport(support) }, 12)
        addView(bigButton("I HAVE AN UNLOCK CODE", Color.parseColor("#F1EFE8"), NAVY) { askCode() }, 12)
        addView(label("Once your payment is received, this phone unlocks automatically.", 13f, GREY), 16)
        addView(label("Vel Fin Corp  -  Trust  .  Finance  .  Prosperity", 12f, GREY), 8)
    }

    private fun showUnlocked() {
        val st = Policy.state(this)
        val sc = st?.optJSONObject("screen")
        val support = st?.optString("support", "9486886293") ?: "9486886293"
        val linked = sc?.optBoolean("linked", false) ?: false
        val emi = sc?.optInt("emi", 0) ?: 0
        val due = sc?.optString("due", "") ?: ""

        addLogo(170)

        val ok = LinearLayout(this)
        ok.orientation = LinearLayout.VERTICAL
        ok.gravity = Gravity.CENTER
        ok.setPadding(dp(16), dp(14), dp(16), dp(14))
        ok.background = box(GREEN, 14)
        ok.addView(label("Your phone is protected by Vel Fin Corp", 17f, Color.WHITE, bold = true))
        addView(ok, 6)

        if (linked && emi > 0 && due.isNotEmpty()) {
            val c = card()
            c.addView(label("NEXT EMI", 13f, GREY, bold = true))
            c.addView(label(money(emi), 30f, NAVY, bold = true, serif = true))
            c.addView(label("Due on $due", 15f, Color.parseColor("#222B36")))
            c.addView(label("Please pay on time to avoid late fee and phone lock.", 13f, GREY))
            addView(c, 14)
        }

        val total = sc?.optInt("total", 0) ?: 0
        if (linked && total > 0) {
            val paid = sc?.optInt("paid", 0) ?: 0
            val left = sc?.optInt("remaining", 0) ?: 0
            val inst = sc?.optInt("paid_inst", 0) ?: 0
            val tenure = sc?.optInt("tenure", 0) ?: 0
            val loanId = sc?.optString("loan", "") ?: ""
            val c = card()
            c.addView(label("YOUR LOAN" + (if (loanId.isNotEmpty()) "  ($loanId)" else ""), 13f, GREY, bold = true))
            val pct = Math.max(0, Math.min(100, paid * 100 / total))
            val bar = LinearLayout(this)
            bar.orientation = LinearLayout.HORIZONTAL
            bar.background = box(Color.parseColor("#E3E7EC"), 6)
            val done = View(this)
            done.background = box(GREEN, 6)
            bar.addView(done, LinearLayout.LayoutParams(0, dp(10), pct.toFloat()))
            bar.addView(View(this), LinearLayout.LayoutParams(0, dp(10), (100 - pct).toFloat()))
            c.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)).also { it.topMargin = dp(8) })
            c.addView(label("Paid ${money(paid)}  of  ${money(total)}", 15f, Color.parseColor("#222B36"), bold = true))
            c.addView(label("Balance ${money(left)}", 15f, Color.parseColor("#222B36")))
            if (tenure > 0) c.addView(label("Installments paid: $inst of $tenure", 13f, GREY))
            val pays = sc?.optJSONArray("pays")
            if (pays != null && pays.length() > 0) {
                c.addView(label("RECENT PAYMENTS", 12f, GREY, bold = true), LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).also { it.topMargin = dp(10) })
                for (i in 0 until pays.length()) {
                    val row = pays.optJSONArray(i) ?: continue
                    c.addView(label(fmtDate(row.optString(0)) + "   -   " + money(row.optInt(1)), 14f, Color.parseColor("#222B36")))
                }
            }
            addView(c, 12)
        }

        addMessageCard()
        addView(bigButton("CALL VEL FIN CORP  $support", Color.WHITE, NAVY, NAVY) { callSupport(support) }, 14)

        if (Policy.TEST_BUILD) {
            val id = Policy.deviceId(this)
            val t = TextView(this)
            t.textSize = 13f
            t.setTextColor(GREY)
            t.gravity = Gravity.START
            t.setPadding(dp(14), dp(12), dp(14), dp(12))
            t.background = box(Color.parseColor("#EEF0F3"), 12)
            t.text = "TEST DETAILS\n" +
                "Device Owner: YES   Protection: " + (if (Policy.isProtected(this)) "ON" else "OFF") + "\n" +
                "Linked: " + (if (Policy.linked(this)) "YES (" + id.takeLast(6) + ", via " + Policy.via(this) + ")" else "NO") + "\n" +
                "Last check: " + Policy.note(this) + "\n" +
                "Push: " + (if (Policy.fcm(this).isNotEmpty()) "READY" else "no token yet") + "   Last push: " + Policy.lastPush(this) + "\n" +
                "Lock-screen start: " + Policy.launch(this) + "\n" +
                "Heartbeat: every " + (if (Policy.isLocked(this)) "30 min (locked)" else "12 h") + "   Factory-reset lock: " + Policy.frpNote(this) + "\n" +
                "SIM: " + SimWatch.describe(Policy.sims(this)) + "\n" +
                "Last SMS command #: " + Policy.smsCtr(this) + "\n" +
                "Lockdown: " + Policy.hardNote(this) + (if (Lockdown.active(this)) " (ACTIVE)" else "") + "\n" +
                "Android " + Build.VERSION.RELEASE + "   App: " + Sync.VERSION
            addView(t, 18)
            addView(bigButton("CHECK NOW", Color.parseColor("#DDE3EA"), NAVY) { syncNow() }, 10)
            addView(bigButton("REMOVE APP CONTROL (test only)", Color.parseColor("#DDE3EA"), RED) { confirmRelease() }, 10)
        }
    }
}
