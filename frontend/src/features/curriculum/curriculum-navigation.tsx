import { Link } from 'react-router';

import { learningMaterials } from '../../content/algorithms';

type CurriculumNavigationProps = {
  readonly idPrefix: string;
};

const foundationMaterials = learningMaterials.filter(({ id }) => id !== 'material-array-list');

const arraysStringsAndHashingTopics = [
  { title: 'Arrays & Lists', availability: 'ACTIVE' },
  { title: 'Map', availability: 'ACTIVE' },
  { title: 'Strings', availability: 'COMING_SOON' },
  { title: 'Two Pointers', availability: 'COMING_SOON' },
  { title: 'Sliding Window', availability: 'COMING_SOON' },
  { title: 'Prefix Sums', availability: 'COMING_SOON' },
  { title: 'Binary Search', availability: 'COMING_SOON' },
] as const;

export function CurriculumNavigation({ idPrefix }: CurriculumNavigationProps) {
  const foundationsTitleId = `${idPrefix}-curriculum-foundations-title`;
  const structuresTitleId = `${idPrefix}-curriculum-structures-title`;

  return (
    <nav className="curriculum-navigation" aria-label="Algorithms curriculum">
      <Link className="curriculum-back" to="/roadmap/algorithms">
        <span aria-hidden="true">←</span> Algorithms roadmap
      </Link>

      <section aria-labelledby={foundationsTitleId}>
        <h2 id={foundationsTitleId}>Start here</h2>
        <ul>
          {foundationMaterials.map(({ id, title }) => (
            <li className="curriculum-item" key={id}>
              <span className="curriculum-node" aria-hidden="true" />
              <span>{title}</span>
            </li>
          ))}
        </ul>
      </section>

      <section aria-labelledby={structuresTitleId}>
        <h2 id={structuresTitleId}>Arrays, Strings and Hashing</h2>
        <ul>
          {arraysStringsAndHashingTopics.map((topic) => (
            <li
              className={`curriculum-item${
                topic.title === 'Arrays & Lists'
                  ? ' is-current'
                  : topic.availability === 'COMING_SOON'
                    ? ' is-upcoming'
                    : ''
              }`}
              key={topic.title}
            >
              <span className="curriculum-node" aria-hidden="true" />
              <span aria-current={topic.title === 'Arrays & Lists' ? 'page' : undefined}>
                {topic.title}
                {topic.availability === 'COMING_SOON' ? ' — Coming soon' : ''}
              </span>
            </li>
          ))}
        </ul>
      </section>
    </nav>
  );
}
