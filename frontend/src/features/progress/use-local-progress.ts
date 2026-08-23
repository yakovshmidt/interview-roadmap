import { useCallback, useEffect, useMemo, useState } from 'react';

const STORAGE_KEY = 'interview-roadmap.prototype-0.completed';

function loadCompletedIds(validIds: ReadonlySet<string>): ReadonlySet<string> {
  try {
    const storedValue = window.localStorage.getItem(STORAGE_KEY);

    if (storedValue === null) {
      return new Set();
    }

    const parsedValue: unknown = JSON.parse(storedValue);

    if (!Array.isArray(parsedValue)) {
      return new Set();
    }

    return new Set(
      parsedValue.filter(
        (candidate): candidate is string =>
          typeof candidate === 'string' && validIds.has(candidate),
      ),
    );
  } catch {
    return new Set();
  }
}

export function useLocalProgress(validIds: readonly string[]) {
  const validIdSet = useMemo(() => new Set(validIds), [validIds]);
  const [completedIds, setCompletedIds] = useState<ReadonlySet<string>>(() =>
    loadCompletedIds(validIdSet),
  );

  useEffect(() => {
    try {
      const orderedCompletedIds = validIds.filter((id) => completedIds.has(id));
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(orderedCompletedIds));
    } catch {
      // The checklist still works for the current session when storage is unavailable.
    }
  }, [completedIds, validIds]);

  const setCompleted = useCallback((id: string, completed: boolean) => {
    setCompletedIds((currentIds) => {
      const nextIds = new Set(currentIds);

      if (completed) {
        nextIds.add(id);
      } else {
        nextIds.delete(id);
      }

      return nextIds;
    });
  }, []);

  const clearCompleted = useCallback((idsToClear: readonly string[]) => {
    setCompletedIds((currentIds) => {
      const nextIds = new Set(currentIds);

      for (const id of idsToClear) {
        nextIds.delete(id);
      }

      return nextIds;
    });
  }, []);

  return {
    completedIds,
    setCompleted,
    clearCompleted,
  };
}
