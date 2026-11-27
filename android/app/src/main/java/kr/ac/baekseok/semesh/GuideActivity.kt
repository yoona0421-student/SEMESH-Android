package kr.ac.baekseok.semesh

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// 가이드 메뉴: 카드를 누르면 상세 화면으로 주제 번호를 넘김
class GuideActivity : AppCompatActivity() {

    private lateinit var cards: Array<LinearLayout>
    private lateinit var btnGuideBack: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_guide)
        title = getString(R.string.title_guide)

        // 카드 순서 = GuideData.kt 주제 순서
        cards = arrayOf(
            findViewById(R.id.guide0), findViewById(R.id.guide1), findViewById(R.id.guide2),
            findViewById(R.id.guide3), findViewById(R.id.guide4), findViewById(R.id.guide5),
            findViewById(R.id.guide6)
        )
        btnGuideBack = findViewById(R.id.btnGuideBack)

        for (i in 0 until cards.size) {
            cards[i].setOnClickListener {
                val intent = Intent(applicationContext, GuideDetailActivity::class.java)
                intent.putExtra("topic", i)   // "topic"이라는 이름으로 번호 i를 보냄
                startActivity(intent)
            }
        }

        btnGuideBack.setOnClickListener {
            finish()
        }
    }
}
