package com.arrahman.landcad

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.abs

data class Pt(val x: Double, val y: Double)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { LandCadScreen() } }
    }
}

@Composable
fun LandCadScreen() {
    val points = remember { mutableStateListOf<Pt>() }
    var status by remember { mutableStateOf("ট্যাপ করে জমির কোণগুলো চিহ্নিত করুন") }
    var scale by remember { mutableDoubleStateOf(1.0) }
    val openDxf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = uriText(uri)
                points.clear()
                points.addAll(DxfLite.readFirstPolyline(text))
                status = if (points.isEmpty()) "এই DXF-এ সমর্থিত LWPOLYLINE পাওয়া যায়নি" else "DXF থেকে ${points.size}টি পয়েন্ট লোড হয়েছে"
            } catch (e: Exception) { status = "ফাইল পড়া যায়নি: ${e.message}" }
        }
    }
    val saveDxf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/dxf")) { uri ->
        if (uri != null) try {
            contentResolver.openOutputStream(uri)?.use { it.write(DxfLite.write(points).toByteArray()) }
            status = "DXF ফাইল সংরক্ষণ হয়েছে"
        } catch (e: Exception) { status = "সংরক্ষণ ব্যর্থ: ${e.message}" }
    }

    val area = polygonArea(points)
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F7F6)).padding(12.dp)) {
        Text("AR-Rahman", fontSize = 26.sp, color = Color(0xFF174638))
        Text("LAND CAD • Offline", color = Color.Gray, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { points.clear(); status = "নতুন নকশা শুরু হয়েছে" }) { Text("নতুন") }
            OutlinedButton(onClick = { openDxf.launch(arrayOf("*/*")) }) { Text("DXF খুলুন") }
            OutlinedButton(onClick = { saveDxf.launch("AR-Rahman.dxf") }, enabled = points.size >= 2) { Text("DXF সেভ") }
            OutlinedButton(onClick = { if (points.isNotEmpty()) points.removeAt(points.lastIndex) }) { Text("Undo") }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Canvas(Modifier.fillMaxSize().background(Color.White).pointerInput(points.size) {
                detectTapGestures { tap ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    points.add(Pt((tap.x - cx) / 8.0, (cy - tap.y) / 8.0))
                    status = "পয়েন্ট ${points.size} যোগ হয়েছে"
                }
            }) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val s = 8f
                // light grid
                for (x in 0..(size.width / 40).toInt()) drawLine(Color(0xFFE8EEEB), Offset(x*40f,0f), Offset(x*40f,size.height), 1f)
                for (y in 0..(size.height / 40).toInt()) drawLine(Color(0xFFE8EEEB), Offset(0f,y*40f), Offset(size.width,y*40f), 1f)
                val screenPts = points.map { Offset(cx + it.x.toFloat()*s, cy - it.y.toFloat()*s) }
                screenPts.zipWithNext().forEach { (a,b) -> drawLine(Color(0xFF176B50),a,b,4f) }
                if (screenPts.size > 2) drawLine(Color(0xFF176B50),screenPts.last(),screenPts.first(),2f)
                screenPts.forEach { drawCircle(Color(0xFFE28A24),6f,it) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("ক্ষেত্রফল (বর্তমান ড্রয়িং স্কেলে): ${"%.2f".format(area)} বর্গ একক")
        Text("পয়েন্ট: ${points.size}  •  ${if (points.size >= 3) "বন্ধ বহুভুজ" else "কমপক্ষে ৩টি পয়েন্ট দিন"}")
        Text(status, color = Color(0xFF53645D), fontSize = 12.sp)
        Text("নোট: এটি প্রাথমিক প্রোটোটাইপ। বাস্তব জমির মাপের স্কেল, PDF, পূর্ণ CAD ও DWG ইঞ্জিন এখনো যুক্ত হয়নি।", fontSize = 11.sp, color = Color.Gray)
    }
}

private fun polygonArea(p: List<Pt>): Double {
    if (p.size < 3) return 0.0
    var sum = 0.0
    for (i in p.indices) {
        val a = p[i]; val b = p[(i+1)%p.size]
        sum += a.x*b.y - b.x*a.y
    }
    return abs(sum) / 2.0
}

private fun ComponentActivity.uriText(uri: Uri): String =
    contentResolver.openInputStream(uri)!!.bufferedReader().use(BufferedReader::readText)

object DxfLite {
    // Initial ASCII DXF subset: reads/writes first LWPOLYLINE only.
    fun readFirstPolyline(src: String): List<Pt> {
        val lines = src.lines()
        val out = mutableListOf<Pt>()
        var inPolyline = false
        var pendingX: Double? = null
        var i = 0
        while (i + 1 < lines.size) {
            val code = lines[i].trim()
            val value = lines[i+1].trim()
            if (code == "0" && value == "LWPOLYLINE") inPolyline = true
            else if (inPolyline && code == "0" && value != "LWPOLYLINE" && out.isNotEmpty()) break
            else if (inPolyline && code == "10") pendingX = value.toDoubleOrNull()
            else if (inPolyline && code == "20" && pendingX != null) {
                value.toDoubleOrNull()?.let { out.add(Pt(pendingX!!, it)) }
                pendingX = null
            }
            i += 2
        }
        return out
    }
    fun write(p: List<Pt>): String = buildString {
        append("0\nSECTION\n2\nENTITIES\n")
        if (p.size >= 2) {
            append("0\nLWPOLYLINE\n8\n0\n90\n${p.size}\n70\n${if (p.size >= 3) 1 else 0}\n")
            p.forEach { append("10\n${it.x}\n20\n${it.y}\n") }
        }
        append("0\nENDSEC\n0\nEOF\n")
    }
}
