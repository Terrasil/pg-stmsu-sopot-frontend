package pl.pg.stmsu.sopotmap

import android.content.Intent
import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.graphics.BitmapFactory
import android.graphics.PointF
import android.graphics.RectF
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import kotlinx.coroutines.*
import android.widget.Toast
import java.io.ByteArrayOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var map: MapCanvasView
    private lateinit var panelPoint: LinearLayout
    private lateinit var panelRect: LinearLayout

    private lateinit var lat1: EditText
    private lateinit var lon1: EditText

    private lateinit var latA: EditText
    private lateinit var lonA: EditText
    private lateinit var latB: EditText
    private lateinit var lonB: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        map = findViewById(R.id.mapCanvas)

        val bmp = BitmapFactory.decodeResource(resources, R.raw.map)
        map.setMapBitmap(bmp)

        panelPoint = findViewById(R.id.panelPoint)
        panelRect = findViewById(R.id.panelRect)

        lat1 = findViewById(R.id.inputLat1)
        lon1 = findViewById(R.id.inputLon1)

        latA = findViewById(R.id.inputLatA)
        lonA = findViewById(R.id.inputLonA)
        latB = findViewById(R.id.inputLatB)
        lonB = findViewById(R.id.inputLonB)

        updateModeButtons()

        findViewById<Button>(R.id.btnPoint).setOnClickListener {
            map.mode = MapCanvasView.Mode.POINT
            updateModeButtons()
        }

        findViewById<Button>(R.id.btnRect).setOnClickListener {
            map.mode = MapCanvasView.Mode.RECT
            updateModeButtons()
        }

        findViewById<Button>(R.id.btnMove).setOnClickListener {
            map.mode = MapCanvasView.Mode.NONE
            updateModeButtons()
        }
        findViewById<Button>(R.id.btnPreviewRectangleFull).setOnClickListener {
            previewRectangleFullScreen()
        }
        map.onSelectionFinished = {

            runOnUiThread {
                if (map.mode == MapCanvasView.Mode.POINT) {
                    val p = map.toBackend(map.getSelectedPoint())
                    CoroutineScope(Dispatchers.IO).launch {
                        Log.d("SOAP", "POINT map.onSelectionFinished")
                        val res = SoapClient.getCoordinates(p.x.toInt().toString(), p.y.toInt().toString())
                        withContext(Dispatchers.Main) {
                            lat1.setText(res.lat.toString())
                            lon1.setText(res.lon.toString())
                            map.setPointCoordinates(res.latitudeStr, res.longitudeStr, res.lat, res.lon)
                        }
                    }
                    previewCoords()
                }

                if (map.mode == MapCanvasView.Mode.RECT) {
                    val r = map.toBackend(map.getSelectedRect())
                    CoroutineScope(Dispatchers.IO).launch {
                        Log.d("SOAP", "RECT map.onSelectionFinished")
                        val start = SoapClient.getCoordinates(r.left.toInt().toString(), r.top.toInt().toString())
                        val end = SoapClient.getCoordinates(r.right.toInt().toString(), r.bottom.toInt().toString())

                        withContext(Dispatchers.Main) {
                            latA.setText(start.lat.toString())
                            lonA.setText(start.lon.toString())
                            latB.setText(end.lat.toString())
                            lonB.setText(end.lon.toString())
                        }
                    }
                    previewMap()
                }
            }
        }

        findViewById<Button>(R.id.btnFetch).setOnClickListener {
            fetchManual()
        }
    }
    private fun previewRectangleFullScreen() {
        val bmp = map.getMapFragment()
        if (bmp == null) {
            Toast.makeText(this, "Brak fragmentu", Toast.LENGTH_SHORT).show()
            return
        }
        BitmapStore.fragment = bmp
        startActivity(Intent(this, FullscreenPreviewActivity::class.java))
    }

    private fun requestPointCoordinates(latTxt: String, lonTxt: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("SOAP", "POINT fetchManual")
                val res = SoapClient.getCoordinates(latTxt, lonTxt)

                withContext(Dispatchers.Main) {
                    map.selectionPoint = map.fromBackend(PointF(res.x.toFloat(), res.y.toFloat()))
                    map.setPointCoordinates(res.latitudeStr, res.longitudeStr, res.lat, res.lon)
                    previewCoords()
                }

            } catch (_: Exception) {}
        }
    }

    private fun requestRectangleCoordinates(latTxtA: String, lonTxtA: String, latTxtB: String, lonTxtB: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("SOAP", "RECT fetchManual")
                val resA = SoapClient.getCoordinates(lonTxtA, latTxtA)
                val resB = SoapClient.getCoordinates(lonTxtB, latTxtB)

                withContext(Dispatchers.Main) {
                    map.selectionRect = map.fromBackend(RectF(resA.x.toFloat(), resA.y.toFloat(), resB.x.toFloat(), resB.y.toFloat()))
                    previewMap()
                }

            } catch (_: Exception) {}
        }
    }

    private fun fetchManual() {
        if (map.mode == MapCanvasView.Mode.POINT) {
            val latTxt = lat1.text.toString().trim()
            val lonTxt = lon1.text.toString().trim()
            if (latTxt.isEmpty() || lonTxt.isEmpty()) return
            requestPointCoordinates(lonTxt, latTxt)
        }

        if (map.mode == MapCanvasView.Mode.RECT) {
            val latTxtA = latA.text.toString().trim()
            val lonTxtA = lonA.text.toString().trim()
            val latTxtB = latB.text.toString().trim()
            val lonTxtB = lonB.text.toString().trim()

            if (latTxtA.isEmpty() || lonTxtA.isEmpty() ||
                latTxtB.isEmpty() || lonTxtB.isEmpty()) return

            requestRectangleCoordinates(latTxtA, lonTxtA, latTxtB, lonTxtB)
        }
    }

    private fun updateModeButtons() {
        val pointBtn = findViewById<Button>(R.id.btnPoint)
        val rectBtn = findViewById<Button>(R.id.btnRect)
        val moveBtn = findViewById<Button>(R.id.btnMove)

        pointBtn.setBackgroundColor(0xFFCCCCCC.toInt())
        rectBtn.setBackgroundColor(0xFFCCCCCC.toInt())
        moveBtn.setBackgroundColor(0xFFCCCCCC.toInt())

        when (map.mode) {
            MapCanvasView.Mode.POINT -> {
                pointBtn.setBackgroundColor(0xFF88CCFF.toInt())
                panelPoint.visibility = View.VISIBLE
                panelRect.visibility = View.GONE
            }
            MapCanvasView.Mode.RECT -> {
                rectBtn.setBackgroundColor(0xFF88CCFF.toInt())
                panelPoint.visibility = View.GONE
                panelRect.visibility = View.VISIBLE
            }
            MapCanvasView.Mode.NONE -> {
                moveBtn.setBackgroundColor(0xFF88CCFF.toInt())
                panelPoint.visibility = View.GONE
                panelRect.visibility = View.GONE
            }
        }
    }

    private fun previewCoords() {
        val point = map.toBackend(map.getSelectedPoint())

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = SoapClient.getCoordinates(
                    point.y.toInt().toString(),   // latitude input
                    point.x.toInt().toString()    // longitude input
                )

                withContext(Dispatchers.Main) {
                    map.setPointCoordinates(
                        res.latitudeStr,
                        res.longitudeStr,
                        res.lat,
                        res.lon
                    )
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, e.toString(), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun previewMap() {
        val rect = map.toBackend(map.getSelectedRect())

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val base64 = SoapClient.getMapFragment(
                    rect.left.toInt(),
                    rect.top.toInt(),
                    rect.right.toInt(),
                    rect.bottom.toInt()
                )

                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val frag = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                withContext(Dispatchers.Main) {
                    map.fragmentBitmap = frag
                    map.invalidate()
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, e.toString(), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
