package kr.ac.baekseok.semesh

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

// 안전 진단 화면: 1 기본 정보 → 2 자가 점검 → 3 계약서 체크 → 4 결과
class DiagnosisActivity : AppCompatActivity() {

    private lateinit var tvStep: TextView
    private lateinit var pbStep: ProgressBar
    private lateinit var btnPrev: Button
    private lateinit var btnNext: Button

    // 1단계 입력
    private lateinit var rgHouseType: RadioGroup
    private lateinit var edtDeposit: EditText
    private lateinit var edtPrice: EditText
    private lateinit var edtLoan: EditText   // 집주인 대출(선택)

    // 4단계 결과
    private lateinit var tvResultTitle: TextView
    private lateinit var tvResult: TextView

    // 단계별 묶음(LinearLayout)을 배열에 넣어 두면 번호(0~3)로 쉽게 보이기/숨기기 할 수 있다
    private lateinit var steps: Array<LinearLayout>
    private val stepNames = arrayOf("기본 정보", "자가 점검", "계약서 체크", "결과")

    // 2·3단계 체크박스 전체 (결과 계산 때 몇 개 체크했는지 셀 때 사용)
    private lateinit var checks: Array<CheckBox>

    private var current = 0 // 지금 보고 있는 단계 (0부터 시작)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diagnosis)
        title = getString(R.string.title_diagnosis)

        tvStep = findViewById(R.id.tvStep)
        pbStep = findViewById(R.id.pbStep)
        btnPrev = findViewById(R.id.btnPrev)
        btnNext = findViewById(R.id.btnNext)
        rgHouseType = findViewById(R.id.rgHouseType)
        edtDeposit = findViewById(R.id.edtDeposit)
        edtPrice = findViewById(R.id.edtPrice)
        edtLoan = findViewById(R.id.edtLoan)
        tvResultTitle = findViewById(R.id.tvResultTitle)
        tvResult = findViewById(R.id.tvResult)

        steps = arrayOf(
            findViewById(R.id.step1), findViewById(R.id.step2),
            findViewById(R.id.step3), findViewById(R.id.step4)
        )
        checks = arrayOf(
            findViewById(R.id.chkRegistry), findViewById(R.id.chkOwner),
            findViewById(R.id.chkTax), findViewById(R.id.chkInsurance),
            findViewById(R.id.chkAgent), findViewById(R.id.chkAccount),
            findViewById(R.id.chkSpecial), findViewById(R.id.chkMoveIn)
        )

        showStep(0)

        btnPrev.setOnClickListener {
            if (current == 0) {
                finish() // 첫 단계에서 [뒤로]를 누르면 메인으로
            } else {
                showStep(current - 1)
            }
        }

        btnNext.setOnClickListener {
            when (current) {
                0 -> {
                    // 1단계는 입력이 비어 있으면 다음으로 넘어가지 않음
                    if (!checkStep1()) return@setOnClickListener
                    showStep(1)
                }
                1 -> showStep(2)
                2 -> {
                    makeResult()  // 결과 문장을 만든 뒤
                    showStep(3)   // 결과 화면으로
                }
                3 -> finish()     // 결과 화면에서는 [홈으로]
            }
        }
    }//onCreate()

    // n번째 단계만 보이고 나머지는 숨긴다. 버튼 글자와 진행바도 함께 바꾼다.
    fun showStep(n: Int) {
        current = n
        for (i in steps.indices) {
            steps[i].visibility = if (i == n) View.VISIBLE else View.GONE
        }
        tvStep.text = "${n + 1} / 4  ${stepNames[n]}"
        pbStep.progress = n + 1
        btnPrev.text = if (n == 0) getString(R.string.btn_back) else getString(R.string.btn_prev)
        btnNext.text = if (n == 3) getString(R.string.btn_home) else getString(R.string.btn_next)
    }

    // 1단계 입력값 검사: 주택 유형 선택 + 숫자 2개 입력
    fun checkStep1(): Boolean {
        if (rgHouseType.checkedRadioButtonId == -1) {
            Toast.makeText(applicationContext, "주택 유형을 선택하세요", Toast.LENGTH_SHORT).show()
            return false
        }
        if (edtDeposit.text.isEmpty() || edtPrice.text.isEmpty()) {
            Toast.makeText(applicationContext, "보증금과 시세를 모두 입력하세요", Toast.LENGTH_SHORT).show()
            return false
        }
        // 시세가 0이면 나눗셈을 할 수 없다
        if (edtPrice.text.toString().toDouble() <= 0) {
            Toast.makeText(applicationContext, "시세는 0보다 커야 해요", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    // 결과 만들기
    //
    // [판정 기준과 출처]
    //  ① 부채비율 = (전세 보증금 + 집주인 대출) ÷ 매매 시세 × 100
    //     - 90% 초과 → 위험 : HUG 전세보증금반환보증은 (보증금 + 선순위채권)이 주택가격의 90% 이내여야
    //                        가입할 수 있다 (2023.5 강화, 2024.1부터 갱신도 90%). 넘으면 보증보험 가입이 거절된다.
    //     - 80% 초과 → 주의 : 경매 평균 낙찰가율이 약 80%라서, 이보다 높으면 집이 경매로 넘어갔을 때
    //                        보증금을 다 돌려받지 못할 수 있다 (언론·업계에서 통상 쓰는 '깡통전세' 위험 신호).
    //     - 80% 이하 → 양호
    //     집주인 대출을 비워 두면 0으로 계산 → 이때는 보통의 '전세가율'과 같다.
    //  ② 체크리스트: 8개 항목 모두 공식 기관이 계약 전·중에 권하는 확인 사항이라
    //     항목마다 점수를 매기지 않고, 확인하지 않은 항목이 하나라도 있으면 '주의'로 본다.
    //  ③ 최종 판정 = ①과 ② 중 더 나쁜 쪽
    //  ④ 지역 위험등급(메인 화면에서 찾은 값)은 집 한 채의 위험이 아니라 '지역끼리 비교한 값'이라
    //     최종 판정에는 넣지 않고 참고로만 보여준다.
    fun makeResult() {
        val deposit = edtDeposit.text.toString().toDouble()
        val price = edtPrice.text.toString().toDouble()
        // 대출 칸은 비워 둘 수 있다 → 비었으면 0
        val loan = if (edtLoan.text.isEmpty()) 0.0 else edtLoan.text.toString().toDouble()

        val ratio = (deposit + loan) / price * 100

        // ① 부채비율 판정 (0=양호, 1=주의, 2=위험)
        val ratioLevel = when {
            ratio > 90 -> 2
            ratio > 80 -> 1
            else -> 0
        }

        // ② 체크 안 한 항목 모으기
        var missing = ""
        var missingCount = 0
        for (chk in checks) {
            if (!chk.isChecked) {
                missing += "· ${chk.text}\n"
                missingCount++
            }
        }
        val checkLevel = if (missingCount > 0) 1 else 0

        // ③ 최종 판정: 둘 중 큰 값
        val level = maxOf(ratioLevel, checkLevel)
        val levelNames = arrayOf("양호", "주의", "위험")
        val levelColors = arrayOf(R.color.risk_low, R.color.risk_mid, R.color.risk_high)

        tvResultTitle.text = "진단 결과: ${levelNames[level]}"
        steps[3].setBackgroundColor(getColor(levelColors[level]))  // 결과 영역 배경색

        // ── 결과 문장 ──
        var result = ""

        result += "[1] 보증금 + 대출 비율: ${"%.1f".format(ratio)}% → ${levelNames[ratioLevel]}\n"
        if (loan == 0.0) result += "(집주인 대출을 입력하지 않아 보증금만으로 계산했어요)\n"
        result += when (ratioLevel) {
            2 -> "90%를 넘어 HUG 전세보증보험에 가입할 수 없는 수준이에요. 계약을 다시 생각해 보세요.\n"
            1 -> "80%를 넘으면 집이 경매로 넘어갔을 때 보증금을 다 돌려받지 못할 수 있어요.\n"
            else -> "80% 이하로 비교적 안전한 범위예요.\n"
        }

        // 빌라·오피스텔·다가구는 시세를 알기 어렵고, HUG는 공시가격의 140%를 주택가격으로 보는 경우가 많다
        val typeId = rgHouseType.checkedRadioButtonId
        val houseType = findViewById<RadioButton>(typeId).text.toString()
        if (houseType != "아파트") {
            result += "※ $houseType 은(는) 시세가 부풀려진 경우가 많아요. " +
                    "보증금이 공시가격의 126% 이내인지도 확인하세요 (HUG 보증 기준).\n"
        }

        result += "\n[2] 체크리스트: ${checks.size - missingCount} / ${checks.size}개 확인 → ${levelNames[checkLevel]}\n"
        if (missingCount > 0) {
            result += "아래 항목을 다시 확인해 보세요\n$missing"
        } else {
            result += "모든 항목을 확인했어요\n"
        }

        // ④ 메인 화면에서 넘겨준 지역 위험등급 (없으면 안내)
        val place = intent.getStringExtra("place")
        val regionGrade = intent.getStringExtra("grade")
        result += "\n[참고] 내 지역 위험등급: "
        result += if (place != null && regionGrade != null) {
            "$place · $regionGrade\n('안전'도 사기가 없다는 뜻이 아니라 다른 지역보다 상대적으로 낮다는 뜻이에요)"
        } else {
            "-\n(메인 화면에서 [내 위치로 확인하기]를 먼저 누르면 함께 보여요)"
        }

        result += "\n\n이 결과는 입력한 값으로 계산한 참고용이에요. 실제 계약 전에는 등기부등본과 " +
                "안심전세 앱 등으로 꼭 다시 확인하세요."

        tvResult.text = result
    }
}//DiagnosisActivity
