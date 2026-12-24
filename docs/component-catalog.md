# 组件清单（component_catalog.json）

容器页的图形驱动与 DX 包装器列表由 `app/src/main/assets/component_catalog.json` 驱动，控制下拉选项、排序、显示名称和说明文字。

## 字段

- `id`：与代码中的组件常量一致（如 `GraphicsDrivers.TURNIP`）。
- `api`：`vulkan`、`opengl` 或 DX 包装器类型。
- `name`：显示名称，需保证 `StringUtils.parseIdentifier()` 能还原为对应 id。
- `description`、`author`、`license`、`gpuTargets`：说明区展示信息。
- `bundled`：随包附带的文件名，必须存在于 `assets/graphics_driver/` 或 `assets/dxwrapper/`。

## 新增组件

1. 在 `drivers` 或 `wrappers` 数组中加入条目，字段参考现有项。
2. `id` 必须与运行时分支使用的常量一致，并在配置对话框、环境变量设置与解包逻辑中接入。
3. 若附带内置文件，确认文件名与 `assets/` 下的实际文件一致。

## 已知限制

- `gpuTargets` 只用于说明，不参与选项过滤。
- `license` 需与上游 LICENSE 保持一致。
- 清单读取失败时回退到代码内默认列表，并在 logcat 的 `ComponentCatalog` 标签下输出警告。