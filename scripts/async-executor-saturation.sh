#!/bin/bash

BASE_URL="http://localhost:9191/api/emails/demo/simulate-long-task"
TOTAL_REQUESTS=60

RESULT_DIR=$(mktemp -d)

echo "========================================"
echo "ASYNC EXECUTOR SATURATION TEST"
echo "========================================"
echo "Core pool size : 2"
echo "Max pool size  : 4"
echo "Queue capacity : 50"
echo "Total requests : $TOTAL_REQUESTS"
echo "Task duration  : 10 seconds"
echo "========================================"

for ((i=1; i<=TOTAL_REQUESTS; i++))
do
    (
        curl -sS \
          -o "$RESULT_DIR/response-$i.txt" \
          -w "%{http_code}" \
          -X POST "$BASE_URL/$i" \
          > "$RESULT_DIR/status-$i.txt"

        STATUS=$(cat "$RESULT_DIR/status-$i.txt")

        echo "Request $i -> HTTP $STATUS"
    ) &
done

wait

echo
echo "========================================"
echo "HTTP RESPONSES"
echo "========================================"

ACCEPTED=0
REJECTED=0
OTHER=0

for ((i=1; i<=TOTAL_REQUESTS; i++))
do
    STATUS=$(cat "$RESULT_DIR/status-$i.txt")

    echo "Request $i -> HTTP $STATUS"

    cat "$RESULT_DIR/response-$i.txt"
    echo

    case "$STATUS" in
        202)
            ACCEPTED=$((ACCEPTED + 1))
            ;;
        503)
            REJECTED=$((REJECTED + 1))
            ;;
        *)
            OTHER=$((OTHER + 1))
            ;;
    esac
done

echo
echo "========================================"
echo "FINAL TEST SUMMARY"
echo "========================================"
echo "Total requests : $TOTAL_REQUESTS"
echo "Accepted (202) : $ACCEPTED"
echo "Rejected (503) : $REJECTED"
echo "Other          : $OTHER"
echo "========================================"

echo
echo "All HTTP requests completed."
echo "Accepted async tasks may still be running."

rm -rf "$RESULT_DIR"
