package pl.pg.stmsu.sopotmap

import android.util.Log
import org.ksoap2.SoapEnvelope
import org.ksoap2.serialization.PropertyInfo
import org.ksoap2.serialization.SoapObject
import org.ksoap2.serialization.SoapPrimitive
import org.ksoap2.serialization.SoapSerializationEnvelope
import org.ksoap2.transport.HttpTransportSE

object SoapClient {

    private const val NAMESPACE = "https://sopot.stmsu.pg.pl/ws"
    private const val URL = "http://10.0.2.2:8080/ws"

    private fun envelope(body: SoapObject): SoapSerializationEnvelope {
        return SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            implicitTypes = true
            setAddAdornments(false)
            setOutputSoapObject(body)
        }
    }

    private fun addNsInt(req: SoapObject, name: String, value: Int) {
        val pi = PropertyInfo().apply {
            this.name = name
            this.value = value
            this.type = PropertyInfo.INTEGER_CLASS
            this.namespace = NAMESPACE
        }
        req.addProperty(pi)
    }

    private fun addNsString(req: SoapObject, name: String, value: String) {
        val pi = PropertyInfo().apply {
            this.name = name
            this.value = value
            this.type = PropertyInfo.STRING_CLASS
            this.namespace = NAMESPACE
        }
        req.addProperty(pi)
    }

    fun getCoordinates(x: String, y: String): Coords {
        val req = SoapObject(NAMESPACE, "getCoordinatesRequest")
        Log.d("SOAP", "X:\n${x}")
        Log.d("SOAP", "Y:\n${y}")
        addNsString(req, "x", x)
        addNsString(req, "y", y)

        val env = envelope(req)
        val http = HttpTransportSE(URL).apply { debug = true }

        http.call("$NAMESPACE/getCoordinatesRequest", env)

        Log.d("SOAP", "REQUEST:\n${http.requestDump}")
        Log.d("SOAP", "RESPONSE:\n${http.responseDump}")

        val resp = env.response as SoapObject

        val xPix = resp.getPrimitiveProperty("x").toString().toInt()
        val yPix = resp.getPrimitiveProperty("y").toString().toInt()

        val lat = resp.getPrimitiveProperty("lat").toString().toFloat()
        val lon = resp.getPrimitiveProperty("lon").toString().toFloat()

        val latStr = resp.getPrimitiveProperty("latitude").toString()
        val lonStr = resp.getPrimitiveProperty("longitude").toString()

        return Coords(latStr, lonStr, lat, lon, xPix, yPix)
    }

    fun getMapFragment(x1: Int, y1: Int, x2: Int, y2: Int): String {
        val req = SoapObject(NAMESPACE, "getMapFragmentRequest")

        addNsInt(req, "x1", x1)
        addNsInt(req, "y1", y1)
        addNsInt(req, "x2", x2)
        addNsInt(req, "y2", y2)

        val env = envelope(req)
        val http = HttpTransportSE(URL).apply { debug = true }

        http.call("$NAMESPACE/getMapFragmentRequest", env)

        Log.d("SOAP", "REQUEST:\n${http.requestDump}")
        Log.d("SOAP", "RESPONSE:\n${http.responseDump}")

        val response = env.response

        return when (response) {
            is SoapObject -> response.getPrimitiveProperty("imageBase64").toString()
            is SoapPrimitive -> response.toString()
            else -> throw IllegalStateException("Unexpected SOAP response type: $response")
        }
    }
}
