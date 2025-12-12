package pl.pg.stmsu.sopotmap

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

class MapCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onSelectionFinished: (() -> Unit)? = null
    private var mapBitmap: Bitmap? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLUE
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }

    private var pointText: List<String>? = null
    var selectionPoint: PointF? = null
    var selectionRect: RectF? = null
    var fragmentBitmap: Bitmap? = null
    enum class Mode { NONE, POINT, RECT }
    var mode = Mode.NONE

    private var bmpW = 0f
    private var bmpH = 0f

    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    private var lastX = 0f
    private var lastY = 0f

    fun getScale(): Float = scale

    fun setMapBitmap(bmp: Bitmap) {
        mapBitmap = bmp
        bmpW = bmp.width.toFloat()
        bmpH = bmp.height.toFloat()
        requestLayout()
        invalidate()
    }

    fun getMapFragment(): Bitmap? {
        return fragmentBitmap
    }

    fun setPointCoordinates(latText: String, lonText: String, lat: Float, lon: Float) {
        pointText = listOf(
            "Lat: $latText (${ "%.6f".format(lat) })",
            "Lon: $lonText (${ "%.6f".format(lon) })"
        )
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        mapBitmap?.let {
            val s1 = w.toFloat() / it.width
            val s2 = h.toFloat() / it.height
            scale = min(s1, s2)

            offsetX = (w - it.width * scale) / 2f
            offsetY = (h - it.height * scale) / 2f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        mapBitmap?.let { bmp ->
            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(scale, scale)

            canvas.drawBitmap(bmp, 0f, 0f, null)

            selectionPoint?.let { p ->
                canvas.drawCircle(p.x, p.y, 10f, paint)

                pointText?.let { lines ->
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 40f / scale
                        textAlign = Paint.Align.LEFT
                    }

                    val padding = 16f / scale
                    val lineH = (textPaint.textSize * 1.3f)
                    var maxWidth = 0f

                    for (line in lines) {
                        maxWidth = max(maxWidth, textPaint.measureText(line))
                    }

                    val boxW = maxWidth + padding * 2
                    val boxH = lineH * lines.size + padding * 2

                    val left = p.x - boxW / 2f
                    val top = p.y - 20f / scale - boxH

                    val bgPaint = Paint().apply {
                        color = Color.argb(190, 0, 0, 0)
                    }
                    canvas.drawRoundRect(
                        RectF(left, top, left + boxW, top + boxH),
                        12f / scale, 12f / scale, bgPaint
                    )

                    var y = top + padding + textPaint.textSize
                    for (line in lines) {
                        canvas.drawText(line, left + padding, y, textPaint)
                        y += lineH
                    }
                }
            }

            selectionRect?.let {
                canvas.drawRect(it, paint)
            }

            fragmentBitmap?.let { frag ->
                selectionRect?.let { r ->
                    canvas.drawBitmap(frag, null, r, null)
                }
            }

            canvas.restore()
        }
    }

    private fun normalizeRect(r: RectF): RectF {
        val left = min(r.left, r.right)
        val top = min(r.top, r.bottom)
        val right = max(r.left, r.right)
        val bottom = max(r.top, r.bottom)
        return RectF(left, top, right, bottom)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val bmpX = (e.x - offsetX) / scale
        val bmpY = (e.y - offsetY) / scale

        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = e.x
                lastY = e.y

                if (mode == Mode.POINT) {
                    selectionPoint = PointF(bmpX, bmpY)

                    Log.d("SOAP", "POINT:\n${selectionPoint}")
                    fragmentBitmap = null
                    selectionRect = null
                    pointText = null
                }

                if (mode == Mode.RECT) {
                    selectionPoint = null
                    fragmentBitmap = null
                    pointText = null
                    selectionRect = RectF(bmpX, bmpY, bmpX, bmpY)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (mode == Mode.RECT) {
                    selectionRect?.right = bmpX
                    selectionRect?.bottom = bmpY
                } else {
                    offsetX += (e.x - lastX)
                    offsetY += (e.y - lastY)
                    lastX = e.x
                    lastY = e.y
                }
            }

            MotionEvent.ACTION_UP -> {
                if (mode == Mode.RECT && selectionRect != null)
                    selectionRect = normalizeRect(selectionRect!!)
                onSelectionFinished?.invoke()
            }
        }

        invalidate()
        return true
    }

    fun fromBackend(p: PointF): PointF {
        return PointF(p.x * (bmpW / 1000f), p.y * (bmpH / 1000f))
    }

    fun toBackend(p: PointF): PointF {
        return PointF(p.x * (1000f / bmpW), p.y * (1000f / bmpH))
    }

    fun getSelectedPoint(): PointF {
        return selectionPoint ?: PointF()
    }

    fun fromBackend(r: RectF): RectF {
        return RectF(r.left* (bmpW / 1000f), r.top * (bmpH / 1000f),r.right* (bmpW / 1000f), r.bottom * (bmpH / 1000f))
    }

    fun toBackend(r: RectF): RectF {
        return RectF(r.left * (1000f / bmpW), r.top * (1000f / bmpH),r.right * (1000f / bmpW), r.bottom * (1000f / bmpH))
    }

    fun getSelectedRect(): RectF {
        return selectionRect ?: RectF()
    }
}
