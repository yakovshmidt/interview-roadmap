package com.interviewroadmap.catalog.repository.postgres;

import static com.interviewroadmap.jooq.Tables.LEARNING_MODULE;
import static com.interviewroadmap.jooq.Tables.LEARNING_MODULE_REVISION;
import static com.interviewroadmap.jooq.Tables.LEARNING_TRACK;

import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import java.util.Optional;
import org.jooq.DSLContext;

public final class JooqTopicContentVersionRepository implements TopicContentVersionRepository {

  private final DSLContext database;

  public JooqTopicContentVersionRepository(DSLContext database) {
    this.database = database;
  }

  @Override
  public Optional<TopicContentVersion> findVersion(
      String trackSlug, String topicSlug, int versionNumber) {
    return database
        .select(
            LEARNING_TRACK.SLUG,
            LEARNING_MODULE.SLUG,
            LEARNING_MODULE_REVISION.REVISION_NUMBER,
            LEARNING_MODULE_REVISION.RESOURCE_PATH,
            LEARNING_MODULE_REVISION.RESOURCE_SHA256)
        .from(LEARNING_MODULE_REVISION)
        .join(LEARNING_MODULE)
        .on(LEARNING_MODULE.ID.eq(LEARNING_MODULE_REVISION.MODULE_ID))
        .join(LEARNING_TRACK)
        .on(LEARNING_TRACK.ID.eq(LEARNING_MODULE.TRACK_ID))
        .where(LEARNING_TRACK.SLUG.eq(trackSlug))
        .and(LEARNING_MODULE.SLUG.eq(topicSlug))
        .and(LEARNING_MODULE_REVISION.REVISION_NUMBER.eq(versionNumber))
        .fetchOptional(
            record ->
                new TopicContentVersion(
                    record.value1(),
                    record.value2(),
                    record.value3(),
                    record.value4(),
                    record.value5()));
  }
}
