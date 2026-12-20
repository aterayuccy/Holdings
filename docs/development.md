# 開發、測試與部署

[回到專案首頁](../README.md) · [安全性檢查](security.md)

## 本機執行

以下指令都從專案根目錄執行。Docker 與分開啟動前後端是兩種開發方式，預設都會用到連接埠 1010。

### Docker Compose

```sh
docker compose up --build
```

開啟 [localhost:1010](http://localhost:1010)。[Compose 設定](../compose.yaml)會在首次執行時以具名磁碟區 `sqlite-data` 儲存開發用的 `accounts.sqlite`。如需改變主機連接埠，可先設定環境變數 `PORT`。

舊版資料夾名稱為 `ShareBalance`。若曾用舊名稱啟動 Compose，請執行 `docker compose -p sharebalance up --build` 以沿用原本的磁碟區。若之前有自訂 Compose 專案名稱，請將 `sharebalance` 換成該名稱。

### Windows 前後端分開執行

安裝 JDK 21 及 Node.js 22.13 以上的 22.x 版或 24.x 版。第一個 PowerShell 視窗啟動 Spring Boot，使用獨立的開發資料夾。

```powershell
$env:SHAREBALANCE_DATA_DIR = Join-Path $PWD '.runtime/local-sqlite'
$env:SHAREBALANCE_ALLOW_CREATE = 'true'
./server/start.ps1
```

在第二個 PowerShell 視窗啟動 Angular 開發伺服器。

```powershell
npm --prefix client ci
npm --prefix client run dev
```

開啟 [localhost:5173](http://localhost:5173)。Angular 會將 `/api/` 的請求轉送到後端的 1010 埠。可用 [本機就緒檢查](http://localhost:1010/api/ready)確認後端能否讀取資料庫。

## 頁面與資料流

| 路徑 | 用途 |
| --- | --- |
| `/` | 訪客可搜尋股票或 ETF，填入現有股數、期望比例、投入或提取金額。登入後可儲存組合。 |
| `/portfolio` | 登入後可開啟、重新命名或刪除組合。點選組合會回到首頁並重新取得報價。 |
| `/guide` | 中英文使用說明。右上角選單可切換語系與外觀，偏好儲存在瀏覽器中。 |
| `/api/quote?symbol=AAPL` | Java 透過 [YahooFinanceService](../server/src/main/java/io/github/aterayuccy/holdings/service/YahooFinanceService.java) 取得報價。行情來源可能延遲或暫時無法使用。 |
| `/api/account` | 處理登入、帳號管理與組合讀寫。瀏覽器使用工作階段 Cookie，後端重啟後須重新登入。 |
| `/api/ready` | 確認服務及 SQLite 是否就緒。 |

**再平衡計算**　使用者選擇台幣或美元計價。投入和提取都輸入非負數，程式將提取轉成負現金流。金額為 0 時只調整既有部位。期望比例合計須為 100%。

```text
每股計價金額 = 原幣股價 × 原幣換成計價幣別的匯率
調整後總市值 = Σ（現有股數 × 每股計價金額）＋ 淨現金流
調整股數 = 調整後總市值 × 期望比例 ÷ 每股計價金額 − 現有股數
```

公式中的 60% 以 0.6 代入。調整股數為正代表買進，為負代表賣出。報價更新時，同批次內的標的共用匯率請求。切換組合後，前一組合尚未完成的請求結果會被忽略。

**帳號與組合**　訪客開啟帳號視窗時預設為登入，可在按鈕下方切換至註冊。登入僅驗證既有帳號，註冊成功後會自動登入。新密碼至少 10 碼，須含英文字母和數字，也可加入符號。帳號管理支援變更名稱、密碼及刪除帳號與所屬組合。

每個組合保存標的代號、股數、期望比例、計價幣別及現金流，也可儲存尚未完成的草稿。第一次儲存會建立組合，後續儲存更新同一筆。未命名的組合以最後儲存的本地時間辨識。可用鉛筆重新命名、磁碟片儲存、圓形加號新建組合，或按 × 確認刪除後回到空白試算頁。

## 建置與驗證

```powershell
npm --prefix client ci
npm --prefix client test
./alwaysdata/build.ps1
node --test server/tests/accounts.test.mjs
```

1. [前端測試](../client/src/rebalance.test.js)以固定報價驗證投入與提取、換匯前後股數一致性、全額提取、輸入驗證和圓餅圖資料。
2. [建置腳本](../alwaysdata/build.ps1)先建置 Angular，再透過 Maven Wrapper 執行 Java 測試與打包，產出包含前端的 `server/target/holdings.jar`。
3. [HTTP 整合測試](../server/tests/accounts.test.mjs)在本機以暫存 SQLite 啟動 JAR，驗證既有密碼、跨帳號隔離、多組合讀寫、舊版單一組合轉換，以及正式模式下找不到資料庫時拒絕建立空庫的行為。

## 更新 alwaysdata 既有站台

Java 與 Angular 由同一個程序提供服務。沿用舊版 PHP 站台的 `accounts.sqlite`，保留帳號、密碼雜湊、組合 ID、名稱與持股。舊版單一組合會在資料庫升級時轉入多組合結構。環境變數與資料目錄保留原本的 `SHAREBALANCE` 命名，以延續既有部署。

1. 將通過測試的 JAR 放在獨立的非公開版本目錄。記錄目前使用的 JAR 路徑和 `SHAREBALANCE_DATA_DIR`。若主機帳號曾改名，先確認現行帳號的家目錄和原有 `accounts.sqlite` 所在位置。
2. 執行[備份腳本](../alwaysdata/backup_sqlite.py)，在網站目錄與 Git 儲存庫之外保存一致的備份。腳本會執行 SQLite 完整性和外鍵檢查，並列出帳號及組合筆數。

   ```sh
   python3 alwaysdata/backup_sqlite.py /path/to/accounts.sqlite /private/backup/directory
   ```

3. 在獨立目錄複製一份備份檔並命名為 `accounts.sqlite`。以這份副本演練啟動、就緒檢查及資料升級，核對帳號與組合筆數。正式切換前暫停寫入，再做一次備份。
4. 將站台類型設為 **User Program**，確認下列設定。將 `<account>` 換成目前的 alwaysdata 帳號，讓資料目錄指向已確認的既有檔案所在目錄。

   | 環境變數 | 設定值 |
   | --- | --- |
   | `JAVA_VERSION` | `21` |
   | `SHAREBALANCE_DATA_DIR` | `/home/<account>/.sharebalance-data` |
   | `SHAREBALANCE_ALLOW_CREATE` | `false` |
   | `SERVER_SERVLET_SESSION_COOKIE_SECURE` | `true` |

5. 使用主機指定的連接埠，將下列 JAR 路徑換成新版本的實際路徑。

   ```sh
   java -Xms24m -Xmx96m -Xss512k -XX:+UseSerialGC -XX:ActiveProcessorCount=1 -jar /path/to/holdings.jar --server.address=:: --server.port=$PORT
   ```

6. 確認 `/api/ready` 回傳 HTTP 200，重新登入並開啟既有組合，再用測試帳號儲存、重載並核對內容。若須回退，優先切回前一版 Java 程式並沿用目前的 SQLite，以保留切換後的寫入。使用備份復原前須先比對並處理新增或變更的資料。

[alwaysdata Java 設定說明](https://help.alwaysdata.com/en/docs/web-hosting/languages/java/configuration/)

## Google 搜尋與公開頁面

[網站地圖](../client/public/sitemap.xml)只收錄首頁和使用說明。[robots.txt](../client/public/robots.txt)提供地圖網址。組合管理頁與 API 會回傳 `X-Robots-Tag: noindex`，帳號資料的存取權仍由後端驗證。

使用 Google Search Console 新增網址前置字元資源 `https://holdings.alwaysdata.net/`。若採 HTML 檔案驗證，請將 Google 指定的完整檔名設為站台環境變數 `GOOGLE_SITE_VERIFICATION_FILE`，重新啟動後再點選驗證。伺服器只會回應設定的檔名，預設停用。驗證完成後保留設定，並在 Search Console 提交 `sitemap.xml`。

## 歷史資料移轉工具

Holdings 使用 SQLite。[歷史匯入工具](../server/tools/legacy/migrate-sqlite.md)保留了將 SQLite 資料轉入 MongoDB 的驗證流程。一般本機開發與正式部署均可略過。
