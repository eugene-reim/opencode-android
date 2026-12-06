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

## Planned functional release: 0.2.0 Custom Fonts

[Milestone](https://github.com/eugene-reim/opencode-android/milestone/3) |
[Parent issue #5](https://github.com/eugene-reim/opencode-android/issues/5) |
[Architecture proposal](features/custom-fonts-design.md)

Discovery and native prototyping are complete. Implementation is in progress.
The release version is a target, not a date or publication commitment.

- [#8](https://github.com/eugene-reim/opencode-android/issues/8): Complete and verify the custom code font role.
- [#9](https://github.com/eugene-reim/opencode-android/issues/9): Implement the independent interface font role.
- [#10](https://github.com/eugene-reim/opencode-android/issues/10): Unify font settings and recovery controls.
- [#11](https://github.com/eugene-reim/opencode-android/issues/11): Run integrated compatibility and performance QA.
- [#12](https://github.com/eugene-reim/opencode-android/issues/12): Prepare a reviewed, signed release candidate.

Track individual acceptance criteria in the sub-issues. Publication requires
maintainer approval after QA and signed-update verification.

## Next: discovery

[Milestone](https://github.com/eugene-reim/opencode-android/milestone/2)

- [#6](https://github.com/eugene-reim/opencode-android/issues/6): Audit scrolling and streaming performance.
- [#7](https://github.com/eugene-reim/opencode-android/issues/7): Audit mobile usability.

Discovery items are proposals, not implementation or release commitments. Promote them to planned work after scope, evidence and acceptance criteria are reviewed.

## Maintainer project

[OpenCode Extended - Development](https://github.com/users/eugene-reim/projects/3)
is the maintainer's GitHub Projects board. It is currently private; public Issues
and milestones remain accessible to contributors. One project contains the Kanban,
Backlog, Bug Tracker, Roadmap, Release QA and History views. Do not duplicate issues into
separate boards. The bug tracker filters the `bug` label, and Release QA filters
`status:needs-verification`. History shows closed issues. Created, Updated and
Closed are automatic timestamps; planned dates are optional, not release promises.

Use the project's Status field for delivery state:

- Backlog: not scheduled.
- Ready: reviewed and ready to start.
- In Progress: actively being implemented or investigated.
- Verification: implementation or evidence awaiting validation.
- Waiting: an explicit dependency or external event is blocking progress.
- Done: acceptance criteria met and issue closed.

When creating a downstream issue, check whether it was automatically added to
the project; add it only if absent, then set its status. Use sub-issues for
coherent parts of a larger feature.
Move an existing issue rather than creating duplicate draft cards. Use labels
for area, type, priority and verification/investigation needs; milestones for
release scope. Update the issue with test evidence, blockers and next steps before
moving status. Agents should preserve the user's existing project and verify
access before project changes. If project access is unavailable, update the
issue when authorized and report the missing project access instead of guessing.

## Working with issues

Use one issue per coherent change. Keep upstream defects and OCX-specific work distinct. Use area labels for routing, priority labels for scheduling, and status labels to identify work that requires investigation or verification. Link changes and test evidence to the issue; close it only after the acceptance criteria are met. Do not expose private server data in public issues.

See [downstream maintenance](fork-maintenance.md) for branch, testing and release policy.
