# 图形驱动 / DX 包装器清单（component_catalog.json）

2026-12-09 加的一层。以前容器页里"Vulkan 选哪个、OpenGL 选哪个、D3D 选哪个"是写死在
`GraphicsDrivers.java` / `DXWrappers.java` 两个枚举里的，现在列表和说明文字改成读
`app/src/main/assets/component_catalog.json`。

## 这层管什么

- 下拉框里列哪些项、按什么顺序
- 每项显示的名字
- 长按选项框 / 点右侧齿轮（没有配置对话框的那种，比如 Zink、Gladio）弹的说明：一句话介绍、来源、许可、适配 GPU、随包版本

## 这层不管什么

运行时的分支还是按 id 走代码：

- `XServerDisplayActivity` 里按 `graphicsDriver[0].equals(GraphicsDrivers.TURNIP)` 这类判断设 env
- 配置对话框 `TurnipConfigDialog` / `VortekConfigDialog` / `VirGLConfigDialog` 还是各自一个类
- 驱动/包装器的解包安装路径

所以**加一个全新驱动，光往 json 里塞一条不够**，还得把上面那几处接上；这个文件的作用是让
列表、排序、说明文字不用改代码，加同类变体（比如再来一个 turnip 版本、换一个 wrapper 分支）
成本低一些。

## 加一条的步骤

1. 在 `drivers` 或 `wrappers` 数组里加一条，字段照着现有的抄：

```json
{
  "id": "turnip",
  "api": "vulkan",
  "name": "Turnip",
  "description": "一句话说清楚它是什么、谁该选它",
  "author": "Mesa / freedreno",
  "license": "MIT",
  "gpuTargets": ["adreno"],
  "bundled": ["turnip-25.3.0.tzst", "turnip-26.2.0.tzst"]
}
```

2. `id` 必须和代码里的常量一致（`GraphicsDrivers.TURNIP` 这种），否则运行时认不出来。
3. `name` 会被 `StringUtils.parseIdentifier()` 反解回 id，名字里不要带会破坏这个规则的字符：
   括号里的内容会被丢掉，连续空格会变成连字符。现有名字都是安全的。
4. `bundled` 里的文件名必须是 `assets/graphics_driver/` 或 `assets/dxwrapper/` 里真实存在的。

## 几个已知的不完美

- `gpuTargets` 目前只用来在说明里写一句"适配 GPU"，**不参与过滤**。Mali 机器照样能选 Turnip，
  选错了是自己崩，没有防呆。
- `license` 字段是按印象填的（Mesa 系 MIT、DXVK/D7VK zlib、WineD3D/VKD3D LGPL、cnc-ddraw MIT），
  发正式版前如果要写许可声明页，得对着上游 LICENSE 逐个核。
- 清单读失败会静默回落到代码里的硬编码名字，不会崩，但说明文字就没了。看日志 tag
  `ComponentCatalog` 里有 warn。
