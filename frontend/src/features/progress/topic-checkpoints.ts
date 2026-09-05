import type { TopicContentPreview } from '../content/topic-content-preview';

export const arraysAndListsArticleId = 'material-array-list';

export type TopicCheckpointSets = {
  readonly all: readonly string[];
  readonly required: readonly string[];
  readonly optional: readonly string[];
};

export function getTopicCheckpointSets(
  content: TopicContentPreview,
  articleId: string,
  toItemCheckpointId: (itemId: string) => string = (itemId) => itemId,
): TopicCheckpointSets {
  const problemIds = content.problems.map((problem) => toItemCheckpointId(problem.id));
  const requiredProblemIds = content.problems
    .filter((problem) => problem.requirement === 'REQUIRED')
    .map((problem) => toItemCheckpointId(problem.id));
  const optionalProblemIds = content.problems
    .filter((problem) => problem.requirement === 'OPTIONAL')
    .map((problem) => toItemCheckpointId(problem.id));
  const quizIds = (content.quiz?.questions ?? []).map((question) =>
    toItemCheckpointId(question.id),
  );
  const manualResources = content.resources.filter(
    (resource) => resource.completionPolicy === 'MANUAL',
  );
  const requiredResourceIds = manualResources
    .filter((resource) => resource.requirement === 'REQUIRED')
    .map((resource) => toItemCheckpointId(resource.id));
  const optionalResourceIds = manualResources
    .filter((resource) => resource.requirement === 'OPTIONAL')
    .map((resource) => toItemCheckpointId(resource.id));

  return {
    all: [
      articleId,
      ...problemIds,
      ...quizIds,
      ...manualResources.map(({ id }) => toItemCheckpointId(id)),
    ],
    required: [articleId, ...requiredProblemIds, ...quizIds, ...requiredResourceIds],
    optional: [...optionalProblemIds, ...optionalResourceIds],
  };
}

export function getScopedTopicCheckpointId(articleId: string, itemId: string): string {
  return `${articleId}:${itemId}`;
}

export function getTopicCompletionCheckpointId(articleId: string): string {
  return `${articleId}:complete`;
}

export function getManualTopicCompletionCheckpointId(articleId: string): string {
  return `${getTopicCompletionCheckpointId(articleId)}:manual`;
}
