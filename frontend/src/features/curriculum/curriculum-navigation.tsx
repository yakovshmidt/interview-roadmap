import { Link } from 'react-router';

import {
  arraysAndListsArticleSections,
  arraysAndListsExtraResources,
  arraysAndListsOutroSections,
} from '../../content/arrays-and-lists';
import { learningMaterials, upcomingTopics } from '../../content/algorithms';

type CurriculumNavigationProps = {
  readonly idPrefix: string;
  readonly onNavigate?: (targetId?: string) => void;
};

const foundationMaterials = learningMaterials.filter(({ id }) => id !== 'material-array-list');

export function CurriculumNavigation({ idPrefix, onNavigate }: CurriculumNavigationProps) {
  const foundationsTitleId = `${idPrefix}-curriculum-foundations-title`;
  const structuresTitleId = `${idPrefix}-curriculum-structures-title`;
  const pageTitleId = `${idPrefix}-on-this-page-title`;
  const navigateTo = (targetId: string) => {
    if (onNavigate !== undefined) {
      onNavigate(targetId);
      return;
    }

    window.requestAnimationFrame(() => {
      document.getElementById(targetId)?.focus();
    });
  };

  return (
    <nav className="curriculum-navigation" aria-label="Algorithms curriculum">
      <Link className="curriculum-back" to="/">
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

      <section className="on-this-page" aria-labelledby={pageTitleId}>
        <h2 id={pageTitleId}>On this page</h2>
        <ul>
          {arraysAndListsArticleSections.map(({ id, label }) => (
            <li key={id}>
              <a
                href={`#${id}`}
                onClick={() => {
                  navigateTo(id);
                }}
              >
                {label}
              </a>
            </li>
          ))}
          <li>
            <a
              href="#practice-title"
              onClick={() => {
                navigateTo('practice-title');
              }}
            >
              Practice
            </a>
          </li>
          <li>
            <a
              href="#knowledge-check-title"
              onClick={() => {
                navigateTo('knowledge-check-title');
              }}
            >
              Knowledge check
            </a>
          </li>
          {arraysAndListsOutroSections.map(({ id, label }) => (
            <li key={id}>
              <a
                href={`#${id}`}
                onClick={() => {
                  navigateTo(id);
                }}
              >
                {label}
              </a>
            </li>
          ))}
          {arraysAndListsExtraResources.length > 0 ? (
            <li>
              <a
                href="#resources-title"
                onClick={() => {
                  navigateTo('resources-title');
                }}
              >
                Extra materials
              </a>
            </li>
          ) : null}
        </ul>
      </section>
    </nav>
  );
}
