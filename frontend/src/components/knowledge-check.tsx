import type { KnowledgeCheck as KnowledgeCheckContent } from '../content/arrays-and-lists';

type KnowledgeCheckProps = {
  readonly item: KnowledgeCheckContent;
  readonly checked: boolean;
  readonly onCheckedChange: (id: string, checked: boolean) => void;
};

export function KnowledgeCheck({ item, checked, onCheckedChange }: KnowledgeCheckProps) {
  const questionId = `${item.id}-question`;

  return (
    <article
      className={checked ? 'knowledge-check is-complete' : 'knowledge-check'}
      aria-labelledby={questionId}
    >
      <p className="knowledge-question" id={questionId}>
        {item.question}
      </p>
      <details aria-labelledby={questionId}>
        <summary aria-label={`Show answer for: ${item.question}`}>Show answer</summary>
        <p className="knowledge-answer">{item.answer}</p>
      </details>
      <label className="review-control" htmlFor={item.id}>
        <input
          id={item.id}
          type="checkbox"
          checked={checked}
          aria-label={`Mark reviewed: ${item.question}`}
          onChange={(event) => {
            onCheckedChange(item.id, event.target.checked);
          }}
        />
        Reviewed
      </label>
    </article>
  );
}
