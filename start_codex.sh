#!/usr/bin/env bash

# Launch Codex CLI with workspace sandboxing and on-demand approvals.
codex --full-auto -s workspace-write -c shell_environment_policy.inherit=all -C .