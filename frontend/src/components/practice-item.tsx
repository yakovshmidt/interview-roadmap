import type { TopicContentPreview } from '../features/content/topic-content-preview';

type PracticeProblem = TopicContentPreview['problems'][number];

type PracticeItemProps = {
  readonly problem: PracticeProblem;
  readonly checked: boolean;
  readonly onCheckedChange: (id: string, checked: boolean) => void;
};

export function PracticeItem({ problem, checked, onCheckedChange }: PracticeItemProps) {
  const requirementLabel =
    problem.requirement === 'REQUIRED'
      ? ''
      : ` · ${problem.requirement === 'RECOMMENDED' ? 'Recommended' : 'Optional'}`;

  return (
    <li className={checked ? 'practice-item is-complete' : 'practice-item'}>
      <label className="practice-control" htmlFor={problem.id}>
        <input
          id={problem.id}
          type="checkbox"
          checked={checked}
          aria-label={problem.title}
          onChange={(event) => {
            onCheckedChange(problem.id, event.target.checked);
          }}
        />
        <span className="practice-copy">
          <span className="practice-title">{problem.title}</span>
          <span className="difficulty">
            {problem.sourceGroup}
            {requirementLabel}
          </span>
          {problem.note === null ? null : <span className="practice-note">{problem.note}</span>}
        </span>
      </label>
      <a
        href={problem.url}
        target="_blank"
        rel="noreferrer"
        aria-label={`Open ${problem.title} on LeetCode (opens in a new tab)`}
      >
        Open problem <span aria-hidden="true">↗</span>
      </a>
    </li>
  );
}
