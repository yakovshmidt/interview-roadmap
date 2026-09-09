import { useEffect } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { AuthApiError, fetchCsrfToken } from '../auth/auth-session';
import type { TopicContentAccess } from '../content/topic-content-preview';
import { useLocalProgress } from './use-local-progress';

type TopicProgress = {
  readonly completedCheckpointKeys: readonly string[];
  readonly requiredCheckpointKeys: readonly string[];
};

type CheckpointChange = { readonly checkpointKey: string; readonly completed: boolean };

class TopicProgressApiError extends Error {
  constructor(
    readonly status: number,
    action: string,
  ) {
    super(`${action} failed with ${String(status)}`);
  }
}

function isStringArray(value: unknown): value is readonly string[] {
  return Array.isArray(value) && value.every((item) => typeof item === 'string');
}

function parseTopicProgress(value: unknown): TopicProgress {
  if (typeof value !== 'object' || value === null) {
    throw new Error('Progress response does not match the topic contract');
  }
  const progress = value as Record<string, unknown>;
  if (
    !isStringArray(progress.completedCheckpointKeys) ||
    !isStringArray(progress.requiredCheckpointKeys)
  ) {
    throw new Error('Progress response does not match the topic contract');
  }
  return {
    completedCheckpointKeys: progress.completedCheckpointKeys,
    requiredCheckpointKeys: progress.requiredCheckpointKeys,
  };
}

async function fetchProgress(trackKey: string, topicKey: string): Promise<TopicProgress> {
  const response = await fetch(progressPath(trackKey, topicKey), { credentials: 'same-origin' });
  if (!response.ok) {
    throw new TopicProgressApiError(response.status, 'Progress request');
  }
  return parseTopicProgress(await response.json());
}

async function mutateProgress(path: string, method: 'PUT' | 'DELETE'): Promise<void> {
  const csrf = await fetchCsrfToken();
  const response = await fetch(path, {
    method,
    credentials: 'same-origin',
    headers: { [csrf.headerName]: csrf.token },
  });
  if (!response.ok) {
    throw new TopicProgressApiError(response.status, 'Progress update');
  }
}

function progressPath(trackKey: string, topicKey: string): string {
  return `/api/v1/learn/tracks/${encodeURIComponent(trackKey)}/topics/${encodeURIComponent(topicKey)}/progress`;
}

export function useTopicProgress(access: TopicContentAccess, trackKey: string, topicKey: string) {
  const localProgress = useLocalProgress();
  const queryClient = useQueryClient();
  const queryKey = [
    'topic-progress',
    access.kind === 'learner' ? access.userId : 'preview',
    trackKey,
    topicKey,
  ] as const;
  const remote = access.kind === 'learner';
  const invalidateProgress = () => {
    void queryClient.invalidateQueries({ queryKey });
    if (access.kind === 'learner') {
      void queryClient.invalidateQueries({
        queryKey: ['progress-summary', access.userId],
        exact: true,
      });
    }
  };
  const progressQuery = useQuery({
    queryKey,
    queryFn: () => fetchProgress(trackKey, topicKey),
    enabled: remote,
    staleTime: 30_000,
  });

  const checkpointMutation = useMutation({
    mutationFn: ({ checkpointKey, completed }: CheckpointChange) =>
      mutateProgress(
        `${progressPath(trackKey, topicKey)}/checkpoints/${encodeURIComponent(checkpointKey)}`,
        completed ? 'PUT' : 'DELETE',
      ),
    onMutate: async ({ checkpointKey, completed }) => {
      await queryClient.cancelQueries({ queryKey });
      const previous = queryClient.getQueryData<TopicProgress>(queryKey);
      if (previous !== undefined) {
        const completedKeys = new Set(previous.completedCheckpointKeys);
        if (completed) completedKeys.add(checkpointKey);
        else completedKeys.delete(checkpointKey);
        queryClient.setQueryData<TopicProgress>(queryKey, {
          ...previous,
          completedCheckpointKeys: [...completedKeys],
        });
      }
      return previous;
    },
    onError: (_error, _change, previous) => {
      if (previous !== undefined) queryClient.setQueryData(queryKey, previous);
    },
    onSettled: invalidateProgress,
    scope: { id: `topic-progress-${trackKey}-${topicKey}` },
  });

  const topicMutation = useMutation({
    mutationFn: (completed: boolean) =>
      mutateProgress(
        `${progressPath(trackKey, topicKey)}/completion`,
        completed ? 'PUT' : 'DELETE',
      ),
    onMutate: async (completed) => {
      await queryClient.cancelQueries({ queryKey });
      const previous = queryClient.getQueryData<TopicProgress>(queryKey);
      if (previous !== undefined) {
        const completedKeys = new Set(previous.completedCheckpointKeys);
        for (const key of previous.requiredCheckpointKeys) {
          if (completed) completedKeys.add(key);
          else completedKeys.delete(key);
        }
        queryClient.setQueryData<TopicProgress>(queryKey, {
          ...previous,
          completedCheckpointKeys: [...completedKeys],
        });
      }
      return previous;
    },
    onError: (_error, _completed, previous) => {
      if (previous !== undefined) queryClient.setQueryData(queryKey, previous);
    },
    onSettled: invalidateProgress,
    scope: { id: `topic-progress-${trackKey}-${topicKey}` },
  });

  const clearMutation = useMutation({
    mutationFn: async (checkpointKeys: readonly string[]) => {
      const csrf = await fetchCsrfToken();
      const results = await Promise.allSettled(
        checkpointKeys.map(async (checkpointKey) => {
          const response = await fetch(
            `${progressPath(trackKey, topicKey)}/checkpoints/${encodeURIComponent(checkpointKey)}`,
            {
              method: 'DELETE',
              credentials: 'same-origin',
              headers: { [csrf.headerName]: csrf.token },
            },
          );
          if (!response.ok) {
            throw new TopicProgressApiError(response.status, 'Progress reset');
          }
        }),
      );
      const failed = results.find((result) => result.status === 'rejected');
      if (failed?.status === 'rejected') throw failed.reason;
    },
    onMutate: async (checkpointKeys) => {
      await queryClient.cancelQueries({ queryKey });
      const previous = queryClient.getQueryData<TopicProgress>(queryKey);
      if (previous !== undefined) {
        const cleared = new Set(checkpointKeys);
        queryClient.setQueryData<TopicProgress>(queryKey, {
          ...previous,
          completedCheckpointKeys: previous.completedCheckpointKeys.filter(
            (key) => !cleared.has(key),
          ),
        });
      }
      return previous;
    },
    onError: (_error, _keys, previous) => {
      if (previous !== undefined) queryClient.setQueryData(queryKey, previous);
    },
    onSettled: invalidateProgress,
    scope: { id: `topic-progress-${trackKey}-${topicKey}` },
  });

  const authorizationFailed = [
    progressQuery.error,
    checkpointMutation.error,
    topicMutation.error,
    clearMutation.error,
  ].some(
    (error) =>
      (error instanceof TopicProgressApiError || error instanceof AuthApiError) &&
      (error.status === 401 || error.status === 403),
  );

  useEffect(() => {
    if (authorizationFailed) {
      void queryClient.invalidateQueries({ queryKey: ['session'], exact: true });
    }
  }, [authorizationFailed, queryClient]);

  const remoteProgress = progressQuery.data;
  return {
    completedIds: remote
      ? new Set(remoteProgress?.completedCheckpointKeys ?? [])
      : localProgress.completedIds,
    requiredIds: remoteProgress?.requiredCheckpointKeys ?? [],
    isPending: remote && progressQuery.isPending,
    isLoadError: remote && progressQuery.isError,
    hasSaveError:
      remote && (checkpointMutation.isError || topicMutation.isError || clearMutation.isError),
    isError:
      remote &&
      (progressQuery.isError ||
        checkpointMutation.isError ||
        topicMutation.isError ||
        clearMutation.isError),
    setCompleted: (checkpointKey: string, completed: boolean) => {
      if (remote) checkpointMutation.mutate({ checkpointKey, completed });
      else localProgress.setCompleted(checkpointKey, completed);
    },
    setTopicCompleted: (completed: boolean) => {
      if (remote) topicMutation.mutate(completed);
    },
    clearCompleted: (checkpointKeys: readonly string[]) => {
      if (remote) clearMutation.mutate(checkpointKeys);
      else localProgress.clearCompleted(checkpointKeys);
    },
    retry: () => {
      if (remote) void progressQuery.refetch();
    },
  };
}
