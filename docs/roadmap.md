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

## Working with issues

Use one issue per coherent change. Keep upstream defects and OCX-specific work distinct. Use area labels for routing, priority labels for scheduling, and status labels to identify work that requires investigation or verification. Link changes and test evidence to the issue; close it only after the acceptance criteria are met. Do not expose private server data in public issues.

See [downstream maintenance](fork-maintenance.md) for branch, testing and release policy.
