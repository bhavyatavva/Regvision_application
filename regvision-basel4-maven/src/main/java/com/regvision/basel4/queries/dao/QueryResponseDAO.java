package com.regvision.basel4.queries.dao;

import com.regvision.basel4.queries.entity.QueryResponse;

import java.sql.Connection;
import java.util.List;

public interface QueryResponseDAO {
    QueryResponse createForQuery(Connection conn, QueryResponse response);
    List<QueryResponse> findByQueryId(long queryId);
}
