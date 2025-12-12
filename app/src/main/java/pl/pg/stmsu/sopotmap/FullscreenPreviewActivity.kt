package pl.pg.stmsu.sopotmap

import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class FullscreenPreviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val iv = ImageView(this)
        iv.adjustViewBounds = true
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        setContentView(iv)

        val bmp = BitmapStore.fragment
        if (bmp == null) {
            Toast.makeText(this, "Brak obrazu", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        iv.setImageBitmap(bmp)
    }
}
