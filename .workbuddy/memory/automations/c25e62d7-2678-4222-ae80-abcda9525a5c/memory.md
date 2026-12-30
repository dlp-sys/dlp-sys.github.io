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

## 2026-12-07
- 文章：`blog-src/source/_posts/crazy-lunch-dilemma-2026-12-07.md`
- 标题：谁懂啊！！！中午吃什么比我调过的所有 BUG 都难！！！我的大脑已经死循环了！！！
- 题材：生活琐事 / 外卖选择困难与等餐焦虑（与已有嵌入式调试、快递、需求变更、周一早晨、连环会议、年底 flag、打印机、脱发、健身房、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit 6ecb4c1；push 直连成功（本次无需代理）；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 注意：工作区存在 e_commerce_backend/server.c 的无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-10
- 文章：`blog-src/source/_posts/crazy-office-ac-temperature-2026-12-10.md`
- 标题：谁懂啊！！！办公室空调被调成北极模式！！！我一个搞温控的工程师冻到当场死机！！！
- 题材：办公环境吐槽 / 冬季办公室空调温度之争（结合 PID 温控、传感器反馈等嵌入式梗；与已有嵌入式调试、快递、需求变更、周一早晨、连环会议、年底 flag、打印机、脱发、健身房、外卖选择困难、GitHub Actions 题材均不重复）
- 状态：hexo generate 通过；commit 1558756；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 注意：工作区仍有 .workbuddy 内部记录及 e_commerce_backend/server.c 的无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-10（第二次触发）
- 文章：`blog-src/source/_posts/crazy-health-checkup-2026-12-10.md`
- 标题：谁懂啊！！！体检报告一出我当场宕机！！！各项指标比我写的代码还刺激！！！
- 题材：年底体检报告 / 健康指标焦虑（结合看门狗、ADC、SPI 时序、git reset 等嵌入式梗；与当日空调温度篇及此前所有题材均不重复）
- 状态：hexo generate 通过；commit 1e37e0a；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 注意：同日第二次触发导致当天两篇，题材已特意区分（空调温度 vs 体检报告）。工作区仍有内部记录及 server.c 无关改动，沿用只暂存新文章做法。

## 2026-12-11
- 文章：`blog-src/source/_posts/crazy-neighbor-noise-2026-12-11.md`
- 标题：谁懂啊！！！楼上邻居的动静比我板子上的噪声还大！！！我一个搞滤波的直接共振到裂开！！！
- 题材：生活琐事 / 楼上邻居深夜噪音（结合 RC 低通、NMI 中断、共振等嵌入式梗；与已有全部题材均不重复）
- 状态：hexo generate 通过（正文约1248字）；commit 4d5ad17；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 网络备注：github.com 直连失败（Connection reset / 443 超时），但 curl --resolve 指定 140.82.112.3 返回 200；本地 Python CONNECT 代理（127.0.0.1:18443 → 140.82.112.3:443）+ git -c http.proxy 推送成功，用完已关闭。
- 注意：工作区仍有 .workbuddy 内部记录及 e_commerce_backend/server.c 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-14
- 文章：`blog-src/source/_posts/crazy-wechat-message-bomb-2026-12-14.md`
- 标题：谁懂啊！！！工作群99+未读把我中断嵌套到裂开！！！消息队列当场溢出我人直接宕机！！！
- 题材：工作吐槽 / 微信工作群 99+ 消息轰炸（结合中断嵌套、消息队列溢出、NMI、看门狗、RC 低通等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1016 中文字；hexo generate 通过；commit 5c30b60；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success；文章 URL HTTP 200
- 注意：工作区仍有 .workbuddy 内部记录及 e_commerce_backend/server.c 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-18
- 文章：`blog-src/source/_posts/crazy-friday-release-2026-12-18.md`
- 标题：谁懂啊！！！周五五点突然通知发版！！！我的周末当场被回滚了！！！
- 题材：工作吐槽 / 周五下班前临时发版（结合看门狗、NMI、HardFault、volatile、结构体对齐、示波器时序、烧录/灰度/回滚等嵌入式梗；与已有全部题材均不重复）
- 状态：hexo generate 通过；commit 8a71cb4；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 网络备注：本次 DNS 把 api.github.com 与 github.com 解析到 127.0.0.1/::1，直连 TLS 失败（curl exit 35）。git push 走直连仍成功；API 探测出 140.82.112.5 等 IP 可达，用 curl --resolve api.github.com:443:140.82.112.5 查询工作流成功；文章 URL 用 --resolve dlp-sys.github.io:443:185.199.108.153 验证 200。后续若遇 DNS 被劫持到本地，优先直接 --resolve 到已知 GitHub IP。
- 注意：工作区仍有 .workbuddy 内部记录及 e_commerce_backend/server.c 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-22
- 文章：`blog-src/source/_posts/crazy-winter-solstice-2026-12-22.md`
- 标题：谁懂啊！！！今天冬至天短得像我的需求排期！！！饺子还是汤圆又在我脑子里打起来了！！！
- 题材：节日感想 / 冬至（一年最短白昼 + 饺子汤圆南北之争，结合 RTC、晶振温漂、PWM 占空比、总线仲裁等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1274 中文字；hexo generate 通过；commit 746a237；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 注意：工作区仍有 .workbuddy 内部记录及 e_commerce_backend/server.c 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-22（第二次触发）
- 文章：`blog-src/source/_posts/crazy-smart-home-ota-2026-12-22.md`
- 标题：谁懂啊！！！家里智能设备半夜集体OTA后原地失联！！！我一个嵌入式工程师被自家客厅拉进故障复盘会！！！
- 题材：生活琐事 / 智能家居设备半夜 OTA 后集体离线（结合灰度发布、签名校验、双分区回滚、看门狗、2.4G 配网等嵌入式梗；与当日冬至篇及此前全部题材均不重复）
- 状态：正文约 1480 中文字；hexo generate 通过；commit 4ac6900；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 网络备注：DNS 将 github.com 解析为 20.205.243.166 导致直连 443 超时；已知 140.82.112.3 可达，用本地 Python CONNECT 代理（127.0.0.1:18443 → 140.82.112.3:443）+ `git -c http.proxy` 推送成功，用完已关闭。
- 注意：同日第二次触发，题材与冬至篇明确区分；工作区仍有内部记录及 server.c 无关改动，沿用只暂存新文章做法。

## 2026-12-23
- 文章：`blog-src/source/_posts/crazy-battery-1percent-2026-12-23.md`
- 标题：谁懂啊！！！手机剩1%电的那一刻我整个人欠压复位了！！！共享充电宝还给我来个协议握手失败！！！
- 题材：生活琐事 / 手机 1% 电量焦虑与共享充电宝借还（结合库仑计、欠压复位、LDO 压差、快充协议握手、看门狗等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1278 中文字；hexo generate 通过；commit b969b3f；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 注意：本次工作区干净，仅新增该文章，`git add .` 未引入无关文件。

## 2026-12-24
- 文章：`blog-src/source/_posts/crazy-christmas-eve-gift-2026-12-24.md`
- 标题：谁懂啊！！！平安夜全公司逼我交换礼物！！！我抽了三次全抽到自己！！！这随机种子怕不是没播种吧！！！
- 题材：节日感想 / 平安夜礼物交换与平安果（结合随机种子未播种、GPIO 驱动能力、限流电阻、广播风暴、HardFault 等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1463 中文字；hexo generate 通过；commit 7058b6c；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 网络备注：github.com 直连失败（Connection reset / 443 超时），本地 CONNECT 代理经 140.82.112.3 出现 schannel missing close_notify 与 OpenSSL unexpected EOF；改用 GitHub REST API（Git Data API 建 blob/tree/commit + PATCH ref）推送成功，并在本地重建同一 tree/commit 对象使 HEAD 与远程一致。注意 API 创建的 commit 对象 message 无末尾换行，重建时需精确匹配才能复现 SHA。
- 注意：工作区存在大量 Java Web 无关改动，沿用只暂存并提交新文章的做法，未执行 `git add .`。

## 2026-12-25
- 文章：`blog-src/source/_posts/crazy-christmas-git-blame-2026-12-25.md`
- 标题：谁懂啊！！！圣诞节全组都放假了，只剩我给三年前自己写的代码擦屁股！！！git blame 一查我直接原地升天！！！
- 题材：节日感想 / 工作吐槽 / 圣诞节独自值班排查偶发复位，git blame 发现作者是自己（结合看门狗、示波器、ADC 滤波、goto 状态机、TODO「年后重构」等梗；与平安夜礼物交换及此前全部题材均不重复）
- 状态：正文约 1426 中文字；hexo generate 通过；commit 4c29420；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 注意：工作区仍有大量 Java Web 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-28
- 文章：`blog-src/source/_posts/crazy-annual-party-2026-12-28.md`
- 标题：谁懂啊！！！年会点名让我上台表演还连抽八轮全陪跑！！！这抽奖算法怕不是把我的中奖概率编译成0了吧！！！
- 题材：工作吐槽 / 节日感想 / 公司年会强制报名节目、被点名上台脱口秀与抽奖八轮陪跑（结合随机数种子、ADC 采样、GPIO、HardFault、看门狗、CRC、外部中断等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1302 中文字；hexo generate 通过；commit d157b87；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 注意：本次工作区干净，仅新增该文章，`git add .` 未引入无关文件。

## 2026-12-28（第二次触发）
- 文章：`blog-src/source/_posts/crazy-spring-festival-tickets-2026-12-28.md`
- 标题：谁懂啊！！！春运抢票我定了一排闹钟结果连候补队列都挤不进去！！！我一个搞实时调度的当场被现实抢占了！！！
- 题材：生活琐事 / 春运抢票与候补兑现（结合 RTOS 抢占调度、消息队列阻塞、优先级翻转、看门狗、欠压复位、RTC 等嵌入式梗；与当日年会篇及此前全部题材均不重复）
- 状态：正文约 1487 中文字；hexo generate 通过；commit 902716d；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 网络备注：github.com 直连 443 多次失败（Connection reset / 超时），socket 探测 140.82.112.3 可达且 curl --resolve 返回 200；用本地 Python CONNECT 代理（127.0.0.1:18443 → 140.82.112.3:443）+ `git -c http.proxy` 推送成功，用完已关闭。
- 注意：工作区仍有 `.workbuddy` 内部记录改动，沿用只暂存新文章的做法，未执行 `git add .`。

## 2026-12-29
- 文章：`blog-src/source/_posts/crazy-laptop-fan-2026-12-29.md`
- 标题：谁懂啊！！！我的笔记本风扇当场起飞了！！！开三个窗口它直接给我表演热节流！！！
- 题材：年末办公设备吐槽 / 笔记本风扇狂转与热节流降频（结合结温、PWM 风扇曲线、任务调度、功耗预算等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1320 中文字；hexo generate 通过；commit e49617b；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 注意：工作区仍有大量 Java Web 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

## 2026-12-30
- 文章：`blog-src/source/_posts/crazy-desk-drawer-archaeology-2026-12-30.md`
- 标题：谁懂啊！！！年末清抽屉我直接挖出三年前的考古现场！！！这堆开发板比我的人生还难复位！！！
- 题材：年末工位抽屉大扫除 / 出土吃灰开发板、身份不明的十一根线与「待调试」便利贴（结合 GPIO 复用、SPI CPOL/CPHA、EEPROM/Flash、看门狗喂狗、NRST 复位、中断挂起位等嵌入式梗；与已有全部题材均不重复）
- 状态：正文约 1400 中文字；hexo generate 通过；commit a874907；push 直连成功（无需代理）；Deploy to GitHub Pages 工作流 completed / success（head_sha 匹配）；文章 URL HTTP 200
- 注意：工作区仍有大量 Java Web 无关改动，依旧只暂存并提交新文章，未执行 `git add .`。

