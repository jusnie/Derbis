#!/usr/bin/env bash
RUN_ID="51948136430"
echo "Starting audit watcher for run $RUN_ID..."
while true; do
  STATUS=$(gh run view "$RUN_ID" --json status,conclusion,jobs --jq '{status: .status, conclusion: .conclusion, jobs: [.jobs[] | {name: .name, status: .status, conclusion: .conclusion}]}')
  echo "[$(date '+%Y-%m-%d %H:%M:%S')] $STATUS"
  
  RUN_STATUS=$(echo "$STATUS" | jq -r .status)
  if [[ "$RUN_STATUS" == "completed" ]]; then
    echo "Run $RUN_ID has completed!"
    gh run view "$RUN_ID"
    break
  fi
  sleep 15
done
