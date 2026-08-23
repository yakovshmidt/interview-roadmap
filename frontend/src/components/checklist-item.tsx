type ChecklistItemProps = {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly checked: boolean;
  readonly onCheckedChange: (id: string, checked: boolean) => void;
};

export function ChecklistItem({
  id,
  title,
  description,
  checked,
  onCheckedChange,
}: ChecklistItemProps) {
  return (
    <li className={checked ? 'checklist-item is-complete' : 'checklist-item'}>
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
        <span>
          <span className="item-title">{title}</span>
          <span className="item-description">{description}</span>
        </span>
      </label>
    </li>
  );
}
