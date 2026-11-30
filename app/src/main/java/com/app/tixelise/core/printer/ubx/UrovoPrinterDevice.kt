package com.app.tixelise.core.printer.ubx

import android.util.Log
import com.app.tixelise.BuildConfig
import java.lang.reflect.Method

/** One text draw on the printer canvas (page coordinates in printer pixels). */
internal data class PrinterTextOp(
    val text: String,
    val x: Int,
    val y: Int,
    val size: Int,
    val bold: Boolean
)

/**
 * Binds to the UBX/USDK canvas printer that ships in the TVS i9200 firmware.
 * Everything goes through reflection because the class lives in the device
 * firmware, not in the APK — so no vendor JAR is needed and the app still builds
 * and runs on non-POS devices (where [isAvailable] is false).
 */
internal class UrovoPrinterDevice {

    private var printerClass: Class<*>? = null
    private var printerInstance: Any? = null
    private val methodCache = mutableMapOf<String, Method?>()

    val isAvailable: Boolean get() = printerInstance != null

    init {
        bind()
    }

    private fun bind() {
        for (className in CLASS_NAMES) {
            try {
                val clazz = Class.forName(className)
                val instance = createInstance(clazz)
                printerClass = clazz
                printerInstance = instance
                Log.i(TAG, "UBX printer bound to $className")
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "methods: " + clazz.methods.joinToString { it.name }.take(2000))
                }
                return
            } catch (t: Throwable) {
                Log.d(TAG, "UBX printer not at $className (${t.javaClass.simpleName}: ${t.message})")
            }
        }
        Log.w(TAG, "UBX printer class not present — printing unavailable on this device")
    }

    /** Most firmware exposes a public constructor; a few only offer a static factory. */
    private fun createInstance(clazz: Class<*>): Any {
        runCatching {
            return clazz.getDeclaredConstructor().also { it.isAccessible = true }.newInstance()!!
        }
        val factory = clazz.methods.firstOrNull {
            (it.name == "getInstance" || it.name == "getDefault") && it.parameterTypes.isEmpty()
        } ?: throw IllegalStateException("no constructor and no static factory")
        return factory.invoke(null)!!
    }

    /**
     * Draws [ops] on one page and sends it to the head.
     *
     * This firmware returns an int from open/setupPage/printPage/close, so the
     * first non-zero code is handed back to the caller: 0 means the page went
     * out. [STATUS_NOT_BOUND] means the firmware class is missing entirely.
     */
    fun printPage(ops: List<PrinterTextOp>, width: Int, height: Int): Int {
        if (!isAvailable) return STATUS_NOT_BOUND

        // Status codes differ between firmware versions, so they are logged for
        // diagnosis instead of gating the print — a false positive would block sales.
        (call("getStatus") as? Int)?.let { Log.d(TAG, "printer status=$it") }

        val opened = call("open") as? Int ?: 0
        if (opened != 0) {
            Log.e(TAG, "open() returned $opened")
            return opened
        }

        call("clearPage")

        val setup = call("setupPage", width, height) as? Int ?: 0
        if (setup != 0) {
            Log.e(TAG, "setupPage($width, $height) returned $setup")
            call("close")
            return setup
        }

        ops.forEach { op ->
            call("drawText", op.text, op.x, op.y, "", op.size, op.bold, false, 0)
        }

        val printed = call("printPage", 0) as? Int ?: 0
        call("close")

        if (printed != 0) Log.e(TAG, "printPage returned error code $printed")
        return printed
    }

    private fun call(name: String, vararg args: Any?): Any? {
        val target = printerInstance ?: return null
        val method = method(name, args.size) ?: run {
            Log.d(TAG, "no method $name/${args.size} on ${printerClass?.simpleName}")
            return null
        }
        return try {
            method.invoke(target, *args)
        } catch (t: Throwable) {
            Log.e(TAG, "$name failed: ${t.cause?.message ?: t.message}")
            null
        }
    }

    private fun method(name: String, argumentCount: Int): Method? =
        methodCache.getOrPut("$name/$argumentCount") {
            printerClass?.methods?.firstOrNull {
                it.name == name && it.parameterTypes.size == argumentCount
            }
        }

    private companion object {
        const val TAG = "UrovoPrinter"
        const val STATUS_NOT_BOUND = -1

        /** Known locations across UBX/USDK firmware versions. */
        val CLASS_NAMES = arrayOf(
            "android.device.PrinterManager",
            "device.printer.PrinterManager",
            "com.ubx.usdk.printer.PrinterManager",
            "com.android.device.PrinterManager"
        )
    }
}
