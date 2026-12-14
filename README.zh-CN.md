# Codex Go

[English](README.md) · [下载 Android 安装包](https://github.com/HyacineFengJin/Codex-Go/releases/latest/download/codex-go.apk) · [版本说明](docs/release.md) · [参与开发](CONTRIBUTING.md)

直接在 Android 上运行 Codex CLI。打开项目，让 Codex 修改代码，检查改动，导出结果。切换到其他应用测试时，也能通过悬浮窗继续对话。

**Android 11 及以上 · ARM64 · 简体中文、繁體中文、English**

<p>
  <img src="docs/assets/home-zh-0.24.png" width="215" alt="聊天首页与常用操作">
  <img src="docs/assets/reasoning-0.24.png" width="215" alt="持续思考">
  <img src="docs/assets/controls-zh-0.24.png" width="215" alt="手机与悬浮窗快捷控制">
</p>

CLI 和项目文件保存在本机，模型推理通过网络使用你登录的账号或配置的服务。日常聊天和文件操作无需电脑、Root 或无障碍权限。

## 开始使用

1. 安装 **[codex-go.apk](https://github.com/HyacineFengJin/Codex-Go/releases/latest/download/codex-go.apk)**。已内置 Codex CLI 0.177.4、Python、Node.js、Git 和 Linux 环境。首次启动需要空间解包。
2. 点「启动 Codex」，按提示在浏览器中用设备码登录，然后返回应用。
3. 点「＋」导入文件，或用 Android 系统分享发送到 Codex Go。可以先让 Codex 讲解项目，再尝试一次小改动。确认操作前请查看具体内容。

## 日常操作

| 入口 | 用法 |
| --- | --- |
| 模型 | 按名称或 ID 搜索。切换账号后可手动刷新列表。 |
| 思考 | 拖动滑杆切换档位。点 **∞** 开启持续思考，再点一次恢复。右上角恢复模型默认强度。 |
| 思考面板里的闪电 | 切换 Fast。支持 Ultrafast 时会展开速度菜单。加速可能消耗更多额度。 |
| 悬浮窗 | 拖动标题栏移动窗口。右上角依次为复制最新回复、收起、关闭。每个对话独立保存草稿。 |
| 通知回复 | 在通知中直接输入消息。若目标对话变化，可到「快捷对话」查看待处理消息。 |

可选项由运行中的 CLI 提供，实际权限取决于账号与模型服务。

## 手机操作

无障碍负责读取界面与手势操作。无线调试提供 Android Shell，也能补充屏幕操作。两者可以同时启用，Shell 还支持有线 ADB、Shizuku 或 Root。

系统授权并连接后，模型即可使用对应能力。用完可以暂停或到系统设置撤销权限。屏幕内容可能发送到模型服务。可选的辅助预读模型只负责提取当前截图的信息，判断、操作与按需查看原图仍由 Codex 完成。辅助调用可能额外消耗额度。

## 更新

在「设置 → 关于」检查 CLI 更新，或开启自动下载。开启后，应用在非计费网络下打开时每天检查一次，从本项目正式发布的独立 CLI 安装包中获取新版。安装前先停止引擎，按 Android 提示确认，随后重新启动引擎。

关闭「独立 CLI」并重启引擎即可切回内置版本。项目和聊天记录仍由主程序保存。

[构建说明](docs/build.md) · [插件接口](docs/plugins.md) · [示例插件](examples/text-tools) · [安全说明](SECURITY.md)

本项目由社区独立开发，与 OpenAI 没有隶属关系。原创部分使用 [MIT License](LICENSE)，[第三方代码、依赖和素材](licenses/README.md) 保留原许可。
