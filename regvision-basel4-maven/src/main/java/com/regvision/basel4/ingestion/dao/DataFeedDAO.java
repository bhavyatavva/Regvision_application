package com.regvision.basel4.ingestion.dao;

import com.regvision.basel4.ingestion.entity.DataFeed;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DataFeedDAO {

    DataFeed create(DataFeed dataFeed);

    Optional<DataFeed> findById(long feedId);

    Optional<DataFeed> findByCode(String feedCode);

    List<DataFeed> findAll();

    List<DataFeed> findBySourceId(long sourceId);

    List<DataFeed> findByStatus(DataFeed.Status status);

    List<DataFeed> findByFilters(
        Long sourceId,
        DataFeed.FeedFormat feedFormat,
        DataFeed.FeedFrequency frequency,
        DataFeed.Status status
    );

    boolean update(DataFeed dataFeed);

    boolean updateStatus(long feedId, DataFeed.Status status);

    boolean deleteById(long feedId);

    boolean existsByCode(String feedCode);

    Map<String, Long> countByStatus();

    Map<String, Long> countByFormat();
}
