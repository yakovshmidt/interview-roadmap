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

async function fetchTopicContentPreview(
  trackKey: string,
  topicKey: string,
): Promise<TopicContentPreview> {
  const response = await fetch(`/api/v1/preview/tracks/${trackKey}/topics/${topicKey}`);

  if (!response.ok) {
    throw new Error(`Content request failed with ${String(response.status)}`);
  }

  return (await response.json()) as TopicContentPreview;
}

export function useTopicContentPreview(trackKey: string, topicKey: string) {
  return useQuery({
    queryKey: ['preview-content', trackKey, topicKey],
    queryFn: () => fetchTopicContentPreview(trackKey, topicKey),
  });
}

export function useArraysAndListsContent() {
  return useTopicContentPreview('algorithms', 'arrays-and-lists');
}
