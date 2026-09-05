import { Link } from 'react-router';

type ChecklistItemProps = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly path?: string;
  readonly checked: boolean;
  readonly onCheckedChange: (id: string, checked: boolean) => void;
};

export function ChecklistItem({
  id,
  title,
  description,
  path,
  checked,
  onCheckedChange,
}: ChecklistItemProps) {
  return (
    <li className={checked ? 'checklist-item is-complete' : 'checklist-item'}>
      {path === undefined ? (
        <label className="checklist-control" htmlFor={id}>
          <input
            id={id}
            type="checkbox"
            checked={checked}
            aria-label={title}
            onChange={(event) => {
              onCheckedChange(id, event.target.checked);
            }}
          />
          <span className="checklist-copy">
            <span className="item-title">{title}</span>
            <span className="item-description">{description}</span>
          </span>
        </label>
      ) : (
        <div className="checklist-control material-control">
          <label className="checkpoint-toggle" htmlFor={id}>
            <input
              id={id}
              type="checkbox"
              checked={checked}
              aria-label={title}
              onChange={(event) => {
                onCheckedChange(id, event.target.checked);
              }}
            />
          </label>
          <Link className="checklist-copy material-link" to={path}>
            <span className="visually-hidden">
              {checked ? 'Topic completed. ' : 'Topic not completed. '}
            </span>
            <span className="item-title">{title}</span>
            <span className="item-description">{description}</span>
            {checked ? <span className="material-completion-status">Completed</span> : null}
            <span className="material-link-action">
              {checked ? 'Review topic' : 'Open topic'} <span aria-hidden="true">→</span>
            </span>
          </Link>
        </div>
      )}
    </li>
  );
}
