package com.example.kpappercutting.data.repository

import android.content.Context
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.CultureContent
import com.example.kpappercutting.data.model.CultureEra
import com.example.kpappercutting.data.model.CulturePattern
import com.example.kpappercutting.data.model.CultureTechnique
import com.example.kpappercutting.data.model.HistorySection
import com.example.kpappercutting.data.model.PatternStep
import org.json.JSONObject

interface CultureRepository {
    fun getCultureContent(): CultureContent
}

class DefaultCultureRepository(private val context: Context) : CultureRepository {

    override fun getCultureContent(): CultureContent {
        return CultureContent(
            eras = defaultCultureEras, // 剪纸史建议以后也按此逻辑抽离
            techniques = defaultCultureTechniques,
            patterns = loadPatternsFromJson()
        )
    }

    private fun loadPatternsFromJson(): List<CulturePattern> {
        val patterns = mutableListOf<CulturePattern>()
        try {
            // 1. 读取 Assets 里的 JSON
            val jsonString = context.assets.open("culture_data.json")
                .bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)
            val patternsArray = root.getJSONArray("patterns")

            // 2. 解析每一项
            for (i in 0 until patternsArray.length()) {
                val obj = patternsArray.getJSONObject(i)
                val title = obj.getString("title")
                val iconName = obj.getString("iconName")
                val desc = obj.getString("generalDescription")

                // 转换图标 ID
                val iconResId = context.resources.getIdentifier(iconName, "drawable", context.packageName)

                // 解析步骤
                val stepsArray = obj.getJSONArray("steps")
                val stepList = mutableListOf<PatternStep>()
                for (j in 0 until stepsArray.length()) {
                    val sObj = stepsArray.getJSONObject(j)
                    val imgName = sObj.getString("img")
                    val imgResId = context.resources.getIdentifier(imgName, "drawable", context.packageName)

                    stepList.add(PatternStep(
                        stepNumber = sObj.getInt("num"),
                        instruction = sObj.getString("text"),
                        imageResId = if (imgResId != 0) imgResId else R.drawable.pattern_1 // 兜底图
                    ) )
                }

                patterns.add(CulturePattern(
                    iconResId = if (iconResId != 0) iconResId else R.drawable.pattern_1,
                    title = title,
                    generalDescription = desc,
                    steps = stepList
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return patterns
    }
}


private val defaultCultureEras = listOf(
    CultureEra(
        title = "春秋至",
        subtitle = "秦汉",
        emoji = "🏺",
        imageTitle = "早期纹样",
        description = "剪纸在这一时期更多以镂空饰片和礼俗装饰的形态出现，材料与工艺仍在发展...",
        scrollSections = emptyList()
    ),
    CultureEra(
        title = "魏晋南",
        subtitle = "北朝",
        emoji = "🕊️",
        imageTitle = "佛影窗花",
        description = "随着宗教文化与民间装饰艺术交织，剪纸逐渐从礼仪附属走向更明确的观赏表达...",
        scrollSections = emptyList()
    ),
    CultureEra(
        title = "隋唐至",
        subtitle = "五代",
        emoji = "🪷",
        imageTitle = "盛唐祥瑞",
        description = "如果把中华剪纸史比作一幅长卷，那隋唐五代几乎是最舒展的一段。社会繁荣、节俗兴盛...",
        scrollSections = listOf(
            HistorySection(
                tag = "简 介",
                content = "如果把中华剪纸史比作一幅长卷，那隋唐五代（尤其是大唐），绝对是浓墨重彩、气韵全开的高光篇章。历经四百年乱世终结，隋代一统天下、社会复苏，到唐代迎来贞观、开元两大盛世。在这个时期，造纸术已经完全普及，纸张质量大幅提升，成本下降，这让剪纸彻底从上层贵族走向了平民百姓。剪纸不再仅仅是祭祀、招魂的礼仪附属品，而是全面融入了大众的日常生活。"
            ),
            HistorySection(
                tag = "开 篇",
                content = "大唐剪纸能火遍全国，首先离不开纸张自由。隋代之前，纸张品类少、产量低、价格贵，剪纸只能是少数人的玩物；到了唐代，造纸业直接开挂，麻纸、楮皮纸、竹纸等十几种纸张轮番登场，产量飙升、质量拔高、价格跳水，纸制品彻底融入民间日常。有了充足的“创作画布”，再加上盛唐开放包容的文化氛围，剪纸不再是简单的手工小技，而是顺着民俗的脉络，疯狂渗透到节日、信仰、生活、礼仪的每一个角落，上至宫廷贵族赏玩赐赠，下至平民百姓剪制日用，真正实现了“全民皆可剪，处处皆有纸”的普及盛景。"
            ),
            HistorySection(
                tag = "第 一 卷",
                content = "对唐人来说，过节的氛围感，全靠剪纸拉满。从立春到七夕，每一个传统节日，剪纸都是标配，甚至被写进唐诗、载入史册，成为刻在基因里的节日仪式。立春和人日（正月初七），是唐代剪纸最热闹的时刻。隋代就流行的剪彩习俗，到唐代彻底风靡：立春日，上至士大夫府邸，下至平民小院，人人剪纸为小幡、春蝶、春钱，姑娘们把彩胜插在发间、缀在花枝，街头满眼都是灵动的春日剪纸；人日则要剪彩为人、镂金箔为胜，贴在屏风、戴在头鬓，寄托迎新纳福的心愿。就连唐诗里都满是这份美好：温庭筠写“人胜参差剪”，杜甫叹“胜里金花巧耐寒”，徐延寿更是描绘闺妇剪纸的灵动——“叶催情缀色，花寄手成春”，连夫君都忍不住赞叹“何处不如真”。甚至皇家也跟风，唐宗立春会赐臣下彩胜，金银幡胜赏给亲王重臣，普通春幡发给小官，把剪纸变成了皇家恩赐的信物。"
            )
        )
    ),
    CultureEra(
        title = "宋辽元",
        subtitle = "时代",
        emoji = "🏮",
        imageTitle = "市井雅趣",
        description = "宋元时期市民文化活跃，剪纸更贴近日常生活，窗花、灯彩和岁时装饰的应用明显增加...",
        scrollSections = emptyList()
    ),
    CultureEra(
        title = "明代至",
        subtitle = "清代",
        emoji = "🦋",
        imageTitle = "民俗高峰",
        description = "到了明清，剪纸真正进入民间普及与地方风格繁盛的高峰期。各地题材、刀法和构图语言逐渐分化...",
        scrollSections = emptyList()
    )
)

private val defaultCultureTechniques = listOf(
    CultureTechnique(R.drawable.skill_1, "剪刻技法"),
    CultureTechnique(R.drawable.skill_2, "折剪技法"),
    CultureTechnique(R.drawable.skill_3, "创作方法")
)