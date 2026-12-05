#!/usr/bin/env bash
set -euo pipefail

version=$(sed -n 's/^version=//p' gradle.properties)
counter_ref="refs/notes/spectrum-dev-builds/$version"
if [[ -z "$version" ]] || ! git check-ref-format "$counter_ref"; then
  echo '::error::Expected a valid version in gradle.properties.' >&2
  exit 1
fi

empty_tree=$(git hash-object -t tree -w --stdin </dev/null)

for attempt in {1..10}; do
  remote_counter=$(git ls-remote --refs origin "$counter_ref")
  parent=()
  number=1

  if [[ -n "$remote_counter" ]]; then
    git fetch --no-tags origin "$counter_ref"
    parent=(-p FETCH_HEAD)
    # A rerun uses the number already reserved for this GitHub run.
    reservation=$(git log -1 --format=%s --grep="^GitHub-Run: $GITHUB_RUN_ID\$" FETCH_HEAD)
    if [[ -n "$reservation" ]]; then
      echo "number=${reservation##*-}" >> "$GITHUB_OUTPUT"
      exit 0
    fi
    number=$(($(git rev-list --count FETCH_HEAD) + 1))
  fi

  reservation=$(git -c user.name='github-actions[bot]' \
    -c user.email='41898282+github-actions[bot]@users.noreply.github.com' \
    commit-tree "$empty_tree" "${parent[@]}" \
    -m "ci(build): reserve dev-$number" -m "GitHub-Run: $GITHUB_RUN_ID")

  # A competing build can advance this ref first. Git rejects the stale push.
  if git push origin "$reservation:$counter_ref"; then
    echo "number=$number" >> "$GITHUB_OUTPUT"
    exit 0
  fi
  sleep "$attempt"
done

echo "::error::Could not reserve a dev build number for $version." >&2
exit 1
