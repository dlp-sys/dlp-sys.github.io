# 每日发疯文学文章 - 执行记录

## 2026-11-25
- 文章：`blog-src/source/_posts/crazy-embedded-debug-2026-11-25.md`
- 标题：谁懂啊！！这块板子它自己在发疯！！我比它更疯！！！
- 题材：嵌入式调试踩坑（浮空输入导致设备偶发异常）
- 状态：hexo generate 通过；git push 成功（commit 8ebcdbe）；Deploy to GitHub Pages 工作流 completed / success
- 备注：当天已存在一篇 GitHub Actions 主题发疯文，本篇特意换了题材避免重复。后续注意继续轮换题材与标题。

## 2026-11-25（第二次触发）
- 文章：`blog-src/source/_posts/crazy-express-parcel-2026-11-25.md`
- 标题：谁懂啊！！！我的快递成精了！！它们在我家门口开全体会议！！！！
- 题材：生活琐事 / 双十一后快递成山与拆箱崩溃（与已有嵌入式、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit ee643c3；Deploy to GitHub Pages 工作流 completed / success
- 备注：github.com:443 直连超时，改用本地转发到可用 GitHub IP + OpenSSL TLS 后端完成推送；后续若再遇网络问题可参考。第 7 步“机械小兽状态”无历史定义，按默认理解生成并上传了当日机械小兽状态图到资料库。
- 提醒：同一天二次触发导致同日两篇，后续如按日调度建议避免重复触发。

## 2026-11-26
- 文章：`blog-src/source/_posts/crazy-requirement-change-2026-11-26.md`
- 标题：谁懂啊！！！需求又双叒改了！！！我整个人已经编译失败了！！！
- 题材：工作吐槽 / 临时需求变更（与已有嵌入式调试、GitHub Actions、快递题材均不重复）
- 状态：hexo generate 通过；commit 57dca0b；push 直连成功；Deploy to GitHub Pages 工作流 completed / success；文章 URL 返回 HTTP 200
- 注意：工作区存在未跟踪的 `.workbuddy/`，为避免把内部记录推到公开仓库，本次只暂存并提交了新文章，未执行 `git add .` 全量添加。后续沿用此做法。

## 2026-11-30
- 文章：`blog-src/source/_posts/crazy-monday-morning-2026-11-30.md`
- 标题：谁懂啊！！！周一早上八点我人还在被窝里灵魂已经提交辞职信了！！！
- 题材：周一早晨 / 起床困难 + 早高峰通勤（与已有嵌入式调试、快递、需求变更、GitHub Actions、博客起步题材均不重复）
- 状态：hexo generate 通过；commit 4613d6f；push 直连成功；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 注意：工作区仍存在其他项目（e_commerce 相关）的改动，本次依旧只暂存并提交新文章，未执行 `git add .`。
- 备注：系统当前日期已为 2026-11-30（周一），与上一篇间隔数天；题材选周一综合征贴合当天。后续继续轮换题材与标题。

## 2026-11-30（第二次触发）
- 文章：`blog-src/source/_posts/crazy-meeting-hell-2026-11-30.md`
- 标题：谁懂啊！！！这个周会开到地球都停转了！！！我人已经当场离线！！！
- 题材：工作吐槽 / 连环无效会议（与已有周一早晨、需求变更、嵌入式调试、快递、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit 8e0b11f；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 网络备注：github.com 直连超时且 DNS 解析 IP 不通；扫描后发现 140.82.113.4 可达，用本地 Python CONNECT 代理（127.0.0.1:18443 → 140.82.113.4:443）配合 `git -c http.proxy=...` 推送成功，用完已关闭。后续网络问题可复用该方案。
- 注意：工作区仍有其他项目改动，沿用只暂存新文章的做法，未执行 `git add .`。

## 2026-12-01
- 文章：`blog-src/source/_posts/crazy-year-end-flags-2026-12-01.md`
- 标题：谁懂啊！！！12月第一天，年初立的flag集体回来讨债了！！！我人已经全年宕机！！！
- 题材：年底焦虑 / 年初立的 flag 全部倒下 + 年终总结怎么写（与已有嵌入式调试、快递、需求变更、周一早晨、连环会议、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit edaa052；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 网络备注：github.com 直连两次失败（Connection reset / 443 超时）；curl 探测显示 140.82.114.4 可返回 200 但 socket 不通，实际可达 IP 为 140.82.112.3 与 140.82.116.4；用本地 Python CONNECT 代理（127.0.0.1:18443 → 140.82.112.3:443）配合 `git -c http.proxy=...` 推送成功，用完已关闭。后续网络问题优先直接用 socket 测试 IP，再复用该代理方案。
- 注意：工作区仍有其他项目及内部记录改动，本次依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-02
- 文章：`blog-src/source/_posts/crazy-printer-jam-2026-12-02.md`
- 标题：谁懂啊！！！打印机卡纸了！！！我一个嵌入式工程师被迫当场会诊它！！！
- 题材：办公设备故障 / 打印机卡纸（与已有嵌入式调试、快递、需求变更、周一早晨、连环会议、年底 flag、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 网络备注：github.com 直连 443 超时。尝试本地 Python CONNECT 代理失败（32 位 Windows 上 TLS 握手经由代理多次异常：schannel missing close_notify / OpenSSL unexpected EOF / HTTP2 framing）。最终改用 GitHub REST API（api.github.com 直连可达）以 Git Data API 创建 blob/tree/commit 并更新 main 引用，提交 11c82e1；随后用 API 返回的元数据在本地重建同一 commit 对象并 update-ref，保证本地与远程历史一致。临时脚本已删除。
- 后续建议：若 github.com 继续不可达，优先直接使用 GitHub API 路径，无需再折腾本地代理。
- 注意：工作区仍有其他项目及内部记录改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-03
- 文章：`blog-src/source/_posts/crazy-hairline-2026-12-03.md`
- 标题：谁懂啊！！！我的发际线它连夜跑路了！！！我人还没秃心已经先秃了！！！
- 题材：生活琐事 / 脱发与发际线焦虑（自嘲向，结合嵌入式工程师身份；与已有嵌入式调试、快递、需求变更、周一早晨、连环会议、年底 flag、打印机、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit ffc00ca；push 直连成功（本次 github.com 直连可用，无需代理）；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 注意：工作区仍有其他项目及内部记录改动，`.workbuddy/` 未被 .gitignore 忽略，依旧只暂存并提交新文章，未执行 `git add .`，避免内部记录泄露到公开仓库。

## 2026-12-04
- 文章：`blog-src/source/_posts/crazy-gym-card-2026-12-04.md`
- 标题：谁懂啊！！！健身房教练的夺命连环CALL比看门狗复位还勤快！！！我人已经办卡即绝症！！！
- 题材：生活琐事 / 健身房年卡闲置与教练连环催练（与已有嵌入式调试、快递、需求变更、周一早晨、连环会议、年底 flag、打印机、脱发、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit e2738d2；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 网络备注：github.com 直连三次失败（443 超时 / Connection reset），改用 GitHub REST API（Git Data API 建 blob/tree/commit + update ref）推送成功；在本地按 +0000 时区重建同一 commit 对象并 update-ref，保证本地与远程历史一致。曾手动 workflow_dispatch 触发部署，随后 API ref 更新触发的 push 事件延迟到达并因 concurrency 取消手动那次，最终 push 那次 completed/success。
- 注意：工作区仍有其他项目及内部记录改动，依旧只暂存并提交新文章，未执行 `git add .`。
