# ADR 0005: Allow reading-only curriculum materials

## Status

Accepted for optional topic sections. Version and release consequences are superseded by
[ADR 0007](0007-simplify-track-topic-access.md).

## Context

The reviewed foundation article *How to Solve LeetCode Problems Effectively* is an explanatory
reading without authored practice problems, external resources, a separate wrapping-up block, or
a quiz. Creating any of those only to satisfy a resource schema would invent learner content.

## Decision

A topic material always has an article, title, summary, and stable key. Its problems and resources
are ordered lists that may be empty. A quiz and a separate outro are optional.

The local preview response represents an absent quiz or outro as `null`. A reader must omit the
corresponding section rather than manufacture a control or content. Existing materials with a quiz
and outro keep their current representation.

## Consequences

This does not alter authorization, quiz scoring, or prototype progress. It only permits faithful
storage and review of author-provided material.
