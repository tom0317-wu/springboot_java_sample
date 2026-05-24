# witsClassSample1

> 教育訓練用雙系統範例：**Spring Boot REST API** + **JSP / Servlet 前端**。
> 設計上刻意保持簡單、註解豐富，給第一次接觸這兩個技術的工程師逐段講解使用。

```
witsClassSample1/
├── system-a-springboot/   ← 系統 A：Spring Boot 3.4 REST API（jar，port 8080）
├── system-b-jsp/          ← 系統 B：JSP + Servlet（war，部署到 Tomcat 11，port 8082）
├── docs/                  ← 完整文件（重點先看這裡）
├── .env.example           ← 環境變數範本
└── apache-tomcat-11.0.22/ ← 不在 repo 中，請自行下載（見下）
```

## 文件入口

| 文件 | 內容 |
|---|---|
| [docs/README.md](docs/README.md) | 系統總覽、啟動順序、互動圖 |
| [docs/SYSTEM-A.md](docs/SYSTEM-A.md) | 系統 A 全技術說明（Controller / MyBatis-Plus / Filter / Interceptor / AOP / Swagger / Profile） |
| [docs/SYSTEM-B.md](docs/SYSTEM-B.md) | 系統 B 全技術說明（JSP / Servlet / 原生 XHR / CORS / 部署） |
| [docs/TRAINING-NOTES.md](docs/TRAINING-NOTES.md) | 講師教學節奏、常見問題、延伸練習 |
| [docs/TEST-REPORT-*.md](docs/) | 交叉測試報告與修復紀錄 |
| [CLAUDE.md](CLAUDE.md) | 給 AI coding agent 看的專案 context（人類也可以讀） |

## 快速開始（clone 後三步驟）

1. **準備 MySQL `world` schema**
   - 本機 MySQL 啟動，匯入 [`world` sample database](https://dev.mysql.com/doc/index-other.html)
   - 預設帳密 `root` / `11111111`（要改請見「環境變數」段）

2. **下載 Tomcat 11.0.22**（repo 沒有附）
   - 到 [Apache Tomcat 11 archive](https://archive.apache.org/dist/tomcat/tomcat-11/v11.0.22/bin/) 抓 `apache-tomcat-11.0.22.zip`
   - 解壓到專案根目錄，結果應為 `witsClassSample1/apache-tomcat-11.0.22/`
   - **編輯 `conf/server.xml`**：把 `<Connector port="8080"` 改為 `port="8082"`（避免與系統 A 衝）

3. **啟動**
   ```bash
   # 視窗 1：系統 A
   cd system-a-springboot
   mvn -q clean package -DskipTests
   java -jar target/system-a-springboot-1.0.0.jar

   # 視窗 2：系統 B（war 部署 + Tomcat）
   cd system-b-jsp
   mvn -q clean package
   cp target/system-b-jsp.war ../apache-tomcat-11.0.22/webapps/
   cd ../apache-tomcat-11.0.22/bin
   ./startup.bat        # Linux/macOS: ./startup.sh
   ```

4. **打開瀏覽器**
   - 系統 A Swagger：http://localhost:8080/swagger-ui/index.html
   - 系統 B 登入頁：http://localhost:8082/system-b-jsp/（admin / admin123）

## 環境變數

預設值寫在 [application-dev.yml](system-a-springboot/src/main/resources/application-dev.yml)，**本機跑教學完全不必設**；想覆寫資料庫連線時：

```bash
cp .env.example .env       # .env 已在 .gitignore，不會被 commit
# 編輯 .env 後：
export $(cat .env | xargs)  # PowerShell 請改 Get-Content .env | % { ... }
java -jar system-a-springboot/target/system-a-springboot-1.0.0.jar
```

支援的變數：`MYSQL_URL` / `MYSQL_USER` / `MYSQL_PASSWORD`。

## 環境需求

- JDK 22（也可用 21；本專案 build target 為 22）
- Maven 3.9+
- MySQL 8 含 `world` sample schema
- Tomcat 11.0.22

## 注意事項（給拿來教學/作業的人）

- 登入是寫死的 `admin / admin123`、token 是 UUID 字串，**不是真的 JWT**，僅供教學示範。
- AuthInterceptor 只比對 `X-Auth-Token` 前綴 `demo-token-`，無到期/撤銷。
- CORS Filter 設 `Allow-Origin: *`，正式環境必須收斂。
- MySQL 預設密碼僅供教學環境，請勿把這份設定原樣搬到任何對外環境。

## 授權

教學用範例，無特定授權；學員作業 / 個人練習可自由 fork 使用。
