package com.softstar.jaspercard.repository;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Where Liferay serves a document from. */
final class LiferayDocument {

    private LiferayDocument() {
    }

    /** From a row with dlfileentry's groupId, folderId, title and uuid_. */
    static String path(ResultSet rs) throws SQLException {
        return "/documents/" + rs.getLong("groupId") + "/" + rs.getLong("folderId")
                + "/" + rs.getString("title") + "/" + rs.getString("uuid_");
    }
}
