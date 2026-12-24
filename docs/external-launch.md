# 外部启动接口

Winlator Pulse 提供导出的 `com.winlator.ExternalLaunchActivity`，供 Tasker、游戏前端启动器等外部应用通过显式 Intent 或 deeplink 启动容器内的 exe、目录，并临时覆盖部分运行时配置。

## 调用方式

### 显式 Intent

```java
Intent i = new Intent();
i.setComponent(new ComponentName("com.winlator",
        "com.winlator.ExternalLaunchActivity"));
i.putExtra("container_id", 1);
i.putExtra("exe_path", "D:\\Games\\game.exe");
i.putExtra("exec_args", "-windowed -novid");
i.putExtra("overrides", "{\"screenSize\":\"1920x1080\",\"dxwrapper\":\"dxvk\"}");
startActivity(i);
```

### Deeplink

```text
winlator://launch?container=1&exe=D%3A%5CGames%5Cgame.exe&args=-windowed
```

参数会映射到同名 Intent extra：`container` → `container_id`，`exe` → `exe_path`，`args` → `exec_args`。

### adb 示例

```bash
adb shell am start -n com.winlator/.ExternalLaunchActivity \
  --ei container_id 1 \
  --es exe_path 'D:\Games\game.exe' \
  --es exec_args '-windowed'
```

## Intent extras

| extra | 类型 | 说明 |
|---|---|---|
| `container_id` | int | 容器 id，与 `container_name`、`shortcut_path` 三选一 |
| `container_name` | String | 容器名，忽略大小写精确匹配 |
| `shortcut_path` | String | 复用快捷方式的 `.desktop` 配置 |
| `exe_path` | String | 要启动的 exe，支持 DOS、Unix 与 `file://` 路径 |
| `dir_path` | String | 要挂载并打开的目录，可单独使用或配合 `exe_path` |
| `exec_args` | String | 追加命令行参数 |
| `overrides` | String(JSON) | 覆盖容器配置，字段见下表 |
| `confirm` | boolean | 是否弹确认框；设为 `false` 时仍受全局设置约束 |
| `save` | boolean | 将可持久化的覆盖项写入容器配置，始终要求确认 |
| `launch_id` | String | 调用方自定义标识，用于日志与重复请求去重 |

## 配置优先级与覆盖项

配置优先级从高到低为：启动时 `overrides` → 快捷方式配置 → 容器配置。`overrides` 支持以下字段：

`screenSize`、`screenOrientation`、`swapResolution`、`graphicsDriver`、`graphicsDriverConfig`、`dxwrapper`、`dxwrapperConfig`、`audioDriver`、`audioDriverConfig`、`wincomponents`、`drives`、`envVars`、`execArgs`、`box64Version`、`box64Preset`、`controlsProfile`、`dinputMapperType`、`forceFullscreen`、`toggleFullscreen`。

未知字段会被忽略并写入 logcat；非法值会拒绝本次启动并提示具体字段。

## 路径与目录

- 已在容器盘符映射内的路径直接使用。
- 未映射但存在的文件或目录会临时挂载：文件挂载其所在目录，目录单独启动时打开该目录。
- 空闲盘符从 `W:` 起递减分配，跳过保留盘符与已占用盘符。
- `dir_path` 与相对 `exe_path` 可组合使用；一次启动最多新增一个挂载目录。
- 不存在的 Unix 路径会在启动前报错；`.lnk` 目标由 Wine 在运行时检查。

## 注意事项

- 默认每次外部启动都会弹出确认框，显示容器、程序路径、覆盖项与调用方包名；`save=true` 会强制确认。
- 可以在设置中关闭「外部启动时弹窗确认」，或关闭「允许外部应用启动」。
- 会话运行中收到外部启动请求时，会询问是否结束当前会话并启动新程序；相同的 `launch_id` 重复请求会被忽略。
- `ACTION_VIEW` / `content://` 文件关联暂不支持，`content://` 路径会返回格式错误。
- `save=true` 会先写入容器级配置再启动会话；会话级字段（如 `execArgs`、`forceFullscreen`、`toggleFullscreen`）不会持久化。