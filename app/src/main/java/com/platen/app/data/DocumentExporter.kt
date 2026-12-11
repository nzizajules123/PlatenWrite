package com.platen.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.platen.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the cream rag-paper texture, stamped typewriter text (with per-character micro-offsets
 * and ink opacity variation), rubber stamps, and crimson wax seals into a shareable PDF or PNG.
 */
object DocumentExporter {

    private const val PAGE_W = 595 // A4 in points (72 dpi)
    private const val PAGE_H = 842

    suspend fun exportPdf(context: Context, doc: PlatenDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "platen_${doc.id.take(8)}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        val page = pdf.startPage(pageInfo)
        drawDocument(context, page.canvas, doc, PAGE_W.toFloat(), PAGE_H.toFloat())
        pdf.finishPage(page)

        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        file
    }

    suspend fun exportPng(context: Context, doc: PlatenDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "platen_${doc.id.take(8)}.png")

        val scale = 2
        val bmp = Bitmap.createBitmap(PAGE_W * scale, PAGE_H * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(scale.toFloat(), scale.toFloat())
        drawDocument(context, canvas, doc, PAGE_W.toFloat(), PAGE_H.toFloat())

        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        file
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Platen Sheet").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun drawDocument(context: Context, canvas: Canvas, doc: PlatenDocument, w: Float, h: Float) {
        // 1. Cream rag-paper base
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0xFFF3EAD4.toInt(), 0xFFEBE0C5.toInt(), 0xFFDCCBA8.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle paper fiber speckles
        val specklePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 160) {
            val fx = hash01(i * 31 + 7) * w
            val fy = hash01(i * 67 + 13) * h
            val alpha = (10 + hash01(i * 19 + 3) * 16).toInt()
            specklePaint.color = Color.argb(alpha, 130, 110, 80)
            canvas.drawCircle(fx, fy, 0.8f + hash01(i * 43) * 1.2f, specklePaint)
        }

        // 2. Typewriter text with micro-offset & ink opacity variation
        val typeface = ResourcesCompat.getFont(context, R.font.special_elite)
            ?: ResourcesCompat.getFont(context, R.font.courier_prime)
            ?: Typeface.MONOSPACE

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 13.5f
            color = 0xFF1F1C18.toInt()
        }

        val padX = 54f
        val topY = 76f
        val lineH = 22f
        val stepX = textPaint.measureText("M")

        val lines = doc.text.split('\n')
        var globalIdx = 0
        for (lineIdx in lines.indices) {
            val y = topY + lineIdx * lineH
            if (y > h - 42f) break
            val line = lines[lineIdx]
            var x = padX
            for (charIdx in line.indices) {
                val ch = line[charIdx]
                val seed = (globalIdx * 73856093) xor (charIdx * 19349663) xor (ch.code * 83492791)
                val yJitter = (hash01(seed) * 2f - 1f) * 0.45f
                val alpha = ((0.85f + hash01(seed xor 0x5A5A5A) * 0.15f) * 255f).toInt().coerceIn(0, 255)
                textPaint.color = Color.argb(alpha, 31, 28, 24)
                if (ch != ' ') {
                    canvas.drawText(ch.toString(), x, y + yJitter, textPaint)
                }
                x += stepX
                globalIdx++
            }
            globalIdx++
        }

        // 3. Placed stamps & crimson wax seals
        for (stamp in doc.stamps) {
            val cx = stamp.xFrac * w
            val cy = topY + stamp.yLines * lineH
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(stamp.rotation)
            if (stamp.type == StampType.WAX_SEAL) {
                drawWaxSeal(canvas, 34f)
            } else {
                drawRubberStamp(canvas, typeface, stamp.text.ifEmpty { stamp.type.label }, stamp.type == StampType.DATE)
            }
            canvas.restore()
        }
    }

    private fun drawRubberStamp(canvas: Canvas, typeface: Typeface, label: String, isDate: Boolean) {
        val ink = if (isDate) 0xBB563A28.toInt() else 0xCCA6261E.toInt()
        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = if (isDate) 12f else 18f
            color = ink
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        val textW = txtPaint.measureText(label)
        val halfW = textW / 2f + 12f
        val halfH = if (isDate) 11f else 16f

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isDate) 1.5f else 2.2f
            color = ink
        }
        canvas.drawRoundRect(RectF(-halfW, -halfH, halfW, halfH), 3f, 3f, borderPaint)
        borderPaint.strokeWidth = 0.8f
        canvas.drawRoundRect(RectF(-halfW + 3f, -halfH + 3f, halfW - 3f, halfH - 3f), 2f, 2f, borderPaint)

        val fm = txtPaint.fontMetrics
        val textY = -(fm.ascent + fm.descent) / 2f
        canvas.drawText(label, 0f, textY, txtPaint)
    }

    private fun drawWaxSeal(canvas: Canvas, radius: Float) {
        val path = Path()
        val pts = 48
        for (i in 0..pts) {
            val a = (i.toDouble() / pts) * 2.0 * PI
            val wobble = 1f + 0.08f * sin(a * 5.0).toFloat() + 0.05f * cos(a * 8.0 + 1.1).toFloat()
            val r = radius * wobble
            val px = (cos(a) * r).toFloat()
            val py = (sin(a) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                -radius * 0.25f, -radius * 0.25f, radius * 1.25f,
                intArrayOf(0xFFC9302C.toInt(), 0xFF8C1414.toInt(), 0xFF4D0808.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(path, bodyPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = 0xAA4D0808.toInt()
        }
        canvas.drawCircle(0f, 0f, radius * 0.72f, ringPaint)
    }

    private fun hash01(seed: Int): Float {
        var x = seed
        x = x xor (x ushr 16)
        x *= -0x7a143595
        x = x xor (x ushr 15)
        x *= -0x3d4d51cb
        x = x xor (x ushr 16)
        return ((x and 0x7FFFFFFF).toFloat() / Int.MAX_VALUE.toFloat()).coerceIn(0f, 1f)
    }
}
