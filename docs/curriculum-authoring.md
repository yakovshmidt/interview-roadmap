# Curriculum authoring guide

This guide is for manually maintaining the reviewed Algorithms curriculum before an
administrator content UI exists. The checked-in curriculum resources are the source of
truth for article text and learner-facing metadata.

The version-free layout below implements the current resource model accepted by ADR 0007.

## File layout

Each topic lives under:

```text
backend/src/main/resources/curriculum/<track-key>/<topic-key>/
  material.yaml
  article.md
  quiz.yaml        # optional
  outro.md         # optional
```

The track order lives in:

```text
backend/src/main/resources/curriculum/<track-key>/track.yaml
```

For Algorithms, the PostgreSQL catalogue history and manifest checksums live in forward migrations
under:

```text
backend/src/main/resources/db/migration/
```

## Promote a planned topic

The complete Algorithms outline is already present in PostgreSQL. Unwritten lessons such as
`binary-search` are `COMING_SOON` material rows without resource fields. To publish one:

1. Keep the existing stable topic key and parent from the catalogue.
2. Create `<topic-key>/article.md` and `material.yaml` using the template below.
3. Add the material to `track.yaml` at its global reader position. Set `availability: ACTIVE` when
   an entry would otherwise differ from the manifest's default active state.
4. Add a new forward Flyway migration that updates the existing topic row: set `resource_path`,
   `resource_sha256`, and `availability = 'ACTIVE'`. Do not insert a duplicate row and do not edit
   V11 after it has been applied.
5. Add a `readingOnlyMaterial(...)` entry in `frontend/src/content/algorithms.ts`, set its section
   and next-topic metadata, and update the previous active topic's `next` link.
6. Run the verification commands and visually confirm that the disabled `Coming soon` item became
   a readable checklist item.

## Add an unplanned topic

1. Choose stable lowercase kebab-case keys, for example `binary-search`.
2. Create `<topic-key>/article.md` and write the reviewed lesson.
3. Create `material.yaml` using the minimal template below.
4. Add the topic to `track.yaml` at its intended global reader position.
5. Add the matching topic row and SHA-256 checksum in a new forward Flyway migration. If the article
   is not ready, insert a `COMING_SOON` material without resource fields and leave it out of
   `track.yaml` until promotion.
6. To make the topic available in the current frontend reader, add a `readingOnlyMaterial(...)`
   entry in `frontend/src/content/algorithms.ts`. Set its section and next-topic metadata, then
   update the previous active topic's `next` link.

Database topics use `kind = MATERIAL` and may reference a parent section. A section uses
`kind = SECTION`, has no resource path or checksum, and exists only to organize child sections or
materials. Positions are unique among siblings; keep the visible hierarchy to three levels or fewer
unless a deeper structure is genuinely easier to navigate.
7. Run the verification commands before opening a PR.

Minimal `material.yaml`:

```yaml
schemaVersion: 1
id: material-binary-search
key: binary-search
title: Binary Search
summary: Find a value in a sorted search space by repeatedly discarding half of it.
articlePath: article.md
items: []
resources: []
```

`id` and `key` are stable identifiers. Do not rename them because a future persisted
progress model will use them to connect learner state to curriculum content. Every ID in a
topic bundle must be unique: the material ID, each problem, each resource, the quiz ID, and
every quiz-question ID share one namespace.

## Add practice problems

Add ordered entries under `items`. Use `REQUIRED` for work needed to complete the topic,
`RECOMMENDED` for worthwhile but non-essential work, and `OPTIONAL` for stretch practice.
The current reader groups problems by `Easy`, `Medium`, and `Hard`.

```yaml
items:
  - id: problem-binary-search
    type: PROBLEM
    position: 1
    requirement: REQUIRED
    sourceGroup: Easy
    provider: LEETCODE
    title: "704. Binary Search"
    url: https://leetcode.com/problems/binary-search/
    note: Optional author note shown below the problem.
```

Problem IDs must be unique across the complete topic bundle. Positions are positive integers
and determine learner order. Required work determines the completion percentage; recommended
work can be checked but does not currently change the required or optional totals.

## Add extra materials

Use `resources` for an external link that should appear as a separate learner checklist
item. Do not duplicate the same list in the Markdown article.

```yaml
resources:
  - id: resource-binary-search-pattern
    type: LINK
    position: 1
    requirement: OPTIONAL
    completionPolicy: MANUAL
    title: Binary Search Pattern
    url: https://example.com/binary-search
```

Use `REQUIRED` only when reading the link is necessary to finish the topic. Use `RECOMMENDED`
for a useful but non-essential reference, or `OPTIONAL` for stretch reading. Recommended work
can be checked but does not currently change the required or optional totals. For every normal
link, use `MANUAL` completion.

## Add a quiz

Create `quiz.yaml`, then add `quizPath: quiz.yaml` to `material.yaml`.

```yaml
schemaVersion: 1
id: quiz-binary-search
title: Binary Search knowledge check
completionPolicy: MANUAL_REVIEW
questions:
  - id: quiz-binary-search-complexity
    type: REVEAL
    prompt: What is the time complexity of binary search on a sorted array?
    answer: O(log N)
```

Quiz question IDs must be unique across the complete topic bundle. The current MVP uses
reveal-answer questions and marks them manually; it does not store attempts or scores.

## Change existing content

Update the current topic files in place. When `material.yaml` changes, add a new forward migration
that updates its SHA-256 value and deploy the resource change with that metadata change. The update
is visible to every learner with the track. Git history provides review and rollback. Never modify
an applied Flyway migration; disposable local volumes may be rebuilt, but shared environments still
depend on immutable migration history.

## Update the manifest checksum

Run this from the repository root on macOS:

```bash
shasum -a 256 backend/src/main/resources/curriculum/algorithms/<topic-key>/material.yaml
```

Put the 64-character digest in a new forward migration that creates or updates the topic. The
curriculum tests verify that each active catalogue resource checksum matches its manifest.

## Verify locally

```bash
cd backend
./gradlew spotlessCheck check bootJar
```

Then run the full app from the repository root:

```bash
docker compose up --build --wait
```

Open the topic in the browser, confirm article headings, problem order, resource checkboxes,
quiz behavior, and topic progress. Stop the stack when finished:

```bash
docker compose down
```

## Content review checklist

- [ ] Title, summary, and article are clear and technically correct.
- [ ] External URLs resolve and point to the intended resource.
- [ ] IDs are stable and unique across the entire topic bundle; positions are consecutive and
      intentional.
- [ ] Required, recommended, and optional work match the desired completion definition.
- [ ] Problems, resources, and quiz content are not duplicated in article Markdown.
- [ ] The manifest checksum and its forward migration were updated together.
- [ ] A promoted planned topic updates the existing row from `COMING_SOON` to `ACTIVE` rather than
      inserting a duplicate.
- [ ] Backend checks and browser review passed before the PR is opened.
