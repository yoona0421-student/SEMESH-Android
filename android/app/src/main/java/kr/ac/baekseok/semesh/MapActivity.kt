package kr.ac.baekseok.semesh

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// 지도 화면: 위험등급 지도(map.html)를 WebView로 보여줌
class MapActivity : AppCompatActivity() {

    private lateinit var webMap: WebView
    private lateinit var btnMapBack: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)
        title = getString(R.string.title_map)

        webMap = findViewById(R.id.webMap)
        btnMapBack = findViewById(R.id.btnMapBack)

        // 메인에서 받은 내 위치 (없으면 null → 전국 지도 그대로)
        val code = intent.getStringExtra("code")
        val dong = intent.getStringExtra("dong")
        val lat = intent.getDoubleExtra("lat", 0.0)
        val lng = intent.getDoubleExtra("lng", 0.0)

        // 지도가 다 열린 뒤 내 위치로 이동
        webMap.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                if (code == null) return
                // map.html 안의 자바스크립트 함수 호출
                view.evaluateJavascript("showMyLocation($lat, $lng);", null)
                if (dong != null) {
                    view.evaluateJavascript("focusDong('$code', '$dong');", null)
                } else {
                    view.evaluateJavascript("focusRegion('$code');", null)
                }
            }
        }

        val webSet = webMap.settings
        webSet.javaScriptEnabled = true   // 지도는 자바스크립트로 그려짐
        webSet.builtInZoomControls = true   // 두 손가락 확대/축소
        webSet.displayZoomControls = false   // +/- 버튼은 숨김

        // 앱 안의 assets 폴더 파일 (배경 지도는 인터넷 필요)
        webMap.loadUrl("file:///android_asset/map.html")

        btnMapBack.setOnClickListener {
            finish()
        }
    }
}
