insert into track (key, title, availability, position)
values ('cv', 'CV', 'ACTIVE', 4);

insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  'cv-foundations',
  'CV Foundations',
  'Build a clear, focused CV that communicates relevant experience and professional impact.',
  'ACTIVE',
  1,
  'SECTION',
  null,
  null
from track
where track.key = 'cv';

with planned_topic (key, title, description, position) as (
  values
    ('cv-fundamentals', 'CV Fundamentals', 'Understand what a CV needs to communicate and how recruiters usually review it.', 1),
    ('cv-structure-and-hierarchy', 'Structure and Information Hierarchy', 'Organize contact details, experience, education, and skills so the most relevant information is easy to find.', 2),
    ('professional-summary', 'Writing a Professional Summary', 'Create a concise introduction that reflects your experience, specialization, and target role.', 3),
    ('experience-and-impact', 'Turning Experience into Impact', 'Write clear experience bullets that connect ownership, action, scale, and measurable outcomes.', 4),
    ('skills-and-keywords', 'Skills, Keywords, and Readability', 'Present relevant skills naturally while keeping the CV readable for people and applicant tracking systems.', 5),
    ('tailoring-for-a-role', 'Tailoring Your CV for a Role', 'Prioritize the experience and language most relevant to a specific opportunity without misrepresenting your background.', 6),
    ('final-review', 'Final Review and Common Mistakes', 'Check clarity, consistency, evidence, formatting, and common issues before sharing your CV.', 7)
)
insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  parent.id,
  planned.key,
  planned.title,
  planned.description,
  'COMING_SOON',
  planned.position,
  'MATERIAL',
  null,
  null
from planned_topic planned
join track on track.key = 'cv'
join topic parent on parent.track_id = track.id and parent.key = 'cv-foundations';
