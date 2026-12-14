# Holdings

[Live app](https://holdings.alwaysdata.net/) · [GitHub repository](https://github.com/aterayuccy/Holdings)

Calculate how many shares to buy or sell to reach your desired allocation. Add stocks, enter the shares you hold and give each stock a desired weight. Weights must add up to 100%. Choose Deposit or Withdraw and enter a positive amount. Use zero to rebalance existing holdings. The charts below the table compare each holding’s share of the total value before and after rebalancing.

Choose TWD or USD to value the portfolio. Each row shows the stock price in its quoted currency and the exchange rate into the selected currency. Select the circular arrows beside Currency to refresh prices and exchange rates together. Trade estimates allow fractional shares and exclude fees and taxes.

Guests can use the full calculator. Sign in to save multiple portfolios, including unfinished drafts, and load them on another device. Each portfolio can mix stocks and ETFs across supported markets and stores its own holdings, desired weights, currency and cash flow.

On the calculator, use the pencil to name or rename a portfolio and the disk to save it. Later saves update the same portfolio. Unnamed portfolios use the local date and time of their last save. Select the circled **+** below a saved portfolio to start another one. Select **×** and confirm to delete the current portfolio and return to a blank one.

Open **Portfolio management** at `/portfolio` from the avatar menu. Select a portfolio to open it in the calculator at `/` and refresh its quotes. Use the pencil on any row to rename that portfolio or **×** to delete it after confirmation. You can also delete unnamed portfolios.

The sign-in form creates an account for a new username and verifies the password for a returning user. New passwords must have at least 10 characters, including at least one English letter and one digit. Symbols are optional. Account management supports changing the username or password and deleting the account with its saved portfolios.

The calculator and portfolio list link to a bilingual [user guide](https://holdings.alwaysdata.net/guide). The Angular interface defaults to English and light mode. The top-right menu offers Traditional Chinese and a dark theme. These preferences are saved in the browser.

## Java backend

Java 21 and Spring Boot serve Angular, quotes and saved accounts on the same origin. The account API reads the same private `accounts.sqlite` file as the PHP release. Password hashes, portfolio IDs, optional names and mixed-market holdings remain compatible. Use `/api/account` for account and portfolio operations and `/api/quote` for market data. Browser sessions expire when the backend changes or restarts.

## Local development

For a new installation, run `docker compose up --build`, then open [Holdings on localhost](http://localhost:1010). Compose creates a development database in the `sqlite-data` volume on the first run.

If you used Compose before renaming the folder, keep the previous project name to reuse the same SQLite volume. For the old default, run `docker compose -p sharebalance up --build`. If you chose a custom project name, continue using it.

On Windows with Java 21 and Node.js 22.13+ or 24, run the following from the project root:

```powershell
$env:SHAREBALANCE_DATA_DIR = Join-Path $PWD '.runtime/local-sqlite'
$env:SHAREBALANCE_ALLOW_CREATE = 'true'
./server/start.ps1
```

For the Angular development server, run `npm ci` and `npm run dev` in `client`. Open [localhost:5173](http://localhost:5173). The dev server forwards API requests to port 1010.

## Build and verify

```powershell
npm --prefix client ci
npm --prefix client test
./alwaysdata/build.ps1
node --test server/tests/accounts.test.mjs
```

The build creates `server/target/demo-0.0.1-SNAPSHOT.jar` with Angular bundled inside. The HTTP suite launches the JAR on loopback using disposable SQLite files. It covers old passwords, multiple saved portfolios, the legacy single-portfolio format, and refusal to create an empty production database.

## Deploy Java on the existing alwaysdata site

1. Stage the tested JAR in a separate private release directory. Record the currently deployed JAR and the site's `SHAREBALANCE_DATA_DIR`. Use `/home/<account>/.sharebalance-data` with the current alwaysdata account name. After an account rename, verify the JAR path and the location of the existing `accounts.sqlite` file before restarting.
2. Use `python3 alwaysdata/backup_sqlite.py /path/to/accounts.sqlite /private/backup/directory` to create and verify a consistent backup. Rehearse on a separate copy of that file named `accounts.sqlite`. Check Java readiness and the saved account and portfolio counts before cutover.
3. Briefly stop site writes, take the final backup and keep it private. Change the original site's type to **User Program**. Set `JAVA_VERSION=21`, `SHAREBALANCE_DATA_DIR` to the existing private directory, `SHAREBALANCE_ALLOW_CREATE=false` and `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`. Launch the staged JAR using the host's assigned port:

   ```sh
   java -Xms24m -Xmx96m -Xss512k -XX:+UseSerialGC -XX:ActiveProcessorCount=1 -jar /path/to/holdings.jar --server.address=:: --server.port=$PORT
   ```

4. Check `/api/ready` for HTTP 200, sign in again and verify an existing portfolio, plus a save/reload on a test account. For rollback, select the previous Java release and keep the same SQLite file so writes made since deployment are retained. Use a backup for recovery only after reconciling any subsequent writes. [alwaysdata Java guide](https://help.alwaysdata.com/en/docs/web-hosting/languages/java/configuration/)

The separately maintained MongoDB implementation is available on the [Java/MongoDB branch](https://github.com/aterayuccy/Holdings/tree/codex/java-mongodb).
