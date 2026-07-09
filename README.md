# 指尖生花 Android 客户端

指尖生花是一款围绕中国剪纸文化的 Android 创作应用，提供剪纸文化学习、AI 辅助创作、拟真剪纸编辑、草稿保存、社区分享和互动等能力。项目重点不只是内容展示，而是实现了一个面向移动端的剪纸图形编辑器：用户可以在画布上进行剪刀、画笔、橡皮、折叠、镂刻、撤销重做和作品导出等操作。

本仓库目录为 Android 客户端工程，后端服务和审核后台作为接口依赖存在。

## 功能特性

- **AI 辅助创作**：支持文字生图和参考图生图，生成剪纸风格灵感图，并可用于后续纹样参考和创作导入。
- **拟真剪纸画布**：支持剪刀、画笔、橡皮、颜色切换、折叠预览、手动折痕、撤销重做和作品导出。
- **图片主体镂刻**：支持从透明背景图或白色纹样图中提取主体轮廓，转换为可编辑 `Path`，用于画布形状镂刻。
- **草稿系统**：支持本地草稿箱、创作中断恢复、缩略图保存、ZIP 草稿归档和远程草稿同步。
- **文化内容学习**：包含剪纸历史、经典纹样、技艺视频、科普答题、收藏等模块。
- **社区互动**：支持作品发布、多图上传、点赞、评论、关注、通知、搜索和举报。
- **运营内容接入**：对接挑战活动、福运卡、官方资讯、运营 Banner 等服务端内容。

## 技术栈

| 方向 | 技术 |
| --- | --- |
| 开发语言 | Kotlin |
| UI | Jetpack Compose, Material3 |
| 架构 | Single Activity, MVVM, ViewModel, Repository, UiState |
| 网络 | Retrofit, OkHttp, Gson Converter |
| 本地存储 | Room, SharedPreferences, 文件缓存 |
| 图片加载 | Coil Compose |
| 图形编辑 | Android Canvas, Path, Bitmap, Matrix, Region |
| 构建 | Gradle Kotlin DSL, KSP |
| 最低版本 | minSdk 28 |

## 项目亮点

### 1. 剪纸图形编辑引擎

创作页核心逻辑封装在 `PaperCutEngine` 中，负责纸张路径、草稿图层、折叠状态和历史记录管理。

主要能力包括：

- 使用 `Path` 表达纸张轮廓、剪切轨迹和镂刻区域。
- 使用 `Bitmap + Canvas` 管理草稿绘制层。
- 使用 `PorterDuff.Mode.CLEAR` 实现橡皮擦和透明擦除效果。
- 使用 `Matrix` 处理画布缩放、平移、旋转和坐标反算。
- 使用 `Path.Op.DIFFERENCE` 完成剪纸镂空、折叠状态转换和形状扣除。
- 维护 undo/redo 历史快照，保证复杂编辑操作可以回退和恢复。

### 2. 图片主体提取与形状镂刻

项目支持将用户选择的图片转换为可剪刻纹样。整体流程如下：

1. 使用 `ImageDecoder` 解码图片，并将最长边降采样到较小尺寸，降低像素扫描成本。
2. 根据导入模式构建二值场：
   - 透明背景模式：根据 alpha 通道识别主体区域。
   - 白色区域模式：将接近白色或透明的区域识别为可剪刻区域。
3. 使用 Marching Squares 从二值场中提取轮廓线段。
4. 将线段拼接为闭合轮廓，并识别外轮廓与内部孔洞。
5. 通过路径简化和平滑处理得到更适合剪纸展示的 `Path`。
6. 将轮廓归一化为单位路径，保存为 `CustomPattern.normalizedPath`。
7. 用户在画布上调整位置、大小和旋转角度后，通过 `Matrix` 映射到真实画布坐标。
8. 使用 `Path.Op.DIFFERENCE` 从纸张路径中扣除纹样区域，实现形状镂刻。

### 3. AI 生图与创作链路

AI 创作模块支持两种模式：

- `TEXT_TO_IMAGE`：根据提示词生成剪纸风格图片。
- `IMAGE_TO_IMAGE`：上传参考图并结合提示词生成变体。

客户端通过 multipart 请求向后端提交提示词、模式、生成数量和可选参考图；后端返回 Base64 图片后，客户端解码为 `Bitmap` 并缓存到本地。AI 结果可以作为创作灵感，也可以进一步参与纹样导入和剪纸编辑流程。

### 4. 草稿持久化

草稿模块使用 Room 保存草稿索引和基础信息，将复杂创作状态保存为 ZIP 文件，包括：

- 纸张路径
- 折叠模式
- 画布模式
- 手动折痕
- 草稿 Bitmap
- 缩略图
- 多层折叠记录

这种设计避免把大体积图形数据直接写入数据库，同时便于本地恢复和远程同步。

### 5. 性能与体验优化

- 图片导入前做尺寸限制，减少轮廓提取时的像素遍历成本。
- 画布使用矩阵缓存和脏标记，减少缩放、拖拽、折叠切换时的重复计算。
- 使用 `renderVersion` 控制画布刷新，降低不必要重绘。
- 图片组件封装加载态、失败态和淡入动画，提升内容流体验。
- 视频资源使用本地缓存和容量清理策略，减少重复下载。
- 复杂历史快照对 `Path` 和 `Bitmap` 做独立拷贝，避免状态污染。

## 目录结构

```text
app/src/main/java/com/example/kpappercutting
├── MainActivity.kt                  # 应用入口
├── KPapperCuttingApplication.kt      # Application 初始化
├── data
│   ├── draft                         # Room 草稿、本地 ZIP 草稿归档
│   ├── model                         # 网络和业务数据模型
│   ├── network                       # Retrofit API 和媒体缓存
│   ├── repository                    # 首页、社区、文化、个人中心等仓库
│   ├── PrefsHelper.kt
│   └── UserSession.kt
├── ui
│   ├── AppSkeleton.kt                # 根容器、登录分支和主导航
│   ├── components                    # 通用 Compose 组件
│   ├── features
│   │   ├── creation                  # 剪纸创作、AI 生图、纹样导入
│   │   ├── community                 # 社区动态
│   │   ├── culture                   # 剪纸文化
│   │   ├── home                      # 首页、挑战、福运卡、科普
│   │   ├── login                     # 登录注册
│   │   └── profile                   # 个人中心
│   ├── navigation                    # 底部导航
│   └── theme                         # 主题、颜色、字体
└── util                              # 图片导出、分享 URI 等工具
```

## 运行方式

### 环境要求

- Android Studio
- JDK 17 或更高版本
- Android SDK
- Gradle Wrapper

### 拉取并打开项目

```bash
git clone <your-repository-url>
cd KPaperCutting
```

使用 Android Studio 打开 `KPaperCutting` 目录，等待 Gradle Sync 完成。

### 配置后端地址

当前 Retrofit 基础地址位于：

```text
app/src/main/java/com/example/kpappercutting/data/network/ApiService.kt
```

修改：

```kotlin
const val BASE_URL = "http://your-server:8080/"
```

如果使用本机后端和 Android 模拟器，通常可以配置为：

```kotlin
const val BASE_URL = "http://10.0.2.2:8080/"
```

真机调试时请改为电脑局域网 IP 或已部署服务地址。

### 构建 Debug 包

```bash
./gradlew assembleDebug
```

Windows PowerShell:

```powershell
./gradlew.bat assembleDebug
```

### 安装到设备

```bash
./gradlew installDebug
```

Windows PowerShell:

```powershell
./gradlew.bat installDebug
```

## 后端接口依赖

客户端依赖后端提供以下主要接口：

- 用户登录、注册、资料编辑、头像上传
- 社区动态、评论、点赞、关注、通知
- 图片上传、草稿上传、草稿下载
- AI 生图接口
- 自定义纹样同步
- 挑战活动、福运卡、科普内容、官方资讯

若只运行客户端界面，可以使用已有服务器地址；若需要完整联调，请同时启动对应后端服务。

## 适合展示的技术点

- Compose 状态驱动 UI 与 MVVM 分层实践
- Android 图形编辑器中的 `Path`、`Canvas`、`Bitmap`、`Matrix` 使用
- Marching Squares 轮廓提取与矢量路径生成
- `Path.Op` 布尔运算在剪纸镂空场景中的应用
- Room + 文件系统混合草稿持久化
- Retrofit multipart 文件上传和 Base64 图片解码
- 复杂客户端状态的撤销/重做与快照隔离

## 当前阶段

该项目为课程实践/原型到可部署应用阶段的 Android 客户端工程，功能链路较完整，仍可继续在以下方向优化：

- 将接口地址迁移到 BuildConfig 或 Product Flavor
- 引入 Navigation Compose 管理复杂页面栈
- 增加更多单元测试和 UI 自动化测试
- 优化大 Bitmap 历史快照的内存占用
- 增加正式的崩溃日志和性能监控
