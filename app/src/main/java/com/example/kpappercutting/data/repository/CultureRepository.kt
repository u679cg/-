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
        // 读取JSON文件中的数据
        val erasData = loadErasFromJson()

        return CultureContent(
            // 如果JSON解析失败，降级使用代码中写死的备用数据
            eras = if (erasData.isNotEmpty()) erasData else defaultCultureEras,
            techniques = defaultCultureTechniques,
            patterns = loadPatternsFromJson()
        )
    }

    // --- 新增：从 JSON 读取剪纸史数据 ---
    private fun loadErasFromJson(): List<CultureEra> {
        val eras = mutableListOf<CultureEra>()
        try {
            val jsonString = context.assets.open("culture_data.json")
                .bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)

            if (!root.has("eras")) return emptyList()

            val erasArray = root.getJSONArray("eras")

            for (i in 0 until erasArray.length()) {
                val obj = erasArray.getJSONObject(i)
                val title = obj.getString("title")
                val subtitle = obj.getString("subtitle")
                val emoji = obj.getString("emoji")
                val imageTitle = obj.getString("imageTitle")
                val description = obj.getString("description")

                val sectionsArray = obj.getJSONArray("scrollSections")
                val sectionList = mutableListOf<HistorySection>()

                for (j in 0 until sectionsArray.length()) {
                    val sObj = sectionsArray.getJSONObject(j)
                    sectionList.add(
                        HistorySection(
                            tag = sObj.getString("tag"),
                            content = sObj.getString("content")
                        )
                    )
                }

                eras.add(
                    CultureEra(
                        title = title,
                        subtitle = subtitle,
                        emoji = emoji,
                        imageTitle = imageTitle,
                        description = description,
                        scrollSections = sectionList
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return eras
    }

    // --- 保留：从 JSON 读取经典纹样 ---
    private fun loadPatternsFromJson(): List<CulturePattern> {
        val patterns = mutableListOf<CulturePattern>()
        try {
            val jsonString = context.assets.open("culture_data.json")
                .bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)
            val patternsArray = root.getJSONArray("patterns")

            for (i in 0 until patternsArray.length()) {
                val obj = patternsArray.getJSONObject(i)
                val title = obj.getString("title")
                val iconName = obj.getString("iconName")
                val desc = obj.getString("generalDescription")

                val iconResId = context.resources.getIdentifier(iconName, "drawable", context.packageName)

                val stepsArray = obj.getJSONArray("steps")
                val stepList = mutableListOf<PatternStep>()
                for (j in 0 until stepsArray.length()) {
                    val sObj = stepsArray.getJSONObject(j)
                    val imgName = sObj.getString("img")
                    val imgResId = context.resources.getIdentifier(imgName, "drawable", context.packageName)

                    stepList.add(PatternStep(
                        stepNumber = sObj.getInt("num"),
                        instruction = sObj.getString("text"),
                        imageResId = if (imgResId != 0) imgResId else R.drawable.pattern_1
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

// 保留这些写死的数据作为备用（如果JSON写错了程序不会崩溃，而是会显示这个数据）
private val defaultCultureEras = listOf(
    CultureEra(
        title = "数据",
        subtitle = "加载失败",
        emoji = "⚠️",
        imageTitle = "解析错误",
        description = "请检查 culture_data.json 文件格式是否正确。",
        scrollSections = emptyList()
    )
)

private val defaultCultureTechniques = listOf(
    CultureTechnique(R.drawable.skill_1, "剪刻技法"),
    CultureTechnique(R.drawable.skill_2, "折剪技法"),
    CultureTechnique(R.drawable.skill_3, "创作方法")
)