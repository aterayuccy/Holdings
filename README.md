# Holdings｜投資組合再平衡試算

[線上試算](https://holdings.alwaysdata.net/) · [使用說明](https://holdings.alwaysdata.net/guide) · [本機開發與測試](docs/development.md) · [自動化驗證](.github/workflows/verify.yml)

想把台股和美股 ETF 調回六四比，這次該買進或賣出幾股？輸入現有股數、期望比例和投入或提取的金額，Holdings 會將各檔市值換算成台幣或美元，列出應買賣的股數，並用兩張圓餅圖對照調整前後的配置。

**Angular 21 · TypeScript · Java 21 · Spring Boot · SQLite · Docker**

**免登入即可試算。** 加入 `2330` 和 `VOO`，填入現有股數，把期望比例設為 60% 和 40%。選擇台幣計價，先將金額設為 0，再改成投入 10,000 元，觀察哪些交易跟著改變。

登入後可儲存多組配置與草稿。換裝置時，從[投資組合管理](https://holdings.alwaysdata.net/portfolio)開啟已存的組合，系統就會重新取得報價。

## 提取 200 元，為什麼還要買進？

假設目前只持有 A，總市值為 1,000 元。提取 200 元後，希望 A、B 各占一半，兩檔的期望市值就都是 400 元。

![原有 1,000 元全數持有 A，賣出 A 收回 600 元、買進 B 支出 400 元，提取 200 元後 A、B 各占 50%](docs/rebalance.svg)

| 標的 | 假設股價 | 現有股數 | 期望股數 | 調整方式 |
| --- | ---: | ---: | ---: | ---: |
| A | 100 元 | 10 | 4 | 賣出 6 股 |
| B | 50 元 | 0 | 8 | 買進 8 股 |

賣出 A 收回 600 元，買進 B 花掉 400 元，差額正好是要提取的 200 元。這個案例也收錄在[計算測試](client/src/rebalance.test.js)中。

試算允許小數股，畫面最多顯示至小數點後兩位。結果未計入手續費、交易稅及成交價差。

## 技術設計

Spring Boot 在同一個 JAR 提供 Angular 頁面和 API，帳號與組合存放在 SQLite。每次向 `main` 提交合併請求，GitHub Actions 會執行試算測試、建置前後端，再啟動打包好的服務測試 HTTP 介面。

| 設計問題 | 實作方式 |
| --- | --- |
| 調整比例時需要重新取得報價嗎？ | [Angular Signals](client/src/calculator.component.ts) 追蹤輸入，直接用現有報價呼叫[再平衡函式](client/src/rebalance.js)。計算和介面分開，可用固定價格驗算。 |
| 多檔美股如何用相同匯率？ | [報價模組](client/src/calculator-quotes.ts)讓同一批更新共用相同代號的請求。下一次更新會重新取得股價與匯率。 |
| 如何保留舊版帳號和持股？ | [SQLite 儲存層](server/src/main/java/io/github/aterayuccy/holdings/account/SqliteStore.java)將舊版單一組合轉為多組合結構。[HTTP 測試](server/tests/accounts.test.mjs)以暫存資料庫驗證舊密碼登入、組合讀寫和帳號間的資料隔離。 |

## 在本機執行

在專案根目錄執行 `docker compose up --build`，再開啟 [localhost:1010](http://localhost:1010)。

[開發、測試與部署](docs/development.md) · [安全性檢查](docs/security.md)
