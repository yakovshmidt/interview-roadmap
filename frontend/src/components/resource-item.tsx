import type { Requirement } from '../features/content/topic-content-preview';

type ResourceItemProps = {
  readonly resource: {
    readonly id: string;
    readonly title: string;
    readonly url: string;
    readonly requirement: Requirement;
  };
  readonly checked: boolean;
  readonly onCheckedChange: (id: string, checked: boolean) => void;
};

export function ResourceItem({ resource, checked, onCheckedChange }: ResourceItemProps) {
  const requirementLabel =
    resource.requirement === 'REQUIRED'
      ? 'Required'
      : resource.requirement === 'RECOMMENDED'
        ? 'Recommended'
        : 'Optional';

  return (
    <li className={checked ? 'practice-item is-complete' : 'practice-item'}>
      <label className="practice-control" htmlFor={resource.id}>
        <input
          id={resource.id}
          type="checkbox"
          checked={checked}
          aria-label={resource.title}
          onChange={(event) => {
            onCheckedChange(resource.id, event.target.checked);
          }}
        />
        <span className="practice-copy">
          <span className="practice-title">{resource.title}</span>
          <span className="difficulty">{requirementLabel}</span>
        </span>
      </label>
      <a
        href={resource.url}
        target="_blank"
        rel="noreferrer"
        aria-label={`Open ${resource.title} (opens in a new tab)`}
      >
        Open resource <span aria-hidden="true">↗</span>
      </a>
    </li>
  );
}
