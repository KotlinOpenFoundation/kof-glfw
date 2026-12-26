#!/bin/bash
set -e

# Start Xvfb on display :99
# (-noreset: otherwise it resets when the last client disconnects, refusing connections of the next test)
Xvfb :99 -screen 0 1024x768x24 -noreset >/dev/null 2>&1 &

# Wait for Xvfb to be ready
sleep 1

exec "$@"
