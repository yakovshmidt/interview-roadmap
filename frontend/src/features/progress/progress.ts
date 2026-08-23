export function countCompleted(
  completedIds: ReadonlySet<string>,
  checkpointIds: readonly string[],
): number {
  return checkpointIds.reduce(
    (completedCount, checkpointId) => completedCount + (completedIds.has(checkpointId) ? 1 : 0),
    0,
  );
}

export function calculateProgressPercent(completedCount: number, totalCount: number): number {
  return totalCount === 0 ? 0 : Math.round((completedCount / totalCount) * 100);
}
