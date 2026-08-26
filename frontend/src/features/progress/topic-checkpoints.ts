import type { TopicContentPreview } from '../content/topic-content-preview';

export const arraysAndListsArticleId = 'material-array-list';

export type TopicCheckpointSets = {
  readonly all: readonly string[];
  readonly required: readonly string[];
  readonly optional: readonly string[];
};

export function getTopicCheckpointSets(content: TopicContentPreview): TopicCheckpointSets {
  const problemIds = content.problems.map((problem) => problem.id);
  const requiredProblemIds = content.problems
    .filter((problem) => problem.requirement === 'REQUIRED')
    .map((problem) => problem.id);
  const optionalProblemIds = content.problems
    .filter((problem) => problem.requirement === 'OPTIONAL')
    .map((problem) => problem.id);
  const quizIds = (content.quiz?.questions ?? []).map((question) => question.id);
  const manualResources = content.resources.filter(
    (resource) => resource.completionPolicy === 'MANUAL',
  );
  const requiredResourceIds = manualResources
    .filter((resource) => resource.requirement === 'REQUIRED')
    .map((resource) => resource.id);
  const optionalResourceIds = manualResources
    .filter((resource) => resource.requirement === 'OPTIONAL')
    .map((resource) => resource.id);

  return {
    all: [
      arraysAndListsArticleId,
      ...problemIds,
      ...quizIds,
      ...manualResources.map(({ id }) => id),
    ],
    required: [arraysAndListsArticleId, ...requiredProblemIds, ...quizIds, ...requiredResourceIds],
    optional: [...optionalProblemIds, ...optionalResourceIds],
  };
}
