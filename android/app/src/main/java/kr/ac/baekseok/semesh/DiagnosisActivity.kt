package kr.ac.baekseok.semesh

import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

// 안전 진단: 한 화면에서 4단계를 차례로 보여줌
// 1 기본 정보 → 2 자가 점검 → 3 계약서 체크 → 4 결과
class DiagnosisActivity : AppCompatActivity() {

    private lateinit var tvStep: TextView
    private lateinit var pbStep: ProgressBar
    private lateinit var btnPrev: TextView   // 버튼 모양을 바꾸려고 TextView에 클릭을 붙임
    private lateinit var btnNext: TextView

    // 1단계 입력
    private lateinit var rgHouseType: RadioGroup
    private lateinit var edtDeposit: EditText
    private lateinit var edtPrice: EditText
    private lateinit var edtLoan: EditText

    // 4단계 결과
    private lateinit var tvResultTitle: TextView
    private lateinit var tvResult: TextView

    // 단계 4개 (보이기/숨기기로 전환)
    private lateinit var steps: Array<LinearLayout>
    private val stepNames = arrayOf("기본 정보", "자가 점검", "계약서 체크", "결과")

    // 2·3단계 체크박스 8개
    private lateinit var checks: Array<CheckBox>

    private var current = 0   // 지금 단계 (0~3)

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

        // [이전]: 첫 단계면 화면 닫기
        btnPrev.setOnClickListener {
            if (current == 0) {
                finish()
            } else {
                showStep(current - 1)
            }
        }

        // [다음]: 1단계는 입력 확인, 3단계 다음에 결과 계산
        btnNext.setOnClickListener {
            if (current == 0) {
                if (checkStep1()) showStep(1)
            } else if (current == 1) {
                showStep(2)
            } else if (current == 2) {
                makeResult()
                showStep(3)
            } else {
                finish()
            }
        }
    }

    // n번째 단계만 보이기 + 버튼 글자·진행바 바꾸기
    fun showStep(n: Int) {
        current = n
        for (i in 0 until steps.size) {
            steps[i].visibility = if (i == n) View.VISIBLE else View.GONE
        }
        tvStep.text = "${n + 1} / 4  ${stepNames[n]}"
        pbStep.progress = n + 1
        btnPrev.text = if (n == 0) getString(R.string.btn_back) else getString(R.string.btn_prev)
        btnNext.text = if (n == 3) getString(R.string.btn_home) else getString(R.string.btn_next)
    }

    // 1단계 입력 확인
    fun checkStep1(): Boolean {
        if (rgHouseType.checkedRadioButtonId == -1) {
            Toast.makeText(applicationContext, "주택 유형을 선택하세요", Toast.LENGTH_SHORT).show()
            return false
        }
        if (edtDeposit.text.isEmpty() || edtPrice.text.isEmpty()) {
            Toast.makeText(applicationContext, "보증금과 시세를 모두 입력하세요", Toast.LENGTH_SHORT).show()
            return false
        }
        if (edtPrice.text.toString().toDouble() <= 0) {
            Toast.makeText(applicationContext, "시세는 0보다 커야 해요", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    // 결과 계산
    // 기준1: (보증금 + 대출) / 시세가 90% 넘으면 위험, 80% 넘으면 주의
    //        (HUG 보증 가입 한도 90%, 경매 낙찰가율 약 80%)
    // 기준2: 체크 안 한 항목이 있으면 주의
    // 최종 = 두 기준 중 나쁜 쪽
    fun makeResult() {
        val deposit = edtDeposit.text.toString().toDouble()
        val price = edtPrice.text.toString().toDouble()
        val loan = if (edtLoan.text.isEmpty()) 0.0 else edtLoan.text.toString().toDouble()   // 대출 칸은 비워도 됨 (0으로 계산)

        val ratio = (deposit + loan) / price * 100

        // 기준1 판정 (0 양호, 1 주의, 2 위험)
        var ratioLevel = 0
        if (ratio > 90) {
            ratioLevel = 2
        } else if (ratio > 80) {
            ratioLevel = 1
        }

        // 기준2: 체크 안 한 항목 모으기
        var missing = ""
        var missingCount = 0
        for (chk in checks) {
            if (!chk.isChecked) {
                missing += "· ${chk.text}\n"
                missingCount++
            }
        }
        val checkLevel = if (missingCount > 0) 1 else 0

        // 최종 판정
        var level = ratioLevel
        if (checkLevel > level) level = checkLevel
        val levelNames = arrayOf("양호", "주의", "위험")
        val levelColors = arrayOf(R.color.risk_low, R.color.risk_mid, R.color.risk_high)

        tvResultTitle.text = "진단 결과: ${levelNames[level]}"
        steps[3].setBackgroundColor(getColor(levelColors[level]))   // 결과 배경색

        // 결과 문장 만들기
        var result = ""

        result += "[1] 보증금 + 대출 비율: ${Math.round(ratio * 10) / 10.0}% → ${levelNames[ratioLevel]}\n"
        if (loan == 0.0) result += "(집주인 대출을 입력하지 않아 보증금만으로 계산했어요)\n"
        if (ratioLevel == 2) {
            result += "90%를 넘어 HUG 전세보증보험에 가입할 수 없는 수준이에요. 계약을 다시 생각해 보세요.\n"
        } else if (ratioLevel == 1) {
            result += "80%를 넘으면 집이 경매로 넘어갔을 때 보증금을 다 돌려받지 못할 수 있어요.\n"
        } else {
            result += "80% 이하로 비교적 안전한 범위예요.\n"
        }

        // 아파트가 아니면 공시가격 기준도 안내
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

        // 메인에서 받은 내 지역 등급 (참고용)
        val place = intent.getStringExtra("place")
        val regionGrade = intent.getStringExtra("grade")
        result += "\n[참고] 내 지역 위험등급: "
        result += if (place != null && regionGrade != null) {
            "$place · $regionGrade\n('안전'도 사기가 없다는 뜻이 아니라 다른 지역보다 상대적으로 낮다는 뜻이에요)"
        } else {
            "-\n(메인 화면에서 [내 위치 찾기]를 먼저 누르면 함께 보여요)"
        }

        result += "\n\n이 결과는 입력한 값으로 계산한 참고용이에요. 실제 계약 전에는 등기부등본과 " +
                "안심전세 앱 등으로 꼭 다시 확인하세요."

        tvResult.text = result
    }
}
