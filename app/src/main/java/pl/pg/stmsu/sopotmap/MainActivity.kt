package pl.pg.stmsu.sopotmap

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import kotlinx.coroutines.*
import android.widget.Toast

class MainActivity : AppCompatActivity() {

    private lateinit var map: MapCanvasView
    private lateinit var inputLat: EditText
    private lateinit var inputLon: EditText
    private lateinit var manualResult: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        map = findViewById(R.id.mapCanvas)

        val bmp = BitmapFactory.decodeResource(resources, R.raw.map)
        map.setMapBitmap(bmp)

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

        map.onSelectionFinished = {
            runOnUiThread {
                onPreview()
            }
        }
        inputLat = findViewById(R.id.inputLat)
        inputLon = findViewById(R.id.inputLon)
        manualResult = findViewById(R.id.manualResult)

        findViewById<Button>(R.id.btnFetch).setOnClickListener {
            fetchManual()
        }
    }

    private fun fetchManual() {
        val latTxt = inputLat.text.toString().trim()
        val lonTxt = inputLon.text.toString().trim()

        if (latTxt.isEmpty() || lonTxt.isEmpty()) {
            Toast.makeText(this, "Wprowadź obie wartości!", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = SoapClient.getCoordinates(latTxt, lonTxt)

                val msg = """
                Latitude: ${res.latitudeStr} (${res.lat})
                Longitude: ${res.longitudeStr} (${res.lon})
                Position: x=${res.x} y=${res.y}
                """.trimIndent()

                withContext(Dispatchers.Main) {
                    manualResult.text = msg
                }
            }
            catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    manualResult.text = "Błąd: ${e.message}"
                }
            }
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
            MapCanvasView.Mode.POINT ->
                pointBtn.setBackgroundColor(0xFF88CCFF.toInt())

            MapCanvasView.Mode.RECT ->
                rectBtn.setBackgroundColor(0xFF88CCFF.toInt())

            MapCanvasView.Mode.NONE ->
                moveBtn.setBackgroundColor(0xFF88CCFF.toInt())
        }
    }
    private fun onPreview() {

        CoroutineScope(Dispatchers.IO).launch {

            try {
                val point = map.getSelectedPoint()
                val rect = map.getSelectedRect()

                if (point != null) {

                    val res = SoapClient.getCoordinates(point.x.toInt().toString(), point.y.toInt().toString())

                    withContext(Dispatchers.Main) {
                        map.setPointCoordinates(
                            res.latitudeStr,
                            res.longitudeStr,
                            res.lat,
                            res.lon
                        )
                    }
                }

                if (rect != null) {
                    val base64 = SoapClient.getMapFragment(
                        rect.left.toInt(), rect.top.toInt(),
                        rect.right.toInt(), rect.bottom.toInt()
                    )

                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    val frag = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                    withContext(Dispatchers.Main) {
                        map.fragmentBitmap = frag
                        map.invalidate()
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, e.toString(), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
