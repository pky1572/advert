---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: 2bca3d6a2e54681bfd8176897022a16f_bcf99083f5d311f18ec4525400ffa3eb
    ReservedCode1: 3bgst8TFMUNwUMydTEdJpeqqD/fK572ljBtO4mbxfJeFmxDmxuIDOBcePDHulsDNbyriqVdii8IgOq/j7sxML4wJl+U8CHLTf/Qo33cWXaCqzM7rqhCbLuEo/dNAuI8T/+C5irvlVqY1H6jYWz42P8X7mIAFgqQz3B+a0a2tRoft0tV3D3fQnGpa/jo=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: 2bca3d6a2e54681bfd8176897022a16f_bcf99083f5d311f18ec4525400ffa3eb
    ReservedCode2: 3bgst8TFMUNwUMydTEdJpeqqD/fK572ljBtO4mbxfJeFmxDmxuIDOBcePDHulsDNbyriqVdii8IgOq/j7sxML4wJl+U8CHLTf/Qo33cWXaCqzM7rqhCbLuEo/dNAuI8T/+C5irvlVqY1H6jYWz42P8X7mIAFgqQz3B+a0a2tRoft0tV3D3fQnGpa/jo=
---

# advert · 广告投放自动截图归档系统

基于 Selenium 的广告投放监测工具：按计划自动打开指定汽车媒体网站，截取广告区域画面，解析页面标题，按车型规则归类后入库，并提供网页检索与 Excel 导出。

> 项目起点是 2017 年前后的一个 Java 练手项目，2026 年完成跨平台化改造：数据库由 MySQL 换成内嵌 H2，浏览器与驱动随包分发，可打包成不依赖目标机环境的离线程序，在 Ubuntu 与 Windows 上后台常驻运行。

---

## 目录

- [功能特性](#功能特性)
- [系统架构](#系统架构)
- [业务流程](#业务流程)
- [技术栈](#技术栈)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [可视化 XPath 取点](#可视化-xpath-取点)
- [数据模型](#数据模型)
- [定时任务](#定时任务)
- [页面路由](#页面路由)
- [项目结构](#项目结构)
- [已知限制](#已知限制)
- [Roadmap](#roadmap)

---

## 功能特性

| 能力 | 说明 |
| --- | --- |
| 定时自动截图 | Quartz 按 cron 触发，遍历启用状态的网站逐个截图，无需人工干预 |
| 区域定位 | 通过 XPath 指定截图前需要滚动到的区域，以及需要悬浮触发的按钮，解决广告位懒加载问题 |
| 可视化取点 | 内置 `/xpath` 页面，输入网址后在截图上点选目标位置，自动生成唯一 XPath，可一键保存到 `position`、`reptile`，无需手工编写 |
| 标题解析归集 | 从广告位容器的 HTML 中提取 `<a>` 链接与标题，形成「截图 + 落地页 + 标题」三元组 |
| 车型规则归类 | 按标题关键词匹配车型规则，命中标记为有效数据，未命中归入「未归类」 |
| 网页检索 | 按状态（正常 / 无效 / 已删除）浏览截图记录，支持编辑、删除、手工补录 |
| Excel 导出 | 导出选中日期的记录，并将对应截图按标题重命名后一并复制到导出目录 |
| 无外部依赖运行 | H2 文件库 + 随包 Chrome + 随包 JRE，目标机不需要装 MySQL、Chrome 或 Java |

---

## 系统架构

```mermaid
flowchart LR
    Q[Quartz 定时器] -->|cron 触发| J[Job 执行器]
    J --> C[AutomaticController]
    C -->|读取规则| DB[(H2 文件库)]
    C -->|遍历启用网站| S[Selenium 4 + Headless Chrome]
    S -->|打开页面 / 滚动 / 悬浮| W[汽车媒体网站]
    S -->|整页截图 PNG| FS[data/screenshots]
    S -->|解析 a 标签| P[标题与链接]
    P -->|关键词匹配车型| DB
    FS -->|导出时复制| EX[data/export]
    U[浏览器访问 8888] -->|FreeMarker 页面| C
```

分层结构为典型的 Controller → Service → DAO → MyBatis XML → H2，视图层使用 FreeMarker 模板 + 一套基于 Bootstrap 4 的后台主题。

---

## 业务流程

1. **触发**：Quartz 按 cron 调用 `screenshotol()`，也可访问 `/screenshot` 手工触发。
2. **取数**：查询状态为启用的车型字典、关键词规则、待监测网站。
3. **逐站截图**：对每个网站，查出该站配置的定位区域（`position`）与标题容器（`reptile`），启动一次 headless 浏览器：
   - 滚动到 `region` 指定的 XPath 元素；
   - 若配置了 `scrollarea`，将鼠标悬浮到该元素，触发广告位展开或轮播；
   - 等待页面稳定后整页截图，保存为 `data/screenshots/yyyyMMdd/yyyyMMddHHmmssSSS_{locationid}.png`。
4. **解析**：从 `divtitle` 指定容器的 `innerHTML` 中正则提取 `<a href="...">标题</a>`。
5. **归类**：标题包含某条规则的 `roletitle` 关键词时，写入对应 `modelname` 并置 `state=1`；否则写入「未归类」并置 `state=2`。
6. **入库**：批量写入 `picture` 表。
7. **导出**：定时或手工触发，将当日记录写入 Excel，并把截图按「标题_主键.png」复制到 `data/export/yyyyMMdd/`。

`picture.state` 语义：`1` 正常有效，`2` 无效（未匹配到车型），`0` 已删除。

---

## 技术栈

| 分类 | 选型 | 版本 |
| --- | --- | --- |
| 框架 | Spring Boot | 2.7.18 |
| 语言 | Java（编译目标） | 11 |
| 运行时 | Temurin JRE（分发包内置） | 21 |
| 持久层 | MyBatis Spring Boot Starter | 2.2.2 |
| 数据库 | H2 文件模式（`MODE=MySQL`） | 2.2.224 |
| 浏览器自动化 | Selenium Java | 4.25.0 |
| 浏览器 | Chrome for Testing headless shell | 159.0.8154.59 |
| 驱动 | chromedriver（与浏览器同版本） | 159.0.8154.59 |
| 调度 | Spring Boot Starter Quartz | 随 Spring Boot |
| 视图 | FreeMarker | 随 Spring Boot |
| 导出 | 阿里 EasyExcel | 2.2.3 |
| 日志 | Logback | 随 Spring Boot |

> 浏览器与驱动版本必须严格配对。升级时两者一起替换，并保持主版本号一致；否则会话创建会失败。

---

## 快速开始

### 方式一：使用离线分发包（推荐给部署环境）

分发包内含 JRE、Chrome、chromedriver 与 H2，目标机无需安装任何依赖。

```bash
# Linux（Ubuntu 20.04+ x86_64）
tar -xzf advert-linux-x64.tar.gz
cd advert-linux-x64
sudo ./install-deps.sh      # 仅最小化系统需要，桌面版通常可跳过
./start.sh                  # 后台启动
sudo ./install-service.sh   # 可选：注册 systemd，开机自启
./stop.sh
```

```bat
:: Windows x64：解压到纯英文路径后用管理员权限运行
install-service.bat         :: 注册计划任务（SYSTEM 账户，开机自启）
start.bat
stop.bat
uninstall-service.bat
```

启动后访问 `http://<主机IP>:8888/`。

### 方式二：源码运行

需要 JDK 11+ 与 Maven，另外需自备 Chrome 与 chromedriver，并在 `config/application.properties` 中指定路径。

```bash
git clone https://github.com/pky1572/advert.git
cd advert
mvn -DskipTests package
mkdir -p config
cp src/main/resources/application.properties config/application.properties
# 按实际环境修改 config/application.properties 中的浏览器与驱动路径
java -jar target/advert.jar
```

首次启动会自动创建 `data/db/advert.mv.db` 并执行建表脚本，无需手工导入 SQL。

---

## 配置说明

外部配置文件为 **jar 同级目录下的 `config/application.properties`**，会覆盖包内默认值，修改后重启生效。所有相对路径均以进程工作目录为基准，整体迁移目录不会破坏配置。

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `server.address` | `0.0.0.0` | 监听所有网卡，便于局域网访问 |
| `server.port` | `8888` | HTTP 端口 |
| `spring.datasource.url` | `jdbc:h2:file:./data/db/advert;MODE=MySQL;...` | H2 文件库位置 |
| `app.chrome.binary-path` | `./browser/linux64/chrome-linux64/chrome` | 浏览器可执行文件（Windows 为 `./browser/win64/chrome-win64/chrome.exe`） |
| `app.chrome.driver-path` | `./browser/linux64/chromedriver` | 驱动可执行文件 |
| `app.chrome.headless` | `true` | 为 `true` 时追加 `--headless=new`，服务器无桌面环境必须开启 |
| `app.chrome.user-data-dir` | `./data/chrome-profile` | 独立浏览器配置目录，不触碰系统 Chrome 配置 |
| `app.chrome.page-load-timeout-seconds` | `60` | 页面加载超时 |
| `app.chrome.screenshot-delay-millis` | `2000` | 滚动/悬浮后的等待时间，用于等广告位渲染 |
| `app.storage.screenshot-dir` | `./data/screenshots` | 截图根目录，按日期分子目录 |
| `app.storage.export-dir` | `./data/export` | Excel 与截图副本导出目录 |
| `app.storage.log-dir` | `./logs` | 应用日志目录 |

分发包为两个平台各生成了一份匹配的配置：Linux 指向 `browser/linux64/chrome-linux64/chrome`，Windows 指向 `browser/win64/chrome-win64/chrome.exe`，均携带完整版 Chrome for Testing。原 chrome-headless-shell 在 Selenium 4 下会出现 `unable to discover open pages`，已弃用。

---

## 数据模型

六张表，均为自增主键，表名与字段名保留历史拼写（`pictreid`、`pictreurl`），以避免历史数据和前端失效。

| 表 | 作用 | 关键字段 |
| --- | --- | --- |
| `website` | 待监测的媒体网站 | `websitename`、`websiteurl`、`state` |
| `position` | 页面上需要截图的位置 | `websiteid`、`region`（滚动目标 XPath）、`scrollarea`（悬浮触发 XPath）、`level` |
| `reptile` | 位置内的标题容器 | `locationid`、`websiteid`、`divtitle`（取 innerHTML 的 XPath） |
| `role` | 标题关键词 → 车型的归类规则 | `roletitle`、`modelname`、`websiteid` |
| `brand` | 车型字典 | `modelid`、`modelname`、`state` |
| `picture` | 截图归档记录 | `websiteid`、`websiteurl`、`websitename`、`articleurl`、`title`、`pictreurl`、`modelname`、`level`、`state` |

初始化脚本：`src/main/resources/db/schema-h2.sql`（幂等建表）与 `data-h2.sql`（写入默认「未归类」车型）。原始 MySQL 脚本保留在 `src/main/java/com/example/xuerun/advert/sql/mysql.sql` 供参考。

关系上以 `websiteid` 与 `locationid` 为逻辑关联，未建立物理外键，便于分批导入与清理。

### 配置数据的维护方式

网页端只提供了 `website`、`role`、`picture` 三张表的界面。`position`（截图位置）、`reptile`（标题容器）、`brand`（车型字典）没有管理页面，需要通过 SQL 维护，这是使用前的必要准备工作：

1. 在 `website` 中新增目标站点；
2. 在 `position` 中为该站点配置截图位置：`region` 填滚动目标的 XPath，`scrollarea` 填需要悬浮的元素 XPath（可为空），`level` 填区分标记；
3. 在 `reptile` 中配置标题容器 XPath（`divtitle`），其 `locationid` 对应上一步的位置；
4. 在 `role` 中建立「标题关键词 → 车型」的映射，供截图后自动归类。

第 2、3 步现在也可以直接在 `/xpath` 页面完成：打开目标站点、点选取点、选择保存目标即可写库，无需手工编写 XPath。其余情况仍可通过以下入口维护：

```bash
# 停服务后，用 H2 自带 Shell 直接改库（H2 jar 在包内 maven 依赖或分发包中）
java -cp h2-2.2.224.jar org.h2.tools.Shell \
  -url "jdbc:h2:file:./data/db/advert" -user sa -password ""
```

或在配置中临时开启 Web 控制台后访问 `http://<IP>:8888/h2-console`：

```properties
spring.h2.console.enabled=true
spring.h2.console.settings.web-allow-others=true
```

H2 控制台无鉴权，仅限内网临时开启，用完请关闭。

---

## 定时任务

调度配置位于 `util/timing/QzConfig.java`，三个任务共用同一套 Job 类：

| Job | cron | 实际执行时间 | 动作 |
| --- | --- | --- | --- |
| `FirstJob` | `01 00 10 * * ? *` | 每天 10:00:01 | 全站截图并入库 |
| `SecondJob` | `01 00 09 * * ? *` | 每天 09:00:01 | 导出 Excel |
| `ThirdJob` | `01 00 12 * * ? *` | 每天 12:00:01 | 整理截图并导出 |

cron 目前硬编码在代码中，调整执行时间需要改源码重新打包。若需频繁调整，建议改为读取配置项。

---

## 可视化 XPath 取点

给不写代码的运营人员准备的截图位置维护工具，用来替代手工编写 `position.region`、`position.scrollarea` 与 `reptile.divtitle`。

访问 `/xpath`：

1. 输入目标网址，服务端用包内 Chrome 以 headless 模式打开，返回当前视口截图；
2. 在截图上点击目标位置，后台通过 `document.elementFromPoint` 命中元素，生成 XPath，并统计该 XPath 在页面中的命中数量；
3. 页面显示元素标签、id、class、文本与高亮框，可手工微调 XPath 后点「校验唯一性」重新定位；
4. 选择保存目标（截图区域 / 悬浮元素 / 标题容器）与对应网站、位置记录，一键写库，也可新建定位记录。

辅助能力：上滚/下滚、回到顶部/底部、刷新、后退；滚动后截图与坐标映射同步换算；复制 XPath。

**书签脚本兜底**：取点页右下角提供 `picker.js` 书签，拖到浏览器书签栏后，可在操作员本机浏览器中对任意已登录页面悬停高亮、点击生成 XPath 并复制，粘贴回后台保存。适用于服务端拿不到登录态、或服务端与本地看到的页面不一致的站点。

注意：

- 服务端渲染结果受服务器网络、Cookie、地域影响，与操作员本地页面可能不同，优先用书签脚本核对；
- 截图上的 iframe 内部元素无法直接命中，只能取到 iframe 本身；
- 动态 class 的站点建议生成后先点「校验唯一性」，确认命中数为 1 再保存；
- 取点会话保存在内存中，服务重启后需重新打开页面。

---

## 页面路由

| 路径 | 方法 | 说明 |
| --- | --- | --- |
| `/` | GET | 首页 |
| `/screenshot` | GET | 手工触发一次全站截图 |
| `/pictureExcle` | GET | 手工导出 Excel |
| `/picture/picturelist?state=1` | GET | 截图记录列表（1 正常 / 2 无效 / 0 已删除） |
| `/picture/pictureedit?pictreid=` | GET | 编辑单条记录 |
| `/picture/updatepicture` | POST | 保存编辑 |
| `/picture/deletepicture` | GET | 逻辑删除（state 置 0），并联动停用标题命中的规则 |
| `/picture/toinsertpicture`、`/picture/insterpicture` | GET / POST | 手工补录 |
| `/role/rolelist`、`/role/insert` 等 | GET / POST | 归类规则维护 |
| `/website/websitelist` | GET | 监测网站列表 |
| `/xpath` | GET | 可视化 XPath 取点页面 |
| `/xpath/api/open`、`/pick`、`/scroll`、`/resolve`、`/save`、`/close` | POST | 打开页面、取点、滚动、校验、保存与关闭会话 |
| `/model/selectOne`、`/position/selectOne`、`/reptile/selectOne` | GET | 字典与配置查询接口 |

---

## 项目结构

```
advert/
├── config/application.properties        # 外部运行配置（覆盖包内默认值）
├── src/main/java/com/example/xuerun/advert/
│   ├── AdvertApplication.java           # 启动类
│   ├── config/                          # 配置属性绑定、FreeMarker 视图解析
│   ├── controller/                      # 页面与接口入口
│   ├── service/、service/impl/          # 业务层
│   ├── dao/                             # MyBatis Mapper 接口
│   ├── entity/、entity/vo/              # 实体与传输对象
│   ├── util/AutomaticOpenChrome.java    # Selenium 截图与 HTML 解析核心
│   ├── util/timing/                     # Quartz 调度与三个 Job
│   └── sql/mysql.sql                    # 原始 MySQL 建表脚本（仅参考）
├── src/main/resources/
│   ├── application.properties           # 包内默认配置
│   ├── db/schema-h2.sql、data-h2.sql     # H2 建表与初始化
│   ├── mapper/*.xml                     # MyBatis SQL
│   ├── templates/                       # FreeMarker 页面
│   ├── static/                          # 前端静态资源
│   └── logback-spring.xml               # 日志配置
└── pom.xml
```

---

## 已知限制

- **无登录鉴权**：全部页面与接口公开可访问，仅适合内网部署。暴露到公网前必须在前置 Nginx 加 Basic Auth，或接入 Spring Security。
- **截图为人眼视角的整页截图**：一个位置一张图，不做元素级裁剪，也不做图片内容识别，车型判定依赖标题文本。
- **解析依赖页面结构**：`<a>` 标签提取为正则实现，目标站点改版即失效，需要同步调整 `position`、`reptile` 的 XPath。
- **强反爬站点可能失败**：Cloudflare Turnstile、reCAPTCHA、指纹校验等无法保证通过；本项目未引入 stealth 方案。
- **中文显示依赖系统字体**：精简版 Linux 未装中文字体时，截图中的中文会显示为方块，需安装 `fonts-noto-cjk`。
- **单实例单写**：H2 文件库不适合多进程并发写，同一数据目录只能运行一个实例。
- **全量查询**：列表与导出均为全表查询，数据量到十万级后需要补分页与索引优化。
- **定时任务串行**：Quartz 默认线程池下，网站数量多时一轮截图耗时较长，可能影响下一轮触发。
- **取点会话为内存态**：`/xpath` 的浏览器会话按实例保存在 JVM 内存，重启即失效，多实例部署需改造为集中存储。
- **取点不支持 iframe 内部**：截图点击只能命中 iframe 元素本身，跨域 iframe 内容需用书签脚本在本地取点。

---

## Roadmap

- [ ] 定时任务 cron 外置到配置文件，支持页面动态调整
- [ ] 增加登录鉴权与操作审计
- [ ] 截图改为元素级裁剪，支持按位置保存局部图
- [ ] 解析层由正则升级为 DOM 选择器，并提供改版自检
- [ ] 列表分页、按车型/日期/网站多条件筛选
- [x] 提供可视化 XPath 取点页面，运营可自助维护截图位置
- [ ] 截图任务并发化与失败重试队列
- [ ] 提供 Docker 镜像与 docker-compose 部署方式

---

## 说明

本项目最初用于广告公司内部投放取证，代码中保留了当年的命名习惯与部分历史拼写。改造目标是让它在今天仍然能低成本跑起来，而不是重写成一个通用爬虫框架。
*（内容由AI生成，仅供参考）*
