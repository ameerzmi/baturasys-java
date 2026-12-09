package com.baturasys.dataaccess;

import com.baturasys.util.Row;

/** SDD_CLASS_303 — reads the managers table. */
public final class ManagerDA {

    private ManagerDA() { }

    /** Manager whose manager ID or email matches, or null. */
    public static Row findByIdOrEmail(String id) {
        return Db.one("SELECT * FROM managers WHERE manager_id=? OR email=?", id, id);
    }

    public static int countAll() {
        return Db.scalarInt("SELECT COUNT(*) FROM managers");
    }
}
