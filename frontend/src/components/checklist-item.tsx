import { useEffect, useRef } from 'react';
import { Link } from 'react-router';

type ChecklistItemProps = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly path?: string;
  readonly checked: boolean;
  readonly disabled?: boolean;
  readonly errorMessage?: string | undefined;
  readonly statusMessage?: string | undefined;
  readonly onErrorRetry?: (() => void) | undefined;
  readonly onCheckedChange: (id: string, checked: boolean) => void;
};

export function ChecklistItem({
  id,
  title,
  description,
  path,
  checked,
  disabled = false,
  errorMessage,
  statusMessage,
  onErrorRetry,
  onCheckedChange,
}: ChecklistItemProps) {
  const checkboxRef = useRef<HTMLInputElement>(null);
  const focusCheckboxAfterRetry = useRef(false);

  useEffect(() => {
    if (focusCheckboxAfterRetry.current && !disabled && errorMessage === undefined) {
      focusCheckboxAfterRetry.current = false;
      checkboxRef.current?.focus();
    }
  }, [disabled, errorMessage]);

  return (
    <li className={checked ? 'checklist-item is-complete' : 'checklist-item'}>
      {path === undefined ? (
        <label className="checklist-control" htmlFor={id}>
          <input
            id={id}
            ref={checkboxRef}
            type="checkbox"
            checked={checked}
            disabled={disabled}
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
              ref={checkboxRef}
              type="checkbox"
              checked={checked}
              disabled={disabled}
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
      {statusMessage === undefined ? null : (
        <p className="material-progress-status" role="status">
          {statusMessage}
        </p>
      )}
      {errorMessage === undefined ? null : (
        <div className="material-progress-error" role="alert">
          <span>{errorMessage}</span>
          {onErrorRetry === undefined ? null : (
            <button
              type="button"
              aria-label={`Try loading ${title} progress again`}
              onClick={() => {
                focusCheckboxAfterRetry.current = true;
                onErrorRetry();
              }}
            >
              Try again
            </button>
          )}
        </div>
      )}
    </li>
  );
}
