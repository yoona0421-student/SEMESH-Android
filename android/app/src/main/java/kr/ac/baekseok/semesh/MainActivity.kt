package kr.ac.baekseok.semesh

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

// 첫 화면: 내 위치 위험도 카드 + 메뉴 3개
class MainActivity : AppCompatActivity() {

    // 화면 위젯
    private lateinit var tvLocation: TextView
    private lateinit var tvGrade: TextView
    private lateinit var tvDetail: TextView
    private lateinit var layoutStats: LinearLayout
    private lateinit var tvStatLabel: Array<TextView>
    private lateinit var tvStatValue: Array<TextView>
    private lateinit var tvStatSub: Array<TextView>
    private lateinit var tvHelp: TextView
    // 버튼 모양을 바꾸려고 TextView·LinearLayout에 클릭을 붙임
    private lateinit var btnLocation: TextView
    private lateinit var btnMap: LinearLayout
    private lateinit var btnDiagnosis: LinearLayout
    private lateinit var btnGuide: LinearLayout

    private lateinit var dbHelper: DBHelper

    // 찾은 내 위치 (다른 화면에 넘겨줌, 못 찾으면 null)
    private var myLat: Double? = null
    private var myLng: Double? = null
    private var myCode: String? = null
    private var myDong: String? = null
    private var myPlace: String? = null
    private var myGrade: String? = null

    private val REQ_LOCATION = 100   // 권한 요청 번호

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        title = getString(R.string.title_main)

        tvLocation = findViewById(R.id.tvLocation)
        tvGrade = findViewById(R.id.tvGrade)
        tvDetail = findViewById(R.id.tvDetail)
        layoutStats = findViewById(R.id.layoutStats)
        tvStatLabel = arrayOf(findViewById(R.id.tvStat1Label), findViewById(R.id.tvStat2Label), findViewById(R.id.tvStat3Label))
        tvStatValue = arrayOf(findViewById(R.id.tvStat1Value), findViewById(R.id.tvStat2Value), findViewById(R.id.tvStat3Value))
        tvStatSub = arrayOf(findViewById(R.id.tvStat1Sub), findViewById(R.id.tvStat2Sub), findViewById(R.id.tvStat3Sub))
        tvHelp = findViewById(R.id.tvHelp)
        btnLocation = findViewById(R.id.btnLocation)
        btnMap = findViewById(R.id.btnMap)
        btnDiagnosis = findViewById(R.id.btnDiagnosis)
        btnGuide = findViewById(R.id.btnGuide)

        // 지역 등급 DB
        dbHelper = DBHelper(this)

        // [내 위치 찾기]: 권한이 있으면 바로 찾고, 없으면 먼저 허락받기
        btnLocation.setOnClickListener {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                getMyLocation()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    REQ_LOCATION
                )
            }
        }

        // 메뉴: 누르면 다른 화면으로 이동
        btnMap.setOnClickListener {
            val intent = Intent(applicationContext, MapActivity::class.java)
            // 내 위치를 찾았으면 지도에도 넘김
            if (myCode != null) {
                intent.putExtra("code", myCode)
                intent.putExtra("dong", myDong)
                intent.putExtra("lat", myLat)
                intent.putExtra("lng", myLng)
            }
            startActivity(intent)
        }
        btnDiagnosis.setOnClickListener {
            val intent = Intent(applicationContext, DiagnosisActivity::class.java)
            intent.putExtra("place", myPlace)
            intent.putExtra("grade", myGrade)
            startActivity(intent)
        }
        btnGuide.setOnClickListener {
            val intent = Intent(applicationContext, GuideActivity::class.java)
            startActivity(intent)
        }
        // 상담 번호: 전화 앱에 번호만 입력해 줌
        tvHelp.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:15338119"))
            startActivity(intent)
        }
    }

    // 권한 창에서 [허용]/[거부]를 누르면 불림
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_LOCATION) return
        var granted = false
        for (g in grantResults) {
            if (g == PackageManager.PERMISSION_GRANTED) granted = true
        }
        if (granted) {
            getMyLocation()
        } else {
            Toast.makeText(this, "위치 권한이 있어야 내 지역을 찾을 수 있어요", Toast.LENGTH_SHORT).show()
        }
    }

    // 1. GPS로 위도·경도 얻기
    private fun getMyLocation() {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        // GPS가 꺼져 있으면 와이파이 위치를 씀
        var provider = ""
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            provider = LocationManager.GPS_PROVIDER
        } else if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            provider = LocationManager.NETWORK_PROVIDER
        } else {
            Toast.makeText(this, "휴대폰 설정에서 위치(GPS)를 켜 주세요", Toast.LENGTH_SHORT).show()
            return
        }
        tvLocation.text = "위치를 찾는 중…"
        // 위치가 잡히면 한 번만 받고 멈춤
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                lm.removeUpdates(this)
                handler.removeCallbacksAndMessages(null)
                toAddress(loc.latitude, loc.longitude)
            }
        }
        try {
            lm.requestLocationUpdates(provider, 0L, 0f, listener, mainLooper)
            // 10초 안에 못 잡으면 마지막으로 알던 위치를 씀
            handler.postDelayed({
                lm.removeUpdates(listener)
                val last = lm.getLastKnownLocation(provider)
                if (last != null) {
                    toAddress(last.latitude, last.longitude)
                } else {
                    tvLocation.text = getString(R.string.main_location_none)
                    Toast.makeText(this, "위치를 찾지 못했어요. 잠시 후 다시 눌러 주세요", Toast.LENGTH_SHORT).show()
                }
            }, 10_000L)
        } catch (e: SecurityException) {
            Toast.makeText(this, "위치 권한이 없어요", Toast.LENGTH_SHORT).show()
        }
    }

    private val handler = Handler(Looper.getMainLooper())   // 10초 기다리기용

    // 2. 위도·경도 → 주소 글자 (인터넷 필요)
    private fun toAddress(lat: Double, lng: Double) {
        Geocoder(this, Locale.KOREA).getFromLocation(lat, lng, 5, object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<android.location.Address>) {
                val lines = ArrayList<String>()
                for (a in addresses) {
                    val line = a.getAddressLine(0)
                    if (line != null) lines.add(line)
                }
                // 화면을 바꿀 때는 runOnUiThread 안에서
                runOnUiThread { pickAddress(lines, lat, lng) }
            }

            override fun onError(errorMessage: String?) {
                runOnUiThread { showNotFound("주소 변환 실패 (인터넷 연결을 확인해 주세요)") }
            }
        })
    }

    // matchAddress()가 찾은 결과
    private var foundRegion: RegionInfo? = null
    private var foundDong: DongInfo? = null

    // 주소 후보(최대 5개) 중 가장 자세한 것 고르기
    // 점수: 서울 동까지 3 > 서울 밖 시군구 2 > 서울 구만 1
    private fun pickAddress(lines: ArrayList<String>, lat: Double, lng: Double) {
        var bestRegion: RegionInfo? = null
        var bestDong: DongInfo? = null
        var bestScore = 0
        for (line in lines) {
            matchAddress(line)
            val r = foundRegion
            if (r == null) continue
            var score = 1
            if (foundDong != null) {
                score = 3
            } else if (r.sido != "서울") {
                score = 2
            }
            if (score > bestScore) {
                bestScore = score
                bestRegion = r
                bestDong = foundDong
            }
        }
        if (bestRegion == null) {
            var firstLine = "주소 없음"
            if (lines.size > 0) firstLine = lines[0]
            showNotFound("이 지역의 자료를 찾지 못했어요: $firstLine")
            return
        }
        myLat = lat
        myLng = lng
        myCode = bestRegion.code
        myDong = null
        if (bestDong != null) myDong = bestDong.dong
        showRegion(bestRegion, bestDong)
    }

    // 3. 주소 한 줄 → 시도·시군구·동 → DB에서 찾기
    // 예) 서울특별시 강서구 화곡동 → 서울 / 강서구 / 화곡동
    private fun matchAddress(line: String) {
        foundRegion = null
        foundDong = null

        // 띄어쓰기로 나누고 '대한민국'은 뺌
        val words = line.split(" ")
        val tokens = ArrayList<String>()
        for (w in words) {
            if (w != "" && w != "대한민국") tokens.add(w)
        }

        // 시도가 몇 번째 단어인지
        var sidoIdx = -1
        for (i in 0 until tokens.size) {
            if (sidoNames(tokens[i]).size > 0) {
                sidoIdx = i
                break
            }
        }
        if (sidoIdx == -1) return
        val sidoList = sidoNames(tokens[sidoIdx])

        // 시도 다음 두 단어
        var first = ""
        var second = ""
        if (sidoIdx + 1 < tokens.size) first = tokens[sidoIdx + 1]
        if (sidoIdx + 2 < tokens.size) second = tokens[sidoIdx + 2]

        // 시군구 이름 후보 (수원시 영통구 → 수원영통구)
        val candidates = ArrayList<String>()
        if (first.endsWith("시") && second.endsWith("구")) {
            candidates.add(first.substring(0, first.length - 1) + second)
        }
        candidates.add(oldGuName(first))
        if (sidoList.contains("세종")) candidates.add("세종시")   // 세종은 시군구가 없음

        val region = dbHelper.findRegion(sidoList, candidates)
        if (region == null) return
        foundRegion = region

        // 서울이면 동까지 찾기
        if (region.sido == "서울") {
            for (i in sidoIdx + 2 until tokens.size) {
                val w = tokens[i]
                if (w.endsWith("동") || isGaName(w)) {
                    foundDong = dbHelper.findDong(region.code, w)
                    break
                }
            }
        }
    }

    // '종로5가'처럼 숫자+가 로 끝나는지
    private fun isGaName(w: String): Boolean {
        if (w.length < 2) return false
        return w.endsWith("가") && w[w.length - 2].isDigit()
    }

    // 주소의 시도 이름 → DB의 시도 이름 (아니면 빈 목록)
    private fun sidoNames(word: String): ArrayList<String> {
        val list = ArrayList<String>()
        if (word.startsWith("서울")) list.add("서울")
        else if (word.startsWith("부산")) list.add("부산")
        else if (word.startsWith("대구")) list.add("대구")
        else if (word.startsWith("인천")) list.add("인천")
        else if (word.startsWith("광주광역")) list.add("광주")
        else if (word.startsWith("대전")) list.add("대전")
        else if (word.startsWith("울산")) list.add("울산")
        else if (word.startsWith("세종")) list.add("세종")
        else if (word.startsWith("경기")) list.add("경기")
        else if (word.startsWith("강원")) list.add("강원")
        else if (word.startsWith("충청북") || word == "충북") list.add("충북")
        else if (word.startsWith("충청남") || word == "충남") list.add("충남")
        else if (word.startsWith("전라북") || word.startsWith("전북")) list.add("전북")
        // 2026.7 광주·전남 통합 → 둘 다 찾아봄
        else if (word.startsWith("전남광주")) {
            list.add("광주")
            list.add("전남")
        }
        else if (word.startsWith("전라남") || word == "전남") list.add("전남")
        else if (word.startsWith("경상북") || word == "경북") list.add("경북")
        else if (word.startsWith("경상남") || word == "경남") list.add("경남")
        else if (word.startsWith("제주")) list.add("제주")
        return list
    }

    // 2026.7 새로 생긴 구 → DB의 옛 구 이름
    private fun oldGuName(gu: String): String {
        if (gu == "서해구" || gu == "검단구") return "서구"
        if (gu == "영종구" || gu == "제물포구") return "중구"
        return gu
    }

    // 4. 위험도 카드 채우기
    private fun showRegion(r: RegionInfo, d: DongInfo?) {
        var place = r.sido + " " + r.sigungu
        if (d != null) place += " " + d.dong
        tvLocation.text = place
        btnLocation.text = getString(R.string.main_btn_relocate)   // 한 번 찾은 뒤에는 "다시 찾기"

        // 등급 배지 (서울은 동 등급)
        var grade = r.grade
        if (d != null) grade = d.grade
        tvGrade.text = grade
        if (grade == "고위험") {
            tvGrade.setBackgroundResource(R.drawable.bg_badge_high)
            tvGrade.setTextColor(getColor(R.color.risk_high_text))
        } else if (grade == "주의") {
            tvGrade.setBackgroundResource(R.drawable.bg_badge_mid)
            tvGrade.setTextColor(getColor(R.color.risk_mid_text))
        } else {
            tvGrade.setBackgroundResource(R.drawable.bg_badge_low)
            tvGrade.setTextColor(getColor(R.color.risk_low_text))
        }
        tvGrade.visibility = View.VISIBLE

        // 안전 진단 화면에 넘겨줄 값
        myPlace = place
        myGrade = grade

        // 숫자 칸 3개 (서울과 그 밖의 지역이 다름)
        var detail = ""
        if (d != null) {
            setStat(0, "서울 순위", "${d.seoulRank}위", "310곳 중")
            setStat(1, "피해율", "${round1(d.ratio)}배", "전국 평균 대비")
            setStat(2, "피해주택", "${d.damage}건", "전세 ${d.contracts}건")
            detail += "[${r.sigungu}] ${r.grade} · 전국 255곳 중 ${r.rank}위 · 피해주택 누적 ${r.damage}건\n"
            if (d.lowData) detail += "※ 전세 계약이 적어 같은 구 평균에 가깝게 추정한 값이에요\n"
        } else {
            setStat(0, "전국 순위", "${r.rank}위", "255곳 중")
            setStat(1, "피해주택", "${r.damage}건", "누적")
            setStat(2, "보증사고", "${round1(r.accident)}건", "월평균")
        }
        layoutStats.visibility = View.VISIBLE

        detail += "등급은 다른 지역과 비교한 상대 위험도예요. '안전'도 사기가 없다는 뜻은 아니에요."
        tvDetail.text = detail
    }

    // 소수 첫째 자리까지 반올림 (11.48 → 11.5)
    private fun round1(x: Double): Double {
        return Math.round(x * 10) / 10.0
    }

    // 숫자 칸 하나 채우기 (i: 0~2)
    private fun setStat(i: Int, label: String, value: String, sub: String) {
        tvStatLabel[i].text = label
        tvStatValue[i].text = value
        tvStatSub[i].text = sub
    }

    // 못 찾았을 때 안내
    private fun showNotFound(msg: String) {
        tvLocation.text = getString(R.string.main_location_none)
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}
