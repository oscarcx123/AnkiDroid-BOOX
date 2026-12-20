# AnkiDroid BOOX 使用与维护

本仓库以 AnkiDroid 稳定标签为起点，保留上游许可、作者及版权声明，修改使用 GPL-3.0-or-later。独立维护，含 AI 辅助开发的代码和文字。请在本仓库反馈适配问题，勿将这些补丁直接作为上游贡献提交。上游有自己的 [AI 政策](https://github.com/ankidroid/Anki-Android/blob/main/AI_POLICY.md)。

## 当前功能

- 基线为 v2.25.3，实测快照为 [boox-v2.25.3-r2](https://github.com/oscarcx123/AnkiDroid-BOOX/tree/boox-v2.25.3-r2)。已验证的设备是 Note X3S。P1 版在此基础上增加了黑白界面、翻卡刷新和无标志启动页，R4 已在 Note X3S 上试用。
- 在复习页面启用白板。设置 → BOOX 设置 → 低延迟手写。开关变更后重新打开复习页面。BOOX 上两套复习界面共用触控笔模式，默认开启，跨牌组保留选择。菜单显示「禁用触控笔模式」时表示当前仅允许笔书写。关闭该模式后，笔和手指都使用 Android 普通输入，不走 ONYX 加速。关闭「低延迟手写」会隐藏触控笔模式菜单，并恢复手指和笔的普通输入。重新开启时保留此前的模式选择。BOOX 设置底部显示上游版本和 BOOX 修订号。调试（Debug）默认关闭，打开后显示加速启用或回退提示。Android 11 及以上只为本进程中的两个 BOOX 系统类启用兼容处理。固件变化可能导致回退。日志筛选词为 BooxInk。
- FullDebug 的应用 ID 为 com.ichi2.anki.boox。保留原版存储选择和数据库锁。两版若均使用共享的 AnkiDroid 目录，可交替访问同一 collection.anki2 和媒体。应用设置各自独立。Android 私有目录、存储权限和不同配置文件可能导致两版路径不同。
- 切换前退出复习并关闭前一个应用。提示数据库占用时，等待前一个应用关闭。请勿删锁、强制复制正在写入的数据库或同时同步。跨版本前先备份牌库和媒体。旧 APK 无法保证打开新版迁移后的数据库。

## 墨水屏显示设置

新安装默认使用日间电子墨水主题并减少动画。已保存的偏好会保留。升级后如仍显示彩色，在设置 → 外观选择日间模式和电子墨水主题，在无障碍设置中打开移除动画。评分键按 1 至 4 编号，四个键均为白底黑字、黑框描边。牌组首页标题栏也有黑框。卡片模板的自定义颜色保留。

设置 → BOOX 设置 → 翻卡刷新，默认仅使用系统刷新。也可选择仅局部刷新，或每 1、3、6、12 个问题面全刷一次。升级保留已保存的选项。系统和固件可能调整实际刷新行为。Android 12 及以后仍有系统启动窗口，应用将其设为纯白无标志。

## 版本和签名

自动构建页的 ci-test-arm64.apk 使用临时调试证书，只适合独立测试。覆盖安装需要相同包名、相同签名及兼容的版本号。不要为解决签名冲突直接卸载正在使用的版本。使用自己的固定签名构建，妥善保存密钥，不提交到仓库。

在 Windows 上配置 JDK 21、Android SDK 36、Python 3.10+、Git 2.47+ 和 PowerShell 7，设置 JAVA_HOME、ANDROID_HOME。先克隆本仓库默认分支，保持工作区干净。

    ./boox_build.ps1 -Latest

这个命令检查最新正式标签。若有更新就创建独立工作目录，重放补丁、下载校验过的 SDK、编译、运行白板和存储权限相关测试、检查包名和签名，最后打印 APK 路径。可传 -ExpectedCertificate 指定已有 APK 的签名证书 SHA-256。重跑时从已创建的候选目录执行 ./boox_build.ps1，无需再次创建。脚本不会自动安装或推送。

## 升级流程

[BOOX stable upgrade](https://github.com/oscarcx123/AnkiDroid-BOOX/actions/workflows/boox-stable.yml) 每天 03:23 UTC 检查一次最新 vX.Y.Z 标签，跳过 alpha、beta 和 rc。可手动 Run workflow 重建。无新版时定时任务只检查；有新版时针对当前维护分支和目标标签构建一次，产物过期后可重新生成。GitHub 可能延迟或暂停长期不活跃仓库的定时任务。

通过后在 Actions 运行页下载源码、补丁、Git bundle、测试 APK 及校验值，默认保留 30 天。工作流只有读取仓库权限，不覆盖默认分支、上传密钥、发布正式版或操作设备。无需逐版真机验收。云端只重放补丁并构建，不自动跑测试。上游测试未覆盖 BOOX 补丁。

每项改动单独提交。不要把上游 main 合并进补丁分支。新版本从对应标签重新应用全部下游提交，避免补丁文件和已修改源代码各维护一份。示例中的 vX.Y.Z 替换为目标稳定标签。

    python boox_update.py latest
    python boox_update.py export
    python boox_update.py check vX.Y.Z
    python boox_update.py stage vX.Y.Z

check 不改工作目录，报告三方合并冲突和共同修改的文件。即使 check 报冲突也可用 stage 在独立目录逐项处理。遇冲突时在新目录修改冲突文件、git add 后执行 git cherry-pick --continue，或 git cherry-pick --abort 放弃。遇上游 API 或 SDK 变化，应按编译错误修正后再跑测试。

成功后如要将候选版作为新的长期维护基线，将上游版本标签和新分支推到自己的 fork，再在 GitHub 切换默认分支，保留旧版分支。不要强推旧分支。若使用 CI 的 candidate.bundle，请先获取对应上游标签并用 git bundle verify 检查，然后从 bundle 的 HEAD 建立本地候选分支。回退代码用旧版标签或分支，数据库需要单独恢复。

SDK 源自 [ONYX 官方示例](https://github.com/onyx-intl/OnyxAndroidDemo)，prepare_boox.py 只提取所需类和 ARM 库，仓库不跟踪二进制 SDK。对外分发安装包前另行核对第三方许可和对应源码。当前维护脚本仅针对 FullDebug，切勿将上游的发布任务当成 BOOX 版本发布流程。
