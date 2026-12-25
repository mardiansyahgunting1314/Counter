package com.arboy.counter

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.navigation.NavigationBarView
import java.io.File
import java.util.zip.ZipFile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks through the whole app the way a user does. Skipped when the app already holds data.
 * Pass `-e shots <name>` to keep a screenshot of every step in the app's external files folder.
 */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val shots: String? = InstrumentationRegistry.getArguments().getString("shots")
    private val store = NurseryStore.get(context)
    private var ownsData = false
    private var language = ""

    @Before
    fun requireEmptyApp() {
        assumeTrue("The app holds data", store.areas().isEmpty())
        ownsData = true
        context.getSharedPreferences("app", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun cleanUp() {
        if (!ownsData) return
        store.areas().forEach { store.deleteArea(it.id) }
        current()?.let { activity -> instrumentation.runOnMainSync { activity.finishAffinity() } }
    }

    @Test
    fun walksThroughInIndonesian() = walkThrough(R.id.btnIndonesian, "id", "1.000", "4.295", "Ringkasan")

    @Test
    fun walksThroughInEnglish() = walkThrough(R.id.btnEnglish, "en", "1,000", "4,295", "Summary")

    private fun walkThrough(languageButton: Int, tag: String, thousand: String, remaining: String, firstSheet: String) {
        language = tag
        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

        await<IntroActivity>()
        click(languageButton)
        waitUntil { current() is IntroActivity && string(R.string.language_tag) == tag }
        waitUntil { text(R.id.tvPosition) == string(R.string.intro_position, 1, 4) }
        shot("intro")
        click(R.id.btnSkip)

        // Beds of different sizes survive a configuration change.
        await<MainActivity>()
        type(R.id.etRows, "10")
        type(R.id.etColumns, "25")
        type(R.id.etBeds, "4")
        assertEquals(thousand, text(R.id.tvGrandTotal))
        shot("calculator")
        ui { it.findViewById<MaterialButtonToggleGroup>(R.id.toggleMode).check(R.id.btnModeCustom) }
        click(R.id.btnAddBed)
        ui { typeInto(bed(it, 1).findViewById(R.id.etBedRows), "5"); typeInto(bed(it, 1).findViewById(R.id.etBedColumns), "8") }
        assertEquals("290", text(R.id.tvGrandTotal))
        val before = current()
        ui { it.recreate() }
        waitUntil { current().let { it is MainActivity && it !== before } }
        assertEquals("290", text(R.id.tvGrandTotal))
        shot("calculator-custom")

        // Save the calculation as an area.
        click(R.id.btnSaveArea)
        await<AreaEditorActivity>()
        type(R.id.etName, "Blok A")
        type(R.id.etSpecies, "Sengon")
        assertEquals(string(R.string.bed_total_format, "290"), text(R.id.tvTotal))
        shot("editor")
        click(R.id.btnSave)
        await<MainActivity>()
        store.save(Area(0, "Blok B", "Mahoni", "", listOf(BedGroup(20, 30, 5))))
        store.save(Area(0, "Blok C Persemaian Utara", "", "", listOf(BedGroup(12, 40, 2))))

        // Record seedlings that leave; more than the stock is refused.
        open(R.id.nav_movements)
        click(R.id.fab)
        val dialog = movementDialog()
        dialogUi(dialog) {
            it.findViewById<AutoCompleteTextView>(R.id.etArea)!!.onItemClickListener.onItemClick(null, null, 0, 0)
            it.findViewById<AutoCompleteTextView>(R.id.etArea)!!.setText("Blok A", false)
            typeInto(it.findViewById(R.id.etQuantity)!!, "291")
            typeInto(it.findViewById(R.id.etParty)!!, "Kebun Selatan")
            save(it)
        }
        assertTrue(store.movements().isEmpty())
        shot("movement-refused")
        dialogUi(dialog) { typeInto(it.findViewById(R.id.etQuantity)!!, "120"); save(it) }
        waitUntil { store.movements().size == 1 }
        val blokB = store.areas().first { it.name == "Blok B" }
        store.save(Movement(0, blokB.id, MovementType.DEAD, 35, Formats.today(), "Hama", "Sisi timur"))
        store.save(Movement(0, blokB.id, MovementType.IN, 200, Formats.today(), "Nursery pusat", ""))

        open(R.id.nav_areas)
        assertEquals(string(R.string.areas_summary, "3", remaining), visibleText(R.id.tvSummary))
        shot("areas")
        open(R.id.nav_movements)
        shot("movements")
        open(R.id.nav_report)
        assertEquals(remaining, visibleText(R.id.tvRemaining))
        shot("report")

        // Sharing writes the Excel file and opens the system share sheet.
        val file = File(context.cacheDir, "exports/" + string(R.string.export_file_name, Formats.today()))
        file.delete()
        click(R.id.btnShare)
        waitUntil { file.length() > 0 && current() == null }
        shot("share")
        assertTrue(ZipFile(file).use { zip ->
            zip.getInputStream(zip.getEntry("xl/workbook.xml")).reader().readText().contains("name=\"$firstSheet\"")
        })
        file.copyTo(File(context.getExternalFilesDir(null), file.name), overwrite = true)
        closeShareSheet()

        ui { it.startActivity(Intent(it, AboutActivity::class.java)) }
        await<AboutActivity>()
        shot("about")
        ui { it.finish() }
        await<MainActivity>()
        ui { it.finish() }
    }

    /** A slow device ignores a back press while the sheet is still opening, so try again. */
    private fun closeShareSheet() {
        repeat(5) {
            instrumentation.uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            val end = SystemClock.uptimeMillis() + 4_000
            while (SystemClock.uptimeMillis() < end) {
                if (current() is MainActivity) return
                SystemClock.sleep(50)
            }
        }
        error("The share sheet stays open")
    }

    private fun bed(activity: Activity, index: Int): View =
        activity.findViewById<LinearLayout>(R.id.customBedsContainer).getChildAt(index)

    private fun open(itemId: Int) {
        ui { it.findViewById<NavigationBarView>(R.id.nav).selectedItemId = itemId }
    }

    private fun movementDialog(): Dialog {
        var dialog: Dialog? = null
        waitUntil {
            val fragments = (current() as? FragmentActivity)?.supportFragmentManager?.fragments.orEmpty()
            dialog = fragments.filter { it.isAdded }.flatMap { it.childFragmentManager.fragments }
                .filterIsInstance<DialogFragment>().firstOrNull()?.dialog?.takeIf { it.isShowing }
            dialog != null
        }
        return dialog!!
    }

    private fun save(dialog: Dialog) {
        (dialog as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick()
    }

    private fun dialogUi(dialog: Dialog, action: (Dialog) -> Unit) {
        instrumentation.runOnMainSync { action(dialog) }
        instrumentation.waitForIdleSync()
    }

    private fun type(id: Int, value: String) = ui { typeInto(it.findViewById(id), value) }

    private fun typeInto(field: EditText, value: String) = field.setText(value)

    private fun string(id: Int, vararg values: Any): String {
        var value = ""
        ui { value = it.getString(id, *values) }
        return value
    }

    private fun click(id: Int) = ui { visible(it, id).performClick() }

    /** Two list screens share view ids, so look for the one that is on screen. */
    private fun visible(activity: Activity, id: Int): View {
        fun find(view: View): View? = when {
            view.visibility != View.VISIBLE -> null
            view.id == id -> view
            view is android.view.ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { find(view.getChildAt(it)) }
            else -> null
        }
        return checkNotNull(find(activity.window.decorView)) { "Not visible: ${context.resources.getResourceEntryName(id)}" }
    }

    private fun text(id: Int): String {
        var value = ""
        ui { value = it.findViewById<TextView>(id).text.toString() }
        return value
    }

    private fun visibleText(id: Int): String {
        var value = ""
        ui { value = (visible(it, id) as TextView).text.toString() }
        return value
    }

    private fun ui(action: (Activity) -> Unit) {
        waitUntil { current() != null }
        val activity = current()!!
        instrumentation.runOnMainSync { action(activity) }
        instrumentation.waitForIdleSync()
    }

    private fun current(): Activity? {
        var activity: Activity? = null
        instrumentation.runOnMainSync {
            activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull()
        }
        return activity
    }

    private inline fun <reified T : Activity> await() {
        waitUntil { current() is T }
        instrumentation.waitForIdleSync()
    }

    private fun waitUntil(condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + 20_000
        while (!condition()) {
            check(SystemClock.uptimeMillis() < end) { "Timed out" }
            SystemClock.sleep(50)
        }
    }

    private fun shot(name: String) {
        if (shots == null) return
        instrumentation.waitForIdleSync()
        SystemClock.sleep(900) // Let animations finish.
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(context.getExternalFilesDir(null), "$shots-$language-$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
