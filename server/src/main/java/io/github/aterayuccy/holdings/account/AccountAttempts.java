package io.github.aterayuccy.holdings.account;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

@Component
class AccountAttempts {
    private final SqliteStore store;

    AccountAttempts(SqliteStore store) {
        this.store = store;
    }

    void limit(String scope, String address, int maximum) {
        reserve(bucket(scope, address), maximum, 600);
    }

    // All clients share an account's short window. Reserve before verification
    // so simultaneous requests cannot all pass a separate read-only check.
    void reservePasswordCheck(long accountId) {
        reserve(bucket("password", Long.toString(accountId)), 10, 60);
    }

    void clearPasswordChecks(long accountId) {
        store.write(db -> {
            try (var clear = db.prepareStatement("DELETE FROM attempts WHERE bucket = ?")) {
                clear.setString(1, bucket("password", Long.toString(accountId)));
                return clear.executeUpdate();
            }
        });
    }

    private void reserve(String bucket, int maximum, int windowSeconds) {
        long now = Instant.now().getEpochSecond();
        int count = store.write(db -> {
            try (var expired = db.prepareStatement("DELETE FROM attempts WHERE expires <= ?")) {
                expired.setLong(1, now);
                expired.executeUpdate();
            }
            try (var bump = db.prepareStatement("""
                    INSERT INTO attempts(bucket, attempts, expires) VALUES (?, 1, ?)
                    ON CONFLICT(bucket) DO UPDATE SET attempts = attempts + 1 RETURNING attempts
                    """)) {
                bump.setString(1, bucket);
                bump.setLong(2, now + windowSeconds);
                try (var row = bump.executeQuery()) {
                    row.next();
                    return row.getInt(1);
                }
            }
        });
        if (count > maximum) throw new ApiFailure(429, "rate_limited");
    }

    private static String bucket(String scope, String address) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((scope + ":" + address).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
