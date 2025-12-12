package pl.pg.stmsu.sopotmap

data class Coords (
    val latitudeStr: String,
    val longitudeStr: String,
    val lat: Float,
    val lon: Float,
    val x: Int,
    val y: Int
)