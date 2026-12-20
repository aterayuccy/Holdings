# Holdings 安全設計與審查紀錄

[回到專案首頁](../README.md) · [開發與測試](development.md)

## 帳號與投資組合如何隔離

訪客可以直接試算。使用者登入後，伺服器會根據工作階段確認身分，再檢查投資組合的擁有者。以下三種情境都有自動化測試。

| 情境 | 保護方式 | 驗證程式 |
| --- | --- | --- |
| 多個來源嘗試登入同一帳號 | [登入次數限制](../server/src/main/java/io/github/aterayuccy/holdings/account/AccountAttempts.java)讓不同來源共用該帳號的密碼驗證次數上限。 | [SQLite 整合測試](../server/src/test/java/io/github/aterayuccy/holdings/account/SqliteStoreIntegrationTests.java) |
| 使用者要求開啟別人的組合 | [帳號 API](../server/src/main/java/io/github/aterayuccy/holdings/account/AccountController.java)從工作階段取得帳號，限制可存取的組合。 | [帳號 API 測試](../server/src/test/java/io/github/aterayuccy/holdings/account/AccountControllerTests.java) |
| 使用者同時在兩個分頁變更密碼與儲存組合 | [資料存取層](../server/src/main/java/io/github/aterayuccy/holdings/account/SqliteStore.java)在交易內核對帳號版本，拒絕過期工作階段的寫入。 | [SQLite 整合測試](../server/src/test/java/io/github/aterayuccy/holdings/account/SqliteStoreIntegrationTests.java) |

## 2026 年 12 月 13 日審查紀錄

以下版本、檢查結果與待處理風險均以當日為準。

審查涵蓋 Angular 試算頁、使用說明、帳號及組合管理、Java API、SQLite 存取、外部報價、相依套件，以及專案內的部署和備份設定。測試以隔離資料進行，未對正式環境做攻擊、壓力測試或帳號寫入，也未審查代管商內部系統或其他分支。

### 本次檢查與修正

| 範圍 | 檢查結果與處理 |
| --- | --- |
| 登入及帳號管理 | 保留既有 bcrypt 雜湊相容性、登入後的工作階段與 CSRF 權杖更新。除了來源限制，新增每個帳號的短期驗證次數限制，成功後重設。只有取得工作階段的請求會建立訪客工作階段。 |
| 投資組合 | 沿用參數化查詢與帳號歸屬檢查。讀取組合時，伺服器會在同一筆 SQLite 交易中確認工作階段版本並讀取資料，縮短帳號狀態變動造成的風險。 |
| 請求與資料邊界 | 保留請求大小、格式、欄位和持股筆數驗證，拒絕重複的 JSON 欄位。前端限制 API 請求為同源，不跟隨重新導向，查詢行情時不送帳號 Cookie。 |
| 網頁與瀏覽器 | Angular 採用一般範本繫結。前端僅以本機儲存空間保存語言與配色偏好。加入內容安全政策、防嵌入、禁止 MIME 類型猜測和權限政策。建置時停用會產生行內事件的樣式最佳化。 |
| 行情與錯誤處理 | 舊行情介面改回傳固定錯誤代碼，限制歷史資料快取筆數，服務端不再自動跟隨行情來源的重新導向。 |
| 部署與資料 | 檢查當時版控檔案及常見私鑰與權杖格式，未發現相符內容。補上 SQLite 資料檔與日誌排除規則，避免帶入版控或容器建置環境。正式站沿用網站公開目錄以外的私有資料目錄與安全 Cookie 設定。 |

### 相依套件與剩餘風險

- 前端正式依賴執行 `npm audit --omit=dev` 為 0 項。包含開發工具時，稽核列出 15 個受影響套件，其中 1 個高風險、14 個中風險。高風險的 [tar](https://github.com/advisories/GHSA-25mm-r35j-6hgm) 位於建置工具依賴鏈，未包入瀏覽器程式。保留相容版本，後續應在相容的 Angular 工具鏈更新後重新稽核，僅從可信來源安裝與解壓建置輸入。
- Java 更新至 Spring Boot 3.5.16、Tomcat 10.1.63、Jackson 2.21.10 與 Log4j 2.26.1。執行期套件版本與 OSV 比對後，仍有三則 Spring Framework 公告，分別涉及 [EscapedErrors](https://spring.io/security/cve-2026-59281/)、[SSE 視圖片段](https://spring.io/security/cve-2026-47890/) 和 [XsltView](https://spring.io/security/cve-2026-47884/)。當時的程式未使用這三項功能。由於 [Spring Boot 3.5 已結束開源維護](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/)，建議另行驗證並升級至仍受支援的主版本。
- 登入時，帳號不存在或密碼錯誤都會顯示相同訊息。註冊時會提示使用者名稱是否已被使用，因此仍可透過註冊判斷名稱是否存在。現有註冊次數限制可降低大量嘗試的風險。
- 內容安全政策限制腳本同源，保留 Angular 元件所需的行內樣式表。公開報價仍仰賴第三方服務的可用性。服務擴大前應在代管入口檢視流量限制與資源使用狀況。

### 驗證方式

前端計算測試、Java 單元及整合測試、隔離 HTTP 測試涵蓋試算、請求驗證、帳號切換、組合歸屬、舊資料相容性和資料庫失效處理。另以瀏覽器檢查登入、登出、組合儲存與重新開啟、桌機與手機版面。結果限於本次程式版本及稽核資料，無法保證網站不存在其他漏洞。

檢查時參考 [OWASP 驗證指引](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html)、[OWASP HTTP 安全標頭指引](https://cheatsheetseries.owasp.org/cheatsheets/HTTP_Headers_Cheat_Sheet.html) 與 [Angular 安全指引](https://angular.dev/best-practices/security)。
