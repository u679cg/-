package com.example.kpappercutting.ui.features.culture

import com.example.kpappercutting.R

// 新增：用于管理长卷中的每一个独立段落（如：简介、开篇、第一卷）
data class HistorySection(
    val tag: String,     // 例如："简 介", "开 篇", "第 一 卷"
    val content: String  // 对应的正文内容
)

data class CultureEraUiModel(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val imageTitle: String,
    val description: String,
    val scrollSections: List<HistorySection> // <-- 替换原来的 detailDescription
)

// 1. 新增：单步教学的数据模型
data class PatternStep(
    val stepNumber: Int,     // 步骤序号 (1, 2, 3, 4)
    val instruction: String, // 短指令，如 "八分法折叠"
    val imageResId: Int      // 步骤示意图的资源ID
)

data class CultureTechniqueUiModel(val iconResId: Int, val title: String)

// 2. 修改：经典纹样的数据模型
data class CulturePatternUiModel(
    val iconResId: Int,
    val title: String,
    val generalDescription: String = "", // 总介绍
    val steps: List<PatternStep> = emptyList() // 教学步骤
)

data class CultureUiState(
    val bannerResId: Int = R.drawable.banner_1,
    val eras: List<CultureEraUiModel> = defaultCultureEras,
    val selectedEraIndex: Int = 2, // 强制默认选中第3个：隋唐至五代
    val techniques: List<CultureTechniqueUiModel> = defaultCultureTechniques,
    val patterns: List<CulturePatternUiModel> = defaultCulturePatterns
) {
    val selectedEra: CultureEraUiModel
        get() = eras.getOrElse(selectedEraIndex) { eras.first() }
}

val defaultCultureEras = listOf(
    // 0: 春秋至秦汉 (补充遗漏的)
    CultureEraUiModel(
        title = "春秋至",
        subtitle = "秦汉",
        emoji = "🏺",
        imageTitle = "早期纹样",
        description = "剪纸在这一时期更多以镂空饰片和礼俗装饰的形态出现，材料与工艺仍在发展...",
        scrollSections = emptyList() // 后端未开发，留空
    ),
    // 1: 魏晋南北朝
    CultureEraUiModel(
        title = "魏晋南",
        subtitle = "北朝",
        emoji = "🕊️",
        imageTitle = "佛影窗花",
        description = "随着宗教文化与民间装饰艺术交织，剪纸逐渐从礼仪附属走向更明确的观赏表达...",
        scrollSections = emptyList()
    ),
    // 2: 隋唐至五代 (填充测试数据)
    CultureEraUiModel(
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
    // 3: 宋辽元时代
    CultureEraUiModel(
        title = "宋辽元",
        subtitle = "时代",
        emoji = "🏮",
        imageTitle = "市井雅趣",
        description = "宋元时期市民文化活跃，剪纸更贴近日常生活，窗花、灯彩和岁时装饰的应用明显增加...",
        scrollSections = emptyList()
    ),
    // 4: 明代至清代
    CultureEraUiModel(
        title = "明代至",
        subtitle = "清代",
        emoji = "🦋",
        imageTitle = "民俗高峰",
        description = "到了明清，剪纸真正进入民间普及与地方风格繁盛的高峰期。各地题材、刀法和构图语言逐渐分化...",
        scrollSections = emptyList()
    )
)

val defaultCultureTechniques = listOf(
    CultureTechniqueUiModel(R.drawable.skill_1, "剪刻技法"),
    CultureTechniqueUiModel(R.drawable.skill_2, "折剪技法"),
    CultureTechniqueUiModel(R.drawable.skill_3, "创作方法")
)

// 3. 修改：注入带详细数据的 mock 数据
val defaultCulturePatterns = listOf(
    CulturePatternUiModel(
        iconResId = R.drawable.pattern_1, // 替换为你原本的缩略图资源
        title = "套方纹",
        generalDescription = "套方纹是由一大一小两个正方形纹和十字纹连接而成。制作时需使用八分法折纸，严格按步骤剪去粗线边，展开即成。",
        steps = listOf(
            PatternStep(1, "八分法折叠", R.drawable.pattern_1), // 【重要提示】: 请替换为你真正的步骤图资源 R.drawable.step_1 等
            PatternStep(2, "画出辅助线", R.drawable.pattern_1),
            PatternStep(3, "沿粗线剪开", R.drawable.pattern_1),
            PatternStep(4, "展开即成型", R.drawable.pattern_1)
        )
    ),
    // 其他几个纹样暂时可以用假数据占位
    CulturePatternUiModel(R.drawable.pattern_2, "方胜纹", "假数据占位", emptyList()),
    CulturePatternUiModel(R.drawable.pattern_3, "连环纹", "假数据占位", emptyList()),
    CulturePatternUiModel(R.drawable.pattern_4, "联珠纹", "假数据占位", emptyList())
)