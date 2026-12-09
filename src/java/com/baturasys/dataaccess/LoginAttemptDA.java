package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.sql.Timestamp;

/** Reads and writes the login_attempts table (failed-login lockout). */
public final class LoginAttemptDA {

    private LoginAttemptDA() { }

    public static Row find(String identifier, String role) {
        return Db.one("SELECT id, fail_count, locked_until FROM login_attempts WHERE identifier=? AND role=?", identifier, role);
    }

    public static void insertFirstFailure(String identifier, String role) {
        Db.exec("INSERT INTO login_attempts (identifier, role, fail_count) VALUES (?,?,1)", identifier, role);
    }

    public static void updateFailures(int id, int failCount, Timestamp lockedUntil) {
        Db.exec("UPDATE login_attempts SET fail_count=?, locked_until=?, updated_at=CURRENT_TIMESTAMP WHERE id=?",
                failCount, lockedUntil, id);
    }

    public static void delete(String identifier, String role) {
        Db.exec("DELETE FROM login_attempts WHERE identifier=? AND role=?", identifier, role);
    }
}
