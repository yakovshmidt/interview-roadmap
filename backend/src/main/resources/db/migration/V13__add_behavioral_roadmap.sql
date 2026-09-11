insert into track (key, title, availability, position)
values ('behavioral', 'Behavioral', 'ACTIVE', 3);

with section_catalog (key, title, description, position) as (
  values
    ('behavioral-foundations', 'Foundations', 'Understand how behavioral interviews work, choose the right answer format, and prepare reusable stories.', 1),
    ('non-star-questions', 'Non-STAR', 'Prepare concise direct answers for motivation, background, self-awareness, and career-fit questions.', 2),
    ('star-questions', 'STAR', 'Prepare structured stories for experience-based questions about decisions, collaboration, challenges, and growth.', 3)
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
join track on track.key = 'behavioral';

with planned_topic (parent_key, key, title, description, position) as (
  values
    ('behavioral-foundations', 'behavioral-interview-fundamentals', 'Behavioral Interview Fundamentals', 'Understand what behavioral interviews assess and how to prepare for them.', 1),
    ('behavioral-foundations', 'what-star-means', 'What STAR Means', 'Learn the Situation, Task, Action, and Result structure for experience-based answers.', 2),
    ('behavioral-foundations', 'choosing-the-right-answer-format', 'Choosing the Right Answer Format', 'Recognize when a prompt needs a direct response and when it needs a structured story.', 3),
    ('behavioral-foundations', 'building-a-story-bank', 'Building a Story Bank', 'Prepare a small set of reusable experiences that demonstrate different professional behaviours.', 4),
    ('behavioral-foundations', 'structuring-a-star-answer', 'Structuring a STAR Answer', 'Turn one experience into a focused narrative with clear ownership, decisions, and outcomes.', 5),
    ('behavioral-foundations', 'delivery-timing-and-reflection', 'Delivery, Timing, and Reflection', 'Keep an answer concise, answer the exact question, and close with a relevant reflection.', 6),

    ('non-star-questions', 'tell-me-about-yourself', 'Tell Me About Yourself', 'Prepare a concise professional introduction that connects your experience to the conversation.', 1),
    ('non-star-questions', 'current-role-and-responsibilities', 'Your Current Role and Responsibilities', 'Explain your scope, ownership, collaborators, and current impact clearly.', 2),
    ('non-star-questions', 'why-this-company-and-role', 'Why This Company and Role?', 'Connect the opportunity to specific professional, personal, and role-related reasons.', 3),
    ('non-star-questions', 'why-leaving-current-job', 'Why Are You Leaving Your Current Job?', 'Explain your motivation for change positively and without criticizing your current employer.', 4),
    ('non-star-questions', 'career-goals-and-next-role', 'Career Goals and Your Desired Next Role', 'Describe the direction, responsibilities, and growth you want from your next step.', 5),
    ('non-star-questions', 'strengths', 'Strengths', 'Choose relevant strengths and support them with concise evidence.', 6),
    ('non-star-questions', 'weaknesses', 'Weaknesses', 'Discuss a genuine development area, its impact, and the actions you are taking.', 7),
    ('non-star-questions', 'what-makes-you-stand-out', 'What Makes You Stand Out?', 'Summarize the combination of experience and behaviours that differentiates you.', 8),
    ('non-star-questions', 'how-others-describe-you', 'How Your Manager and Colleagues Describe You', 'Explain the dependable patterns other people are likely to observe in your work.', 9),
    ('non-star-questions', 'ideal-workplace', 'Your Ideal Workplace', 'Describe the environment, pace, team, and culture in which you do your best work.', 10),
    ('non-star-questions', 'motivation', 'Motivation and What Keeps You Going', 'Explain the work, impact, and learning that sustain your motivation.', 11),
    ('non-star-questions', 'feedback-and-self-awareness', 'Feedback and Self-Awareness', 'Discuss feedback you received, what you learned, and how your behaviour changed.', 12),

    ('star-questions', 'achievement-you-are-proud-of', 'An Achievement You Are Proud Of', 'Choose an achievement that demonstrates meaningful ownership, difficulty, and impact.', 1),
    ('star-questions', 'favorite-or-impactful-project', 'Your Favorite or Most Impactful Project', 'Explain why a project mattered and what your contribution changed.', 2),
    ('star-questions', 'project-from-scratch-to-production', 'Taking a Project from Scratch to Production', 'Describe how you moved an initiative from ambiguity through delivery and operation.', 3),
    ('star-questions', 'leadership-and-influence', 'Leadership and Influence', 'Show how you created direction or helped others move forward with or without formal authority.', 4),
    ('star-questions', 'mentorship-and-developing-others', 'Mentorship and Developing Others', 'Show how you supported another person''s learning, independence, or growth.', 5),
    ('star-questions', 'building-trust', 'Building Trust', 'Describe how you established a dependable working relationship across people or teams.', 6),
    ('star-questions', 'conflict-resolution-and-escalation', 'Conflict Resolution and Escalation', 'Explain how you understood a conflict, attempted resolution, and escalated when necessary.', 7),
    ('star-questions', 'disagreement-and-stakeholder-pushback', 'Disagreement and Stakeholder Pushback', 'Show how you challenged a direction constructively and worked toward a decision.', 8),
    ('star-questions', 'difficult-manager-or-teammate', 'A Difficult Manager or Teammate', 'Describe how you adapted communication and protected a productive working relationship.', 9),
    ('star-questions', 'addressing-underperformance', 'Addressing Underperformance', 'Explain how you diagnosed a performance problem, supported improvement, and handled the outcome.', 10),
    ('star-questions', 'failure-and-recovery', 'Failure and Recovery', 'Own a meaningful failure, explain the recovery, and show what changed afterward.', 11),
    ('star-questions', 'missing-a-commitment', 'Missing a Commitment', 'Explain why a commitment was missed, how you communicated it, and how you prevented recurrence.', 12),
    ('star-questions', 'difficult-project-and-retrospective', 'A Difficult Project and What You Would Change', 'Describe a challenging project and the decisions you would improve with hindsight.', 13),
    ('star-questions', 'frustration-and-setbacks', 'Frustration and Setbacks', 'Show how you responded when an important plan did not work as expected.', 14),
    ('star-questions', 'ambiguity-and-unknown-situations', 'Ambiguity and Unknown Situations', 'Explain how you created a path forward when requirements or next steps were unclear.', 15),
    ('star-questions', 'troubleshooting-beyond-usual-approach', 'Troubleshooting Beyond Your Usual Approach', 'Describe how you changed your investigation when the normal method stopped producing answers.', 16),
    ('star-questions', 'prioritizing-competing-tasks', 'Prioritizing Competing Tasks', 'Show how you balanced multiple commitments and made trade-offs visible.', 17),
    ('star-questions', 'calculated-risk-under-time-pressure', 'Calculated Risk Under Time Pressure', 'Explain how you evaluated and managed risk when speed was critical.', 18),
    ('star-questions', 'challenging-the-status-quo', 'Challenging the Status Quo', 'Describe how you improved an established process or assumption and gained support.', 19),
    ('star-questions', 'creativity-and-innovation', 'Creativity and Innovation', 'Show how you developed and delivered a useful idea that was difficult to implement.', 20),
    ('star-questions', 'decision-making', 'Decision Making', 'Explain the evidence, trade-offs, collaboration, and ownership behind an important decision.', 21),
    ('star-questions', 'handling-stress', 'Handling Stress', 'Describe how you maintained judgment, communication, and delivery in a stressful situation.', 22),
    ('star-questions', 'ethical-ambiguity', 'Ethical Ambiguity', 'Explain how you identified competing responsibilities and chose a principled course of action.', 23)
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
join track on track.key = 'behavioral'
join topic parent on parent.track_id = track.id and parent.key = planned.parent_key;
