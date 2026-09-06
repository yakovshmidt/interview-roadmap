import { useEffect } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';

export type Requirement = 'REQUIRED' | 'RECOMMENDED' | 'OPTIONAL';

export type TopicContentPreview = {
  readonly article: {
    readonly checkpointKey: string;
    readonly title: string;
    readonly summary: string;
    readonly markdown: string;
  };
  readonly problems: readonly {
    readonly id: string;
    readonly position: number;
    readonly requirement: Requirement;
    readonly sourceGroup: 'Easy' | 'Medium' | 'Hard';
    readonly provider: string;
    readonly title: string;
    readonly url: string;
    readonly note: string | null;
  }[];
  readonly quiz: {
    readonly id: string;
    readonly title: string;
    readonly completionPolicy: string;
    readonly questions: readonly {
      readonly id: string;
      readonly type: string;
      readonly prompt: string;
      readonly answer: string;
    }[];
  } | null;
  readonly outroMarkdown: string | null;
  readonly resources: readonly {
    readonly id: string;
    readonly position: number;
    readonly requirement: Requirement;
    readonly completionPolicy: string;
    readonly title: string;
    readonly url: string;
  }[];
};

export type TopicContentAccess =
  { readonly kind: 'preview' } | { readonly kind: 'learner'; readonly userId: string };

export class TopicContentApiError extends Error {
  constructor(readonly status: number) {
    super(`Content request failed with ${String(status)}`);
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}

function isRequirement(value: unknown): value is Requirement {
  return value === 'REQUIRED' || value === 'RECOMMENDED' || value === 'OPTIONAL';
}

function isArticle(value: unknown): value is TopicContentPreview['article'] {
  return (
    isRecord(value) &&
    typeof value.checkpointKey === 'string' &&
    typeof value.title === 'string' &&
    typeof value.summary === 'string' &&
    typeof value.markdown === 'string'
  );
}

function isProblem(value: unknown): value is TopicContentPreview['problems'][number] {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.position === 'number' &&
    isRequirement(value.requirement) &&
    (value.sourceGroup === 'Easy' ||
      value.sourceGroup === 'Medium' ||
      value.sourceGroup === 'Hard') &&
    typeof value.provider === 'string' &&
    typeof value.title === 'string' &&
    typeof value.url === 'string' &&
    (typeof value.note === 'string' || value.note === null)
  );
}

function isQuiz(value: unknown): value is NonNullable<TopicContentPreview['quiz']> {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.title === 'string' &&
    typeof value.completionPolicy === 'string' &&
    Array.isArray(value.questions) &&
    value.questions.every(
      (question) =>
        isRecord(question) &&
        typeof question.id === 'string' &&
        typeof question.type === 'string' &&
        typeof question.prompt === 'string' &&
        typeof question.answer === 'string',
    )
  );
}

function isResource(value: unknown): value is TopicContentPreview['resources'][number] {
  return (
    isRecord(value) &&
    typeof value.id === 'string' &&
    typeof value.position === 'number' &&
    isRequirement(value.requirement) &&
    typeof value.completionPolicy === 'string' &&
    typeof value.title === 'string' &&
    typeof value.url === 'string'
  );
}

function parseTopicContent(value: unknown): TopicContentPreview {
  if (
    !isRecord(value) ||
    !isArticle(value.article) ||
    !Array.isArray(value.problems) ||
    !value.problems.every(isProblem) ||
    !(value.quiz === null || isQuiz(value.quiz)) ||
    !(value.outroMarkdown === null || typeof value.outroMarkdown === 'string') ||
    !Array.isArray(value.resources) ||
    !value.resources.every(isResource)
  ) {
    throw new Error('Content response does not match the topic contract');
  }
  return {
    article: value.article,
    problems: value.problems,
    quiz: value.quiz,
    outroMarkdown: value.outroMarkdown,
    resources: value.resources,
  };
}

async function fetchTopicContentPreview(
  trackKey: string,
  topicKey: string,
): Promise<TopicContentPreview> {
  const response = await fetch(`/api/v1/preview/tracks/${trackKey}/topics/${topicKey}`);

  if (!response.ok) {
    throw new Error(`Content request failed with ${String(response.status)}`);
  }

  return parseTopicContent(await response.json());
}

async function fetchLearnerTopicContent(
  trackKey: string,
  topicKey: string,
): Promise<TopicContentPreview> {
  const response = await fetch(`/api/v1/learn/tracks/${trackKey}/topics/${topicKey}`, {
    credentials: 'same-origin',
  });

  if (!response.ok) {
    throw new TopicContentApiError(response.status);
  }

  return parseTopicContent(await response.json());
}

export function useTopicContentPreview(trackKey: string, topicKey: string) {
  return useQuery({
    queryKey: ['preview-content', trackKey, topicKey],
    queryFn: () => fetchTopicContentPreview(trackKey, topicKey),
  });
}

export function useTopicContent(access: TopicContentAccess, trackKey: string, topicKey: string) {
  const queryClient = useQueryClient();
  const query = useQuery({
    queryKey:
      access.kind === 'learner'
        ? ['learner-content', access.userId, trackKey, topicKey]
        : ['preview-content', trackKey, topicKey],
    queryFn: () =>
      access.kind === 'learner'
        ? fetchLearnerTopicContent(trackKey, topicKey)
        : fetchTopicContentPreview(trackKey, topicKey),
  });

  useEffect(() => {
    if (
      access.kind === 'learner' &&
      query.error instanceof TopicContentApiError &&
      (query.error.status === 401 || query.error.status === 403)
    ) {
      void queryClient.invalidateQueries({ queryKey: ['session'], exact: true });
    }
  }, [access.kind, query.error, queryClient]);

  return query;
}

export function useArraysAndListsContent() {
  return useTopicContentPreview('algorithms', 'arrays-and-lists');
}
