import { useQuery } from '@tanstack/react-query';

export type Requirement = 'REQUIRED' | 'RECOMMENDED' | 'OPTIONAL';

export type TopicContentPreview = {
  readonly article: {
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

const topicContentPreviewPath =
  '/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/1';

async function fetchTopicContentPreview(): Promise<TopicContentPreview> {
  const response = await fetch(topicContentPreviewPath);

  if (!response.ok) {
    throw new Error(`Content request failed with ${String(response.status)}`);
  }

  return (await response.json()) as TopicContentPreview;
}

export function useArraysAndListsContent() {
  return useQuery({
    queryKey: ['preview-content', 'algorithms', 'arrays-and-lists', 1],
    queryFn: fetchTopicContentPreview,
  });
}
