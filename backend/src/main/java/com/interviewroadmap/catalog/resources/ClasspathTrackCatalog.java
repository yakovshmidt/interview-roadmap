package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.core.type.TypeReference;
import com.interviewroadmap.catalog.application.Topic;
import com.interviewroadmap.catalog.application.Track;
import com.interviewroadmap.catalog.application.TrackCatalog;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.Index;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.MaterialReference;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.TrackFile;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.TrackReference;
import com.interviewroadmap.catalog.resources.validator.CurriculumResourceValidator;
import java.util.Comparator;
import java.util.List;

public final class ClasspathTrackCatalog implements TrackCatalog {

  private static final String CURRICULUM_ROOT = "curriculum/";

  private final ClasspathCurriculumReader reader;
  private final CurriculumResourceValidator validator;

  ClasspathTrackCatalog(ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    this.reader = reader;
    this.validator = validator;
  }

  @Override
  public List<Track> listTracks() {
    Index index = reader.readYaml(CURRICULUM_ROOT + "index.yaml", new TypeReference<>() {});
    validator.validate(index);

    List<ReferencedTrack> tracks = index.tracks().stream().map(this::readTrack).toList();
    validator.validateTrackSlugs(tracks.stream().map(ReferencedTrack::track).toList());
    return tracks.stream().map(this::toTrack).toList();
  }

  private ReferencedTrack readTrack(TrackReference reference) {
    validator.validate(reference);
    TrackFile track = reader.readYaml(CURRICULUM_ROOT + reference.path(), new TypeReference<>() {});
    validator.validate(reference, track);
    return new ReferencedTrack(reference, track);
  }

  private Track toTrack(ReferencedTrack referencedTrack) {
    String trackDirectory = directoryOf(referencedTrack.reference().path());
    List<Topic> topics =
        validator.validatedMaterials(referencedTrack.track()).stream()
            .sorted(Comparator.comparingInt(MaterialReference::position))
            .map(reference -> readTopic(trackDirectory, reference))
            .toList();

    return new Track(referencedTrack.track().slug(), referencedTrack.track().title(), topics);
  }

  private Topic readTopic(String trackDirectory, MaterialReference reference) {
    validator.validate(reference);
    MaterialFile material =
        reader.readYaml(
            CURRICULUM_ROOT + trackDirectory + "/" + reference.path(), new TypeReference<>() {});
    validator.validate(reference, material);
    return new Topic(material.slug(), material.title(), material.summary(), reference.position());
  }

  private String directoryOf(String path) {
    return path.substring(0, path.lastIndexOf('/'));
  }

  private record ReferencedTrack(TrackReference reference, TrackFile track) {}
}
