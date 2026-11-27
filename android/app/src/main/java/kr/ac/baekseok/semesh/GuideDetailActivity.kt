package kr.ac.baekseok.semesh

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// 가이드 상세: 받은 주제 번호로 내용을 꺼내 화면에 그림
class GuideDetailActivity : AppCompatActivity() {

    private lateinit var tvIntro: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvSource: TextView
    private lateinit var itemContainer: LinearLayout
    private lateinit var btnDetailBack: TextView

    private var checkedCount = 0   // 체크한 개수

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_guide_detail)

        tvIntro = findViewById(R.id.tvIntro)
        tvProgress = findViewById(R.id.tvProgress)
        tvSource = findViewById(R.id.tvSource)
        itemContainer = findViewById(R.id.itemContainer)
        btnDetailBack = findViewById(R.id.btnDetailBack)

        // 앞 화면에서 보낸 주제 번호
        val index = intent.getIntExtra("topic", 0)
        val topic = GuideData().topics[index]

        title = topic.title
        tvIntro.text = topic.intro
        tvSource.text = "출처: ${topic.source}"

        // 체크리스트면 "n / 13 확인" 보이기
        if (topic.checkable) {
            tvProgress.visibility = View.VISIBLE
            updateProgress(topic.items.size)
        }

        // 항목을 하나씩 추가
        for (item in topic.items) {
            addItem(item, topic.checkable, topic.items.size)
        }

        btnDetailBack.setOnClickListener {
            finish()
        }
    }

    // 항목 1개 = 제목(또는 체크박스) + 설명 + 전화·홈페이지 버튼
    fun addItem(item: GuideItem, checkable: Boolean, total: Int) {
        // 항목 1개를 흰 카드 1장에 담는다
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.bg_card)
        card.elevation = 4f
        card.setPadding(44, 40, 44, 40)
        addSpace(itemContainer, 28)   // 카드 사이 간격
        itemContainer.addView(card)

        // 제목 (체크리스트면 체크박스)
        if (checkable) {
            val chk = CheckBox(this)
            chk.text = item.title
            chk.textSize = 15f
            chk.setTypeface(null, Typeface.BOLD)
            chk.setTextColor(getColor(R.color.text_main))
            chk.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) checkedCount++ else checkedCount--
                updateProgress(total)
            }
            card.addView(chk)
        } else {
            val tvTitle = TextView(this)
            tvTitle.text = item.title
            tvTitle.textSize = 16f
            tvTitle.setTypeface(null, Typeface.BOLD)
            tvTitle.setTextColor(getColor(R.color.text_main))
            card.addView(tvTitle)
        }

        // 설명 (비어 있으면 생략)
        if (item.body.isNotEmpty()) {
            val tvBody = TextView(this)
            tvBody.text = item.body
            tvBody.textSize = 14f
            tvBody.setTextColor(getColor(R.color.text_sub))
            tvBody.setLineSpacing(0f, 1.25f)
            if (checkable) {
                tvBody.setPadding(96, 0, 0, 0)   // 체크박스 글자와 줄 맞춤
            } else {
                tvBody.setPadding(0, 12, 0, 0)
            }
            card.addView(tvBody)
        }

        // 전화 버튼: 전화 앱에 번호만 입력
        if (item.phone != null) {
            addSpace(card, 28)
            val btnCall = makeButton("전화 걸기 ${item.phone}")
            btnCall.setOnClickListener {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.phone}"))
                startActivity(intent)
            }
            card.addView(btnCall)
        }

        // 홈페이지 버튼: 브라우저로 열기
        if (item.url != null) {
            addSpace(card, 20)
            val btnWeb = makeButton("홈페이지 열기")
            btnWeb.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                startActivity(intent)
            }
            card.addView(btnWeb)
        }
    }

    // 테두리 버튼 만들기 (뒤로 버튼과 같은 모양)
    fun makeButton(text: String): TextView {
        val btn = TextView(this)
        btn.text = text
        btn.textSize = 14f
        btn.setTypeface(null, Typeface.BOLD)
        btn.setTextColor(getColor(R.color.primary))
        btn.setBackgroundResource(R.drawable.bg_btn_outline)
        btn.gravity = Gravity.CENTER
        btn.setPadding(0, 28, 0, 28)
        return btn
    }

    // 빈 칸 넣기 (parent 안에 높이 h만큼)
    fun addSpace(parent: LinearLayout, h: Int) {
        val space = View(this)
        space.minimumHeight = h
        parent.addView(space)
    }

    // "n / 13 확인" 갱신
    fun updateProgress(total: Int) {
        tvProgress.text = "$checkedCount / $total 확인"
    }
}
