package com.interviewroadmap.catalog.repository.classpath;

import com.fasterxml.jackson.core.type.TypeReference;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.Index;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialReference;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.TrackFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.TrackReference;
import com.interviewroadmap.catalog.model.entity.Topic;
import com.interviewroadmap.catalog.model.entity.TopicKind;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.repository.TrackRepository;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import java.util.Comparator;
import java.util.List;

public final class ClasspathTrackRepository implements TrackRepository {

  private static final String CURRICULUM_ROOT = "curriculum/";

  private final ClasspathCurriculumReader reader;
  private final CurriculumResourceValidator validator;

  ClasspathTrackRepository(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    this.reader = reader;
    this.validator = validator;
  }

  @Override
  public List<Track> listTracks() {
    Index index = reader.readYaml(CURRICULUM_ROOT + "index.yaml", new TypeReference<>() {});
    validator.validate(index);

    List<ReferencedTrack> tracks = index.tracks().stream().map(this::readTrack).toList();
    validator.validateTrackKeys(tracks.stream().map(ReferencedTrack::track).toList());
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
            .filter(reference -> reference.availability() != TrackAvailability.ARCHIVED)
            .sorted(Comparator.comparingInt(MaterialReference::position))
            .map(reference -> readTopic(trackDirectory, reference))
            .toList();

    return new Track(referencedTrack.track().key(), referencedTrack.track().title(), topics);
  }

  private Topic readTopic(String trackDirectory, MaterialReference reference) {
    validator.validate(reference);
    MaterialFile material =
        reader.readYaml(
            CURRICULUM_ROOT + trackDirectory + "/" + reference.path(), new TypeReference<>() {});
    validator.validate(reference, material);
    return new Topic(
        material.key(),
        material.title(),
        material.summary(),
        reference.position(),
        TopicKind.MATERIAL,
        reference.availability() == null ? TrackAvailability.ACTIVE : reference.availability(),
        List.of());
  }

  private String directoryOf(String path) {
    return path.substring(0, path.lastIndexOf('/'));
  }

  private record ReferencedTrack(TrackReference reference, TrackFile track) {}
}
