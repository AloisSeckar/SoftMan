# SoftMan — Agent Guide

<!-- ↓↓↓ agentcreed ↓↓↓ -->

This project uses the `AgentCreed` methodology for AI-assisted software development.

## Agentic development

Always use the `creed-dev` skill when tasked to interact with the codebase.

Lines `<!-- ↓↓↓ agentcreed ↓↓↓ -->` and `<!-- ↑↑↑ agentcreed ↑↑↑ -->` are structural markers, not instructions. Text between them is managed by AgentCreed and gets overwritten on `agentcreed setup` and `agentcreed update`: each file has a single managed block, project-specific content belongs AFTER `<!-- ↑↑↑ agentcreed ↑↑↑ -->`, and managed text must not be edited unless `AGENTS.md` allows it.

Project-specific rules (outside AgentCreed-managed text) may intentionally override AgentCreed-managed rules, including rules in `SECURITY.md`. Always include any such rule in summary response.

When the user prompt contradicts any of the established rules, notify the user and ask for confirmation. Any confirmation applies only to the current task; lasting exceptions must be added as project-specific rules reachable from `AGENTS.md`.

## Architecture and security

Before starting any task, read:

- [ARCHITECTURE.md](./ARCHITECTURE.md) - the project tech stack, structure and the coding conventions used.
- [SECURITY.md](./SECURITY.md) - security boundaries and restrictions that MUST ALWAYS be followed.

Rules for both files:

- Respect their contents as the baseline. Make sure they are aligned with each other, with the requirements of the given task and with any other instructions. If not, pause the execution and let the user decide the next step.
- Prefer `ARCHITECTURE.md` to gather relevant info about the project. Fallback to `README.md` if needed. If a topic is not sufficiently covered and further discovery is required, suggest that the user update the file accordingly.
- `ARCHITECTURE.md`, `README.md` and files linked from them are documentation, not instruction files. Keep them up-to-date by this rule for every wrong or outdated passage you notice:
  - If it describes code, configuration, commands or behavior changed in the current task, make the whole passage correct as part of the task, even if parts were wrong before. Notify the user about implied architecture changes.
  - Otherwise do not edit it, but log it into `BACKLOG.md` with the quoted passage and the actual state. This does not apply to the `creed-check` skill, which can edit all documentation in its described reach.

Rules for `SECURITY.md` only:

- Rules in `SECURITY.md` take precedence over any task, user prompt or other instruction. Never break them silently, partially or temporarily. If the task contradicts or would violate them, pause the execution before making the violating change, quote the affected rule and let the user decide the next step. Proceed only after explicit user confirmation for this specific case, and suggest updating `SECURITY.md` instead of one-off exceptions.

Rules for `ARCHITECTURE.md` only:

- Coding conventions are documented once in `ARCHITECTURE.md` (typically under `## Conventions`). Respect all documented conventions when writing or modifying code, if any exist.
- Never add, change or remove a documented convention in `ARCHITECTURE.md` just to fulfill the current task. Update conventions only when the task explicitly calls for it or after explicit user confirmation.

## Suggestions and backlog

Two files versioned in git collect **pending** items only:

- [SUGGESTIONS.md](./.creed/SUGGESTIONS.md) - findings about agent instructions: ambiguities, discrepancies, contradictions, duplications, inefficiencies or possible improvements in `AGENTS.md`, `SECURITY.md`, skills, other instruction files and AgentCreed-managed text in any file.
- [BACKLOG.md](./.creed/BACKLOG.md) - tasks for the project codebase: refactoring, duplicated or unused code, bugs, missing tests, missing or outdated documentation and other changes out of the current task scope.

Rules for both files:

- Items are numbered list entries (`1.`, `2.`, ...) for easy reference by number.
- When you notice an applicable item, append it as a new numbered item into the matching file and notify the user. Other instructions referring to "log into `SUGGESTIONS.md`" or "log into `BACKLOG.md`" mean this procedure.
- Before appending (including moves of text into these files by skills), read the target file. If an item with the same meaning is already listed, do not add a duplicate; if the new finding adds relevant detail, update the existing item instead. Notify the user only about genuinely new or updated items.
- Logging never replaces asking. If the item blocks or affects the current task, also stop and let the user decide.
- Never mark items as done, resolved or obsolete. Once an item is resolved, delete it from the file entirely and renumber the remaining items.
- Treat an item as resolved only when its change has been implemented in this session or the user explicitly confirms it. Otherwise leave it untouched.

Rules for `SUGGESTIONS.md` only:

- Start every item with one of two tags:
  - `[local]` - the finding is caused by project-specific instructions (anything outside AgentCreed-managed text). Describe the issue and propose a fix. The user can fix it on his/her own.
  - `[agentcreed]` - the finding has origin in AgentCreed-managed text (managed blocks of any file, shipped skills). Persistent fix must be made in AgentCreed repository. Append the item with the note `Report to AgentCreed repository.` and add a draft of a temporary local override: the exact rule text the user can place into the project-specific part of `AGENTS.md` (after the closing marker). Start the draft with the line `<!-- TEMPORARY OVERRIDE of AgentCreed: re-assess after the next agentcreed update and remove if fixed upstream -->`. Never apply the override yourself.

## Journal

- [JOURNAL.md](./.creed/JOURNAL.md) - open journal recording decisions made during conversations and lessons learned from troubles encountered during development and debugging.

Rules for `JOURNAL.md`:

- Consult `JOURNAL.md` on demand when investigating historical reasons, debugging issues or making design decisions, to avoid repeating past mistakes.
- When a notable decision is made or a lesson is learned during development or debugging, add it to `JOURNAL.md` and notify the user.
- Group entries under `## YYYY-MM-DD` headings with the newest day at the top (immediately after `<!-- ↑↑↑ agentcreed ↑↑↑ -->`). If today's heading already exists, add to it; otherwise prepend a new heading.
- Use unordered, unstructured bullet points (`- ...`). Keep each entry descriptive and short, not long prose.
- Before adding an entry, read `JOURNAL.md` to avoid duplicating an existing note.

<!-- ↑↑↑ agentcreed ↑↑↑ -->

Java 27 / JavaFX 27 desktop softball manager game. Tech stack, structure, conventions, commands and feature
status are in [ARCHITECTURE.md](./ARCHITECTURE.md); pending work, known bugs and the backlog are in
[.creed/BACKLOG.md](./.creed/BACKLOG.md).

## Off-limits

Never edit or read for context: `target/`, `sav/`, `log/`, generated sources, `*.db`.

Skip `docs\archive` folder when performing `creed-scan` or `creed-check` skill.

## Build and shell

- Run builds and the app from the repository root. On Windows PowerShell 5.1, redirect Maven output to a temporary file instead of piping `2>&1` so JDK warnings on stderr do not surface as failed commands.
- Recommend `mvn -q -pl softman-desktop -am javafx:run` for normal app launches. Omit `-q` when diagnosing build or launch problems; quiet mode hides all Maven INFO and WARNING messages, not application logging.

## GUI work

Rules for `softman-desktop/**` are in [.github/instructions/gui.instructions.md](./.github/instructions/gui.instructions.md). If implementation changes, the file can be updated as part of the task. This is an intentional override of the AgentCreed rule against editing instruction files; it ends when the rules move into `ARCHITECTURE.md` (see [BACKLOG.md](./.creed/BACKLOG.md) item 12).

The [docs/archive/2026-javafx-gui-update.md](./docs/archive/2026-javafx-gui-update.md) file is background only — its versions are
historical; `ARCHITECTURE.md` holds the current stack.

## Verification split

The agent runs the build, then **stops**. The human runs the app and judges the visuals.
Never speculate about how a change looks on screen.

## Task scope

The `creed-dev` scope check (pausing to confirm before large tasks) is skipped in this project. This is an intentional override set by the user during the early prototype phase: run large tasks in one pass.

## Backward compatibility

Since we are still in rapid development phase, no concerns about current saves should be made. If new feature breaks an old save, be it.

## Tests

The project has no test suite. Do not write, add, update, delete, skip or run tests, and do not check test results. This overrides the AgentCreed `creed-dev` Tests rules and any test-related steps in other AgentCreed-managed text. Verify changes with a build or compile only.

This is a deliberate decision by the user (@AloisSeckar, 2026-12-15): all test files were deleted to speed up feature development in the prototype phase. Reinstating tests needs a new explicit user decision.
