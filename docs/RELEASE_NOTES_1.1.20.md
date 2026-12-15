# 流迹 1.1.20 · 账页封面与底栏更新

[下载正式 APK](https://github.com/ggbo13/liuji-ledger/releases/download/v1.1.20/liuji-v1.1.20.apk) · [SHA-256 校验文件](https://github.com/ggbo13/liuji-ledger/releases/download/v1.1.20/liuji-v1.1.20.apk.sha256) · [GitHub Release](https://github.com/ggbo13/liuji-ledger/releases/tag/v1.1.20)

## 界面变化

- **底部导航**切换时不再显示选中项的背景方框和边框。图标、文字和顶部短线标出当前页面，点击时有圆形波纹反馈。
- **首页**用随主题变化的封面和金色书签突出本月结余。大额收支或大字号下自动分行，预算区分开显示剩余额度、支出节奏与已用金额。
- **最近流水**按日期分组，用分类字标和颜色辅助识别。空账本可直接点「记下第一笔」。每日净额为零时，趋势图使用中性色标记。
- **明细和记账**突出搜索框与筛选后的净额，金额输入框随收支类型换色，选中的分类更醒目。
- **统计、日历和设置**统一圆角与图标样式。统计页调整周期切换及月、年总账单入口，日历突出选中日期及其收支。

## 安装与数据

正式包为 `com.liujii.ledger`，版本号 `1.1.20`，versionCode `28`，最低支持 Android 8.0。

1. 已使用正式版的用户，请先在「设置 → 隐私与数据」导出完整备份，确认备份已保存，再直接覆盖安装。请勿先卸载旧版。
2. 「流迹预览」使用独立包名，正式版不会自动读取预览版账目。若两边都有记录，请分别备份。恢复完整备份会替换目标应用中的数据，无法自动合并两份账本。
3. 数据库、业务 JSON 与完整备份格式保持不变。安装包不含示例账目或个人背景图片。

## 构建与验证

本版基于 [1.1.19](https://github.com/ggbo13/liuji-ledger/releases/tag/v1.1.19)，源码见 [bed2721](https://github.com/ggbo13/liuji-ledger/commit/bed27218c5263f78b9a63277c50b92a12bae4c8f)。[查看 Android 自动检查](https://github.com/ggbo13/liuji-ledger/actions/runs/49474022903)。

- Debug、Release 和仪器测试 APK 构建成功。Debug 和 Release 各通过 115 项单元测试，均为 0 失败、0 错误、0 跳过。
- GitHub Actions 的 Debug 和 Release Lint 各为 0 个错误、22 条警告。本机两种构建各为 0 个错误、21 条警告。
- API 30 和 API 36 模拟器各通过 207 项仪器测试，均为 0 失败、0 错误、0 跳过。API 30 首次因 Maven Central 限流而未执行用例，重跑通过。
- 同机一万笔合成账目的性能任务通过，新版和基线各执行 1 项测试，0 失败、0 错误、0 跳过。
- 实体手机覆盖安装、厂商输入法、桌面快捷方式及系统返回手势尚未实测。

## 安装包校验

| 项目 | 校验值 |
| --- | --- |
| APK 大小 | 14,557,046 字节 |
| APK SHA-256 | `c3b1e41169faef55828c1c7fe6d8e94a18791c165bb3cd85d6fc54e419114a6a` |
| 发布证书 SHA-256 | `6e45645cb8353f75acb816b347151f726b147cef9b94b8dbb79430842a3d0ab7` |

已用 `apksigner` 验证签名，发布证书与 1.1.19 一致。
