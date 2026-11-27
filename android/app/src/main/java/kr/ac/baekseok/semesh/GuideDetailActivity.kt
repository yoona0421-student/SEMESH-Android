package kr.ac.baekseok.semesh

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.widget.Button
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
    private lateinit var btnDetailBack: Button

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
            tvProgress.visibility = android.view.View.VISIBLE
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
        if (checkable) {
            val chk = CheckBox(this)
            chk.text = item.title
            chk.textSize = 16f
            chk.setTypeface(null, Typeface.BOLD)
            chk.setPadding(0, 24, 0, 0)
            chk.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) checkedCount++ else checkedCount--
                updateProgress(total)
            }
            itemContainer.addView(chk)
        } else {
            val tvTitle = TextView(this)
            tvTitle.text = item.title
            tvTitle.textSize = 17f
            tvTitle.setTypeface(null, Typeface.BOLD)
            tvTitle.setPadding(0, 40, 0, 8)
            itemContainer.addView(tvTitle)
        }

        // 설명 (비어 있으면 생략)
        if (item.body.isNotEmpty()) {
            val tvBody = TextView(this)
            tvBody.text = item.body
            tvBody.textSize = 15f
            tvBody.setLineSpacing(0f, 1.2f)
            itemContainer.addView(tvBody)
        }

        // 전화 버튼: 전화 앱에 번호만 입력
        if (item.phone != null) {
            val btnCall = Button(this)
            btnCall.text = "전화 걸기 ${item.phone}"
            btnCall.setOnClickListener {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.phone}"))
                startActivity(intent)
            }
            itemContainer.addView(btnCall)
        }

        // 홈페이지 버튼: 브라우저로 열기
        if (item.url != null) {
            val btnWeb = Button(this)
            btnWeb.text = "홈페이지 열기"
            btnWeb.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                startActivity(intent)
            }
            itemContainer.addView(btnWeb)
        }
    }

    // "n / 13 확인" 갱신
    fun updateProgress(total: Int) {
        tvProgress.text = "$checkedCount / $total 확인"
    }
}
