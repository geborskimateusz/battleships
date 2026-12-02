#!/bin/sh
# Container entry point: battleships <game|simulate|validate-log> [options]
set -e
CLASSPATH="/app/lib/*"
command="${1:-game}"
[ $# -gt 0 ] && shift
case "$command" in
  game)         exec java -cp "$CLASSPATH" jd.mg.ships.MainKt "$@" ;;
  simulate)     exec java -cp "$CLASSPATH" jd.mg.ships.sim.SimulateMainKt "$@" ;;
  validate-log) exec java -cp "$CLASSPATH" jd.mg.ships.log.GameLogValidatorKt "$@" ;;
  *)
    echo "usage: battleships <game|simulate|validate-log> [options]" >&2
    exit 2
    ;;
esac
