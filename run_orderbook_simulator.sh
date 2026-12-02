#!/usr/bin/env bash
set -e

cd "$(dirname "$0")"

./gradlew installDist -q
./build/install/OrderBookSimulator/bin/OrderBookSimulator
