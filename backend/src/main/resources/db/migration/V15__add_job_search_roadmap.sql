insert into track (key, title, availability, position)
values ('job-search', 'Job Search', 'ACTIVE', 5);

with section_catalog (key, title, description, position) as (
  values
    ('define-your-target', 'Define Your Target', 'Choose the role, level, and companies that fit your next professional step.', 1),
    ('prioritize-companies', 'Prioritize Companies', 'Research and order companies so early interviews prepare you for the opportunities that matter most.', 2),
    ('application-strategy', 'Application Strategy', 'Choose effective application channels and keep a clear record of every opportunity.', 3),
    ('hiring-process', 'The Hiring Process', 'Understand the stages a candidate may encounter from CV review to team matching.', 4),
    ('interview-types', 'Interview Types', 'Recognize the purpose and expectations of common technical and professional interviews.', 5),
    ('running-your-pipeline', 'Running Your Interview Pipeline', 'Coordinate active processes, schedules, notes, and follow-ups without losing focus.', 6),
    ('offers', 'Offers', 'Evaluate, compare, and negotiate opportunities after the interview process.', 7)
)
insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  section.key,
  section.title,
  section.description,
  'ACTIVE',
  section.position,
  'SECTION',
  null,
  null
from section_catalog section
join track on track.key = 'job-search';

with planned_topic (parent_key, key, title, description, position) as (
  values
    ('define-your-target', 'define-your-desired-role', 'Define Your Desired Role', 'Describe the responsibilities, scope, and environment you want from your next role.', 1),
    ('define-your-target', 'choose-your-target-level', 'Choose Your Target Level', 'Understand how scope, autonomy, and leadership expectations change across engineering levels.', 2),
    ('define-your-target', 'build-a-company-list', 'Build a Company List', 'Create a focused list of companies that match your goals, constraints, and interests.', 3),

    ('prioritize-companies', 'research-companies', 'Research Companies', 'Compare products, engineering work, culture, location, stability, and growth opportunities.', 1),
    ('prioritize-companies', 'divide-companies-into-tiers', 'Divide Companies into Tiers', 'Group opportunities by priority so the interview order supports preparation and decision-making.', 2),
    ('prioritize-companies', 'choose-practice-and-priority-companies', 'Choose Practice and Priority Companies', 'Schedule lower-priority processes before the interviews where you most want to perform well.', 3),

    ('application-strategy', 'direct-applications', 'Direct Applications', 'Apply through company career pages with accurate and role-relevant information.', 1),
    ('application-strategy', 'referrals', 'Referrals', 'Request useful referrals respectfully and give the referrer enough context to help.', 2),
    ('application-strategy', 'working-with-recruiters', 'Working with Recruiters', 'Communicate your target, constraints, and timeline clearly with internal and external recruiters.', 3),
    ('application-strategy', 'networking-and-outreach', 'Networking and Outreach', 'Start concise professional conversations without sending generic or transactional messages.', 4),
    ('application-strategy', 'application-tracking', 'Application Tracking', 'Track contacts, stages, dates, next actions, and outcomes in one reliable place.', 5),

    ('hiring-process', 'cv-screening', 'CV Screening', 'Understand how a CV is evaluated before the first conversation.', 1),
    ('hiring-process', 'recruiter-screening', 'Recruiter Screening', 'Prepare for an initial conversation about experience, motivation, logistics, and expectations.', 2),
    ('hiring-process', 'online-assessment', 'Online Assessment', 'Understand timed coding tests and other assessments used before live interviews.', 3),
    ('hiring-process', 'technical-screening', 'Technical Screening', 'Prepare for the first live technical evaluation and its common formats.', 4),
    ('hiring-process', 'onsite-or-virtual-loop', 'On-site or Virtual Loop', 'Plan for a coordinated set of interviews covering several independent signals.', 5),
    ('hiring-process', 'hiring-committee', 'Hiring Committee', 'Understand how interview evidence may be reviewed outside the interviewing panel.', 6),
    ('hiring-process', 'team-matching', 'Team Matching', 'Evaluate potential teams and communicate where your experience and interests fit best.', 7),

    ('interview-types', 'coding-interview', 'Coding Interview', 'Demonstrate problem solving, communication, implementation, and verification.', 1),
    ('interview-types', 'system-design-interview', 'System Design Interview', 'Work through requirements, architecture, trade-offs, scale, and reliability.', 2),
    ('interview-types', 'behavioral-interview', 'Behavioral Interview', 'Explain professional decisions and evidence through direct answers and structured stories.', 3),
    ('interview-types', 'project-deep-dive', 'Project Deep Dive', 'Discuss one project with enough technical and organizational depth to show your ownership.', 4),
    ('interview-types', 'role-specific-interview', 'Role-specific Interview', 'Recognize domain, product, case, or practical exercises that depend on the target role.', 5),

    ('running-your-pipeline', 'schedule-companies-strategically', 'Schedule Companies Strategically', 'Order interviews around preparation, recovery time, deadlines, and priority.', 1),
    ('running-your-pipeline', 'keep-processes-active', 'Keep Several Processes Active', 'Maintain reasonable momentum across opportunities without overloading your calendar.', 2),
    ('running-your-pipeline', 'record-questions-and-feedback', 'Record Questions and Feedback', 'Capture useful details immediately after each conversation and turn them into preparation actions.', 3),
    ('running-your-pipeline', 'rejections-and-follow-ups', 'Rejections and Follow-ups', 'Respond professionally, request useful feedback when appropriate, and decide the next action.', 4),

    ('offers', 'evaluate-an-offer', 'Evaluate an Offer', 'Review role scope, team, growth, compensation, location, and risk as one decision.', 1),
    ('offers', 'compare-opportunities', 'Compare Opportunities', 'Use consistent criteria to compare offers and active processes.', 2),
    ('offers', 'negotiation', 'Negotiation', 'Prepare evidence, priorities, and alternatives before discussing an offer.', 3)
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
join track on track.key = 'job-search'
join topic parent on parent.track_id = track.id and parent.key = planned.parent_key;
