# 参考项目与来源清单

这份文件的用途只有一个：不靠记忆。后面要动构建、动组件、动驱动之前，先看这里，别再从零想一遍。
最后更新：2026-12-17

---

## 一、我们自己的三个仓库

| 仓库 | 职责 | 关键文件 |
|---|---|---|
| `mihsian77/winlator-pulse` | 主项目，Winlator 的 Glibc fork，主打多版本容器共存 | `ContentsFragment.java`（组件安装）、`GeneralComponents.java`（组件解析）、`GraphicsDrivers.java` |
| `mihsian77/winlator-components` | 组件分发，所有可下载组件的 release + index | `sync_components.py`、`.github/workflows/sync-*.yml` |
| `mihsian77/winlator-driver-builder` | Turnip 驱动的 CI 编译与发布 | `build_turnip.sh`、`build.yml`、`mesa-watcher.yml` |

分支约定：主分支 `main`（已切到 Pulse 清理线），本地开发在 `sync-113` 上叠，完成后推 `main`。

---

## 二、上游与组件来源

| 用途 | 来源 | 备注 |
|---|---|---|
| Winlator 官方 | `brunodev85/winlator` | 判断"原版行为"时的对照基准 |
| Turnip 驱动源码 | `brunodev85/mesa3d-custom` | 每个版本一个 `turnip-*` 子目录，脚本取名字最大的那个 |
| 每夜版组件 | `nicholasx417/WinNative-Components` | `.wcp` 转 `.tzst`，同步进 `dxvk-nightly` / `vkd3d-nightly` |
| 第三方组件目录 | `The412Banner/winlator-contents` | 有 `components.json`、`linux-protons.json`、`steamlite.json` 等，**wine/proton 可能的现成源，还没研究** |

---

## 三、参考项目池

按"能不能直接搬东西过来"排序，不是按星数。

| 项目 | 定位 | 可移植的资产 | 结论 |
|---|---|---|---|
| `utkarshdalal/GameNative` | Native PC gaming，Steam / Epic / GOG / Amazon 集成 | 商店登录链路、云存档、社区配置库 | 优先级最高的功能参考 |
| `The412Banner/Bannerlator` | Winlator 分支，帧生成是招牌 | lsfg-vk 是深度 C++ 集成，拆不出独立 .so | 只能整体参考，没法直接搬 |
| `The412Banner/BannerHub` | Bannerlator 的 GameHub 改造版 | 组件目录组织方式 | 参考组件管理结构 |
| `The412Banner/winlator-contents` | 组件目录索引仓库 | 见上一节 | 有研究价值 |
| `StevenMXZ/Winlator-Ludashi` | 鲁大师分支，Bionic 路线 | **audio_plugin（PulseAudio ASERVER 模块）**、`android_sysvshm` 补丁 | 我们是 Glibc，整体不能搬，但 audio_plugin 能解决老游戏无声，仍是下一个优先项 |
| `alexvorxx/winlator` | Glibc mod + Box64/Box32 | Box32 路线、Mesa 编译方法 | 编译方法参考过，驱动源已确认不可用 |
| `ggt64818-sys/winlator` | Glibc，带 VKWIND | **VKWIND / VKWIND11（D3D9→Vulkan 翻译层）** | 候选移植组件 |
| `faux123/GameNative-Mali` | GameNative 的 Mali 分支 | Mali/高通向适配 | 只看 Mali 相关 |
| `adesyaefull/WinlatorMaliPlus` | Mali 增强版 | ZeroFG 帧生成 | Mali 设备才有意义 |
| `zenithblue-oss/panprobe` | PanVK 本机驱动测试 App（MIT，Mali CSF） | `bundled-driver.json` + sha256 分发、fork 子进程隔离测试、dlopen 手动解析入口、日志 zip 上报 | 加载与隔离方式可参考，Mali 单一取向 |
| `yourlin/vkt` | Mali/通用 Vulkan 命令行烟测 + benchmark，MIT-0，配套 malisx2 与 Eden | dlopen 单 so、离屏读回比对、逐条 PASS/FAIL 附实际值、退出码结论、YAML 选测试集、skip/strict 两档 | 加载与断言闭环最贴近我们；CLI 形态不搬，测试项按 Mali/Eden 取向 |
| `The412Banner/DriverLab` | 双驱动对照实测 App（CTS + GLES + 跑分），GPL-3.0 | vkshim 双入口加载（HAL HMI / loader ICD）、zip 内依赖库同目录加载、崩溃隔离、重复跑抓偶发、结果落盘 schema、跑分轮换消除偏差 | 开源可参考加载与报告结构；CTS 全量、`.rd` 命令流记录、寄存器 diff、反编译检查器 MVP 不搬 |
| `faux123/fauxvktest` | Android Vulkan 驱动实测 App；GitHub 仓仅 issue tracker，APK 闭源上架 Play | 校验/跑分/特性覆盖/样例扫雷/双驱动对比的产品分层 | 只作形态对照，加载与断言实现不可考 |
| `zFitness/driverscope-web` | Vk Driver Lab：信息解析、导入对比、离屏跑分；源码私有，仓内是落地页 + release 锚点 | 驱动信息对比维度（扩展/limits/队列族/格式）、驱动库统一建模、原始数据导出 | 源码私有不可搬，Adreno 限定 |
| `ajay9634/winlator-ajay` | 老牌 Winlator 分支（原 `ajay9634/winlator` 已改名） | 多版本管理思路 | 备用参考 |
| `afeimod/winlator` | 多 DXVK 版本预打包在 assets | 早期组件的组织方式 | 我们已超越，只作历史参考 |
| `REF4IK/CronyX` | — | — | **已删除（404），不要再找** |

### 明确否掉的

- `lfdevs/mesa-for-android-container`：会主动切断 libdrm 和 xcb 链接，**不是可用的 Turnip 驱动来源**。构建思路参考过，产物不行。
- PanVK / Mali 驱动：依赖 adrenotools 框架，MVP 阶段不可行。
- 把 adrenotools 和官方 turnip 的 tzst 当成一回事：错的，两条路。

---

## 四、已知构建陷阱

这些是踩过的坑，别再踩第二遍。

**1. Ubuntu 的 `libc.so` 是 linker script**
里面写着 `AS_NEEDED(ld-linux-aarch64.so.1)`。链接时只要 `--no-as-needed` 生效，动态链接器本身就会被记进 NEEDED。运行时 dlopen 一个"依赖 PIE loader"的 .so，loader 直接拒绝，表现就是闪退。
→ 打包前用 `patchelf --remove-needed ld-linux-aarch64.so.1` 剔掉（已在 `build_turnip.sh` 里）。
→ **已验证生效**：Removing 后的包在 Adreno 740 上跑 DXVK 9.0 正常渲染，GPUInfo 认出 `Mesa 26.1.0-devel`。
验证方法：容器里跑 GPUInfo 看 Driver Version 那一行，是不是 `Mesa <你的构建版本>`。日志窗口看不到这个 —— 它只保留到 `init_peb` 那一刻。

**2. 依赖必须和官方对齐**
官方 turnip 的 NEEDED 里有 `libexpat` / `libxcb-sync` / `libxcb-randr`，没有 `libzstd` / `ld-linux`。
我们的构建 `-Dxmlconfig=disabled`、默认 `zstd` 开着，所以正好反过来。
→ 实测多 `libzstd`、少 `libexpat` 这一组不影响运行（DXVK 9.0 正常）。少 `libxcb-sync` / `libxcb-randr` 的影响还没单独验证，标为残留疑点。
→ 日志里 `libEGL.so.1` 加载失败那条属于 OpenGL 路径（`wgl`），跟 Vulkan 无关，不影响 DXVK。

**3. 试过不行的编译参数**
- `-Ddri3=enabled`：新版 Mesa 已移除该选项
- `-Dglx=xlib` + `-Dopengl=false`：组合矛盾
- 去掉 `libxshmfence-dev`：meson 配置期直接报 not found
- `-Dplatforms` 与 `-Dgallium-drivers=` 一起用时要注意 backend 依赖

**4. 构建环境**
CI 跑在 `ubuntu-24.04-arm` 原生 arm64 runner，输出落在 `usr/lib/aarch64-linux-gnu/`，是标准 glibc 产物，不是 Android NDK 的 bionic 产物。

**5. 组件版本后缀会被配置层截断**
`TurnipConfigDialog` 早先用 `StringUtils.parseNumber()` 存版本号，这个方法会把所有非数字字符剔掉：`26.1.0-dev` 存进去就变成 `26.1.0`。启动时 `extractFile` 找 `turnip-26.1.0.tzst` 找不到，**静默回退到内置驱动**，表现就是"装了但没生效"，而且没有任何报错。
DXVK / VKD3D / WineD3D 的对话框用的是原始文本，只有 Turnip 踩了这个坑。
→ 已改成保留原始标签。以后新增任何带后缀的组件命名（`-dev`、`-sp`、`-gplasync` 之类），配置层一律存原始字符串，不要经过 `parseNumber`。

**6. 打包不检查，坏包直接进 release**
以前 `build_turnip.sh` 编完就 tar、就传，产物长什么样没人看。ld-linux 那个问题就是这么漏出去的：CI 全绿，装到手机上闪退。
→ 现在 `verify_package()` 在 tar 之前跑：NEEDED 里不能有 `ld-linux`、必须是 `ELF 64-bit ARM aarch64` 共享库、ICD 的 `library_path` 必须指向容器里的路径。不过就 `exit 1`，release 里不会出现坏包。

---

## 五、组件分类现状

| 分类 | 在线源 | 项目内置 | 说明 |
|---|---|---|---|
| `dxvk` / `vkd3d` | ✅ | — | 主组件，含 gplasync / sarek / arm64ec 变体 |
| `vkd3d-nightly` | ✅ | — | 每夜同步，只留最近几个 release |
| `d7vk-nightly` | ✅ | — | 2026-11 接入，上游每天出，装进 `d7vk/` |
| `box64-nightly` | ✅ | — | 2026-11 接入，上游每天出，装进 `box64/`。我们主路线就是 box64，这是最实用的 nightly |
| `box64` | ✅ | ✅ | 官方构建 |
| `turnip` | ✅ | ✅（`turnip-26.2.0`） | 只列官方版本，自编译的带 `-dev` 不进列表 |
| `wined3d` / `d7vk` / `d8vk` | ✅ | — | 小分类 |
| `virgl` | ❌ | ✅ `virgl-23.1.9` | 上游 404，内置够用 |
| `soundfont` | ✅（新加） | ✅ SONiVOX 精简 GM | 见下 |
| `wine` / `proton` | ❌ | ❌ | **本来就不走在线下载**，`isWineOrProton()` 走本地文件导入。没有 index 是设计，不是缺口 |
| `adrenotools` | ❌ | ❌ | 真空转：UI 入口在、内容没有、上游 404。已改成没驱动就隐藏入口 |

### 索引与校验
- 每个分类三个文件：`index.txt`（纯文件名，安装器逐行解析）、`sha256.txt`（`<hash>  <文件名>`）、`meta.json`（`{文件名: {size, created, sha256}}`）。
- `meta.json` 用来在列表里显示"几天前出的、多大"，不用为了两个数字去下载整包。取不到就退回只显示"已安装/可下载"，不阻塞。
- `sha256.txt` 由每夜同步从 release asset 的 `digest` 字段生成，不额外下载文件。
- 安装器下载后会先看 zstd 文件头，再比对 sha256；对不上就删掉换下一个镜节点。拿不到 `sha256.txt` 时退化为只查文件头，不会卡住下载。
- **索引每次都刷新**。以前只在"有新文件"时才重写，修剪旧包之后列表里会一直留着已经删掉的条目。
- **上传必须从旧到新**。GitHub 的 release 列表是倒序返回的，如果照原样遍历，最后上传的是最旧的那个；而修剪是按 asset 的 `created_at` 保留最近 N 个，结果正好把想要的删掉、留下旧的。这个坑踩过一次，`d7vk-nightly` 里曾经留着 2.4 而把 2.5 剪掉。

### 上游 nightly 的实际情况
| 上游标签 | 状态 |
|---|---|
| `vkd3d-nightly` / `d7vk-nightly` / `box64-nightly` / `fex-nightly` | 每天更新 |
| `dxvk-nightly`（普通） | 2026-08-24 停更。**分类已撤**，唯一的历史包并入 `dxvk` |
| `dxvk-sarek-nightly`（非 arm64ec） | 2026-08 停更。**分类已撤** |
| `dxvk-sarek-arm64ec-nightly` | 仍在更新，但 arm64ec 是 FEX + Proton-arm64ec 路线用的，我们 box64 路线用不上，不同步 |
| `fex-unix` / `box64-arm64ec` 等变体 | 在更新，未接入（我们没有 FEX 支持） |

### 逆向包对照结论（winlator_reverse_v6.1，2026-11-18）
- **hook 三件套不用搬**：`libfile_redirect_hook` 钩 `fopen`、`libmain_hook` 钩 `android_dlopen_ext`/`android_load_sphal_library`、`libgsl_alloc_hook` 钩 `gsl_memory_alloc_pure(_64)/free`，全依赖 `libhook_impl.so`（inline hook 引擎）。这是 bionic 路线在 Android 上加载 glibc 库的胶水，我们本来就是 glibc 路线，自带 loader，没有这层需求。
- **gpu_cards.json 不用补**：我们的 289 条与 BionicHub 的逐条一致（vendorID/deviceID 集合零差异）。
- **user.reg 保留问题我们没有**：GameNative #2377 修的是换 base prefix 丢注册表；Pulse 每容器独立 `.wine`，换 wine 版本不删 prefix，只跑 `wineboot -u` 原地更新。
- 中文输入的三家实现对照见逆向包 `03_对照/SOURCES.md`（暂缓移植，用户已定）。
- lsfg 帧生成在 BionicHub 里是外挂 Vulkan layer 形态（so + json 齐全），可作独立挂载实验的素材。


### SoundFont 取舍
- 内置 `SONiVOX-EAS-GM-Wavetable.sf2`：Android 系统自带那套精简 GM，体积小、preset 少，音色偏电子。
- 新加 `GeneralUser-GS.sf2`：完整 GS 库，preset 覆盖面大得多，代价是体积大很多，低内存设备加载会慢。
- 默认仍是内置的，新增的只作为可选项。

---

## 六、约定

- 自编译驱动一律带 `-dev` 后缀，公开 `index.txt` 用 `grep -v -- '-dev'` 过滤，只留官方包。
- 每夜版每个分类只保留最近几个，旧的 release asset 删掉，避免列表堆积。
- commit 身份固定 `mihsian77` + `209595350+mihsian77@users.noreply.github.com`。
- token 绝不写进代码、脚本、仓库文件。
- 组件列表的 index 必须"先落盘再 `git add`"，顺序反了提交进去的永远是上一版。

---

## 七、未决

- wine / proton 的在线源：`The412Banner/winlator-contents` 的 `linux-protons.json` 可能有用，未验证。
- virgl 与 adrenotools 的内容源：上游确实没有，要不要自建待定。
- 自编译驱动的 `libzstd` 与缺失的 xcb 库是否真的影响运行：等新版实测确认。
