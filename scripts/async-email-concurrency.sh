#!/bin/bash

BASE_URL="http://localhost:9191/api/emails/demo/orders"

ORDER_ID="01a25434-4170-717c-a951-03a81dcc5f26"

URL="$BASE_URL/$ORDER_ID/send-async"

echo "========================================"
echo "ASYNC EMAIL CONCURRENCY TEST"
echo "5 concurrent requests - same order"
echo "========================================"

for i in {1..5}
do
  (
    echo "Request $i starting..."

    curl -sS \
      -o "/tmp/async-email-$i.txt" \
      -w "Request $i -> HTTP %{http_code} | Time: %{time_total}s\n" \
      -X POST "$URL"

  ) &
done

wait

echo
echo "========================================"
echo "HTTP RESPONSES"
echo "========================================"

for i in {1..5}
do
  echo "----- Request $i -----"
  cat "/tmp/async-email-$i.txt"
  echo
done

echo
echo "All HTTP requests completed."
echo "Email tasks may still be running."