---
name: shape-product-slice
description: Shape an Interview Roadmap product idea into the smallest reviewable feature slice with explicit actors, states, acceptance criteria, non-goals, dependencies, and open decisions. Use for new features, changed learner or admin behavior, ambiguous requirements, prioritization, or before implementation planning; do not use to write code or perform a code review.
---

# Shape Product Slice

## Workflow

1. Read `AGENTS.md` and the relevant product, content, and implementation documents.
2. Identify the actor, current state, trigger, desired outcome, and observable success.
3. Enumerate happy, empty, loading, error, denied, and repeated-action states that matter.
4. Separate committed scope, explicit non-goals, dependencies, and decisions that require the user.
5. Choose the smallest end-to-end slice that produces reviewable behavior. Split work that mixes independent reasons or cannot be reviewed confidently.
6. Define acceptance criteria before handing work to engineering.

## Required output

Return a Product Slice Contract containing:

- goal and user value;
- actor and starting state;
- numbered acceptance criteria written as observable behavior;
- UI, API, data, content, and access impact;
- non-goals;
- dependencies and risks;
- open decisions for the user;
- recommended next role and PR boundary.

Do not invent pricing, subscription policy, learner entitlements, publication rules, or educational content. Flag those choices for the user.
