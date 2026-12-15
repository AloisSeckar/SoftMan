# AgentCreed Suggestions

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This file is used to collect Agentic AI suggestions about agent instructions discovered during development (ambiguities, discrepancies, contradictions, duplications, inefficiencies or possible improvements in `AGENTS.md`, `SECURITY.md`, skills, other instruction files and AgentCreed-managed text in any file). Tasks for the project codebase or documentation fixes out of the current task scope belong in `BACKLOG.md`.

Each item is tagged `[local]` (the user can fix it in their own instructions) or `[agentcreed]` (it must be fixed in the AgentCreed repository). The tagging rules are in `AGENTS.md`.

This file holds pending suggestions only, as a numbered list. Resolved items are deleted, never marked as done. When resolved items are deleted, the remaining items are renumbered.

<!-- ↑↑↑ agentcreed ↑↑↑ -->

1. [agentcreed] `creed-dev` "Tests" rules (add tests for every behavior change, never delete tests, list tests in summary) and the `creed-scan`/`creed-explain` references to test runs conflict with projects that deliberately have no tests. Project override was added in `AGENTS.md` (`## Tests`) by user decision on 2026-12-15. Report to AgentCreed repository.
   Temporary local override (project-specific part of `AGENTS.md`, already applied by user request):
   `<!-- TEMPORARY OVERRIDE of AgentCreed: re-assess after the next agentcreed update and remove if fixed upstream -->`
   `The project has no test suite. Do not write, add, update, delete, skip or run tests, and do not check test results. This overrides the AgentCreed creed-dev Tests rules. Verify changes with a build or compile only.`
