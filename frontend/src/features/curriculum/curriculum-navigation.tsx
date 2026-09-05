import { Link } from 'react-router';

import { learningMaterials, upcomingTopics } from '../../content/algorithms';

type CurriculumNavigationProps = {
  readonly idPrefix: string;
};

const foundationMaterials = learningMaterials.filter(({ id }) => id !== 'material-array-list');

export function CurriculumNavigation({ idPrefix }: CurriculumNavigationProps) {
  const foundationsTitleId = `${idPrefix}-curriculum-foundations-title`;
  const structuresTitleId = `${idPrefix}-curriculum-structures-title`;

  return (
    <nav className="curriculum-navigation" aria-label="Algorithms curriculum">
      <Link className="curriculum-back" to="/roadmap">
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
        <h2 id={structuresTitleId}>Core data structures</h2>
        <ul>
          <li className="curriculum-item is-current">
            <span className="curriculum-node" aria-hidden="true" />
            <span aria-current="page">Arrays &amp; Lists</span>
          </li>
          {upcomingTopics.slice(0, 6).map((topic) => (
            <li className="curriculum-item is-upcoming" key={topic}>
              <span className="curriculum-node" aria-hidden="true" />
              <span>{topic}</span>
            </li>
          ))}
        </ul>
      </section>
    </nav>
  );
}
