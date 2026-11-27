package kr.ac.baekseok.semesh

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// DB에서 꺼낸 시군구 정보
class RegionInfo(
    val code: String, val sido: String, val sigungu: String, val grade: String,
    val rank: Int, val damage: Int, val accident: Double
)

// DB에서 꺼낸 서울 동 정보
class DongInfo(
    val dong: String, val grade: String, val seoulRank: Int, val damage: Int,
    val contracts: Int, val ratio: Double, val lowData: Boolean
)

// 지역 등급 DB (수업 myDBHelper와 같은 구조)
// 마지막 숫자 2 = DB 버전. CSV가 바뀌면 1 올림
class DBHelper(private val context: Context) :
    SQLiteOpenHelper(context, "semeshDB", null, 2) {

    // 앱 설치 후 처음 한 번: 테이블 3개 만들고 CSV 넣기
    // regionTBL 시군구 255곳 / dongTBL 서울 동 310곳 / dongAliasTBL 동 이름 대응표
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE regionTBL (code CHAR(5) PRIMARY KEY, sido TEXT, sigungu TEXT, grade TEXT, " +
                "rank INTEGER, score REAL, damage INTEGER, damageRate REAL, accident REAL, " +
                "accidentRate REAL, accidentRateEB REAL, scoreR INTEGER);"
        )
        db.execSQL(
            "CREATE TABLE dongTBL (code CHAR(5), sigungu TEXT, dong TEXT, admDongs TEXT, grade TEXT, " +
                "seoulRank INTEGER, damage INTEGER, contracts INTEGER, damageRate REAL, ratio REAL, " +
                "lowData INTEGER, PRIMARY KEY (code, dong));"
        )
        db.execSQL("CREATE TABLE dongAliasTBL (code CHAR(5), name TEXT, dong TEXT, PRIMARY KEY (code, name));")

        // 한꺼번에 저장해서 빠르게
        db.beginTransaction()
        try {
            insertCsv(db, "region.csv", "regionTBL", 12)
            insertCsv(db, "seoul_dong.csv", "dongTBL", 11)
            insertCsv(db, "seoul_dong_alias.csv", "dongAliasTBL", 3)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // DB 버전이 오르면 지우고 새로 만들기
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS regionTBL")
        db.execSQL("DROP TABLE IF EXISTS dongTBL")
        db.execSQL("DROP TABLE IF EXISTS dongAliasTBL")
        onCreate(db)
    }

    // 시도·시군구 이름으로 지역 찾기 (없으면 null)
    fun findRegion(sidoList: ArrayList<String>, sigunguCandidates: ArrayList<String>): RegionInfo? {
        val db = readableDatabase
        for (sigungu in sigunguCandidates) {
            for (sido in sidoList) {
                val c = db.rawQuery(
                    "SELECT code, sido, sigungu, grade, rank, damage, accident FROM regionTBL " +
                        "WHERE sido = ? AND sigungu = ?;", arrayOf(sido, sigungu)
                )
                if (c.moveToFirst()) {
                    val info = RegionInfo(
                        c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                        c.getInt(4), c.getInt(5), c.getDouble(6)
                    )
                    c.close()
                    return info
                }
                c.close()
            }
        }
        return null
    }

    // 서울 동 찾기: 동 이름 → 동 그룹 → 등급
    fun findDong(code: String, name: String): DongInfo? {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT d.dong, d.grade, d.seoulRank, d.damage, d.contracts, d.ratio, d.lowData " +
                "FROM dongAliasTBL a JOIN dongTBL d ON a.code = d.code AND a.dong = d.dong " +
                "WHERE a.code = ? AND a.name = ?;", arrayOf(code, name)
        )
        if (!c.moveToFirst()) {
            c.close()
            return null
        }
        val info = DongInfo(
            c.getString(0), c.getString(1), c.getInt(2), c.getInt(3),
            c.getInt(4), c.getDouble(5), c.getInt(6) == 1
        )
        c.close()
        return info
    }

    // CSV를 한 줄씩 읽어 테이블에 넣기
    private fun insertCsv(db: SQLiteDatabase, fileName: String, table: String, columnCount: Int) {
        val reader = context.assets.open(fileName).bufferedReader()
        var line = reader.readLine()   // 첫 줄은 제목이라 버림
        line = reader.readLine()
        while (line != null) {
            val values = line.split(",")
            // 칸 수가 다르면 값이 밀리므로 바로 오류
            if (values.size != columnCount) {
                throw Exception("$fileName 열 개수 ${values.size}개 ≠ $table ${columnCount}개")
            }
            // INSERT 문장 만들기 (True/False는 1/0으로)
            var sql = "INSERT INTO $table VALUES ("
            for (i in 0 until columnCount) {
                var v = values[i]
                if (v == "True") v = "1"
                if (v == "False") v = "0"
                if (i > 0) sql += ","
                sql += "'$v'"
            }
            sql += ");"
            db.execSQL(sql)
            line = reader.readLine()
        }
        reader.close()
    }
}
