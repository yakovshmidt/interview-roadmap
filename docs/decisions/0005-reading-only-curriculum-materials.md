# ADR 0005: Allow reading-only curriculum materials

## Status

Accepted.

## Context

The reviewed foundation article *How to Solve LeetCode Problems Effectively* is an explanatory
reading without authored practice problems, external resources, a separate wrapping-up block, or
a quiz. Creating any of those only to satisfy a resource schema would invent learner content.

## Decision

A material always has an article, title, summary, stable key, and immutable version. Its problems
and resources are ordered lists that may be empty. A quiz and a separate outro are optional.

The local preview response represents an absent quiz or outro as `null`. A reader must omit the
corresponding section rather than manufacture a control or content. Existing materials with a quiz
and outro keep their current representation.

## Consequences

This does not alter release assignment, authorization, quiz scoring, or server-side progress.
When a reading-only article is placed in a later release, that release can still define its own
completion policy. This decision only permits faithful storage and review of author-provided
material.
