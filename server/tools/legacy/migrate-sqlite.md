# Historical SQLite to MongoDB migration

The main application uses SQLite. This archived experiment exports data to MongoDB. The current application has no MongoDB backend. For normal setup and SQLite backups, see [development and deployment](../../../docs/development.md).

To run the offline SQLite tests from the repository root, leave `MONGODB_TEST_URI` unset and run `python3 -B -m unittest discover -s server/tools/legacy -p "test_migrate_sqlite.py"`. This skips the optional MongoDB integration test.

## Migration procedure

The importer reads both legacy and current Holdings SQLite formats. It preserves usernames, password hashes, account and portfolio IDs, optional names, timestamps and draft contents. It also preserves each user's original single-portfolio slot and the SQLite sequence values, including IDs issued to records that were later deleted.

1. Prepare a dedicated empty database on a MongoDB replica set. Set `MONGODB_URI` in your private environment to a connection string that includes the database name. Give the migration user `readWrite` on this database. In a Python 3 virtual environment, install the driver with `python3 -m pip install "pymongo>=4.10,<5"`.
2. Stop writes to the SQLite-backed site and use SQLite's backup facility to take a consistent copy of `accounts.sqlite`. Check `SHAREBALANCE_DATA_DIR` for the source directory. Older deployments used `~/.sharebalance-data`. Keep this backup outside the repository and web root. Keep normal application writes paused through verification.
3. From the repository root, use the same backup and destination for all three commands.

   ```sh
   python3 server/tools/legacy/migrate_sqlite.py /private/path/accounts.sqlite
   python3 server/tools/legacy/migrate_sqlite.py /private/path/accounts.sqlite --apply
   python3 server/tools/legacy/migrate_sqlite.py /private/path/accounts.sqlite --verify
   ```

   The first command checks the source offline and prints counts. Apply checks existing destination documents, inserts missing documents and verifies the complete result. Verify runs that comparison without writing. A conflicting document stops the import.
4. If interrupted, rerun apply using the same backup and database. Retain the source backup. Validate the imported documents in isolation before resuming writes to the SQLite application.
