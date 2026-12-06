# OpenCode Extended roadmap

OCX is a maintained downstream patch set. The [issue tracker](https://github.com/eugene-reim/opencode-android/issues) is the source of truth for individual tasks and their status. The roadmap has no fixed release dates.

## Delivered: first public experimental release

[0.1.0-ocx.2 (build 1008)](https://github.com/eugene-reim/opencode-android/releases/tag/fork-build-1008) introduced additional symbol fonts, separate application identity, OCX branding and reviewed signed distribution.

## Current: 0.1.x stabilization

[Milestone](https://github.com/eugene-reim/opencode-android/milestone/1)

- [#1](https://github.com/eugene-reim/opencode-android/issues/1): Verify imported font persistence during the next reviewed app update.
- [#2](https://github.com/eugene-reim/opencode-android/issues/2): Expand Android compatibility and symbol font validation.
- [#3](https://github.com/eugene-reim/opencode-android/issues/3): Evaluate CI efficiency without weakening release checks.
- [#4](https://github.com/eugene-reim/opencode-android/issues/4): Review and integrate upstream changes.

## Next: discovery

[Milestone](https://github.com/eugene-reim/opencode-android/milestone/2)

- [#5](https://github.com/eugene-reim/opencode-android/issues/5): Investigate full UI and code font customization. [Discovery proposal](features/custom-fonts-design.md).
- [#6](https://github.com/eugene-reim/opencode-android/issues/6): Audit scrolling and streaming performance.
- [#7](https://github.com/eugene-reim/opencode-android/issues/7): Audit mobile usability.

Discovery items are proposals, not implementation or release commitments. Promote them to planned work after scope, evidence and acceptance criteria are reviewed.

## Maintainer project

[OpenCode Extended - Development](https://github.com/users/eugene-reim/projects/3)
is the maintainer's GitHub Projects board. It is currently private; public Issues
and milestones remain accessible to contributors. One project contains the Kanban,
Backlog, Bug Tracker, Roadmap and Release QA views. Do not duplicate issues into
separate boards. The bug tracker filters the `bug` label, and Release QA filters
`status:needs-verification`. Dates are optional, not release promises.

Use the project's Status field for delivery state:

- Backlog: not scheduled.
- Ready: reviewed and ready to start.
- In Progress: actively being implemented or investigated.
- Verification: implementation or evidence awaiting validation.
- Waiting: an explicit dependency or external event is blocking progress.
- Done: acceptance criteria met and issue closed.

When creating a downstream issue, add it to the project and set its status.
Move an existing issue rather than creating duplicate draft cards. Use labels
for area, type, priority and verification/investigation needs; milestones for
release scope. Update the issue with test evidence, blockers and next steps before
moving status. Agents should preserve the user's existing project and verify
access before project changes. If project access is unavailable, update the
issue when authorized and report the missing project access instead of guessing.

## Working with issues

Use one issue per coherent change. Keep upstream defects and OCX-specific work distinct. Use area labels for routing, priority labels for scheduling, and status labels to identify work that requires investigation or verification. Link changes and test evidence to the issue; close it only after the acceptance criteria are met. Do not expose private server data in public issues.

See [downstream maintenance](fork-maintenance.md) for branch, testing and release policy.
