#!/bin/bash

# JPA Locking Demo - Concurrent Test Script
# This script simulates concurrent order requests to test both pessimistic and optimistic locking

# Set default values
URL="${1:?URL is required. Usage: concurrent-test.sh <url> <product_id> <quantity> <requests>}"
PRODUCT_ID="${2:?Product ID is required}"
QUANTITY="${3:?Quantity is required}"
REQUESTS="${4:?Number of requests is required}"

# Validate inputs
if ! [[ "$PRODUCT_ID" =~ ^[0-9]+$ ]]; then
    echo "Error: PRODUCT_ID must be a number"
    exit 1
fi

if ! [[ "$QUANTITY" =~ ^[0-9]+$ ]]; then
    echo "Error: QUANTITY must be a number"
    exit 1
fi

if ! [[ "$REQUESTS" =~ ^[0-9]+$ ]]; then
    echo "Error: REQUESTS must be a number"
    exit 1
fi

echo "=========================================="
echo "JPA Locking Concurrency Test"
echo "=========================================="
echo "Target URL: $URL"
echo "Product ID: $PRODUCT_ID"
echo "Quantity per request: $QUANTITY"
echo "Number of concurrent requests: $REQUESTS"
echo "=========================================="

# Array to store PIDs
declare -a pids

# Send concurrent requests
for i in $(seq 1 $REQUESTS); do
    {
        response=$(curl -s -w "\n%{http_code}" -X POST -H "Content-Type: application/json" \
             -d "{\"productId\": $PRODUCT_ID, \"quantity\": $QUANTITY, \"userId\": $i}" \
             "$URL")
        
        http_code=$(echo "$response" | tail -n1)
        body=$(echo "$response" | head -n-1)
        
        if [ "$http_code" == "201" ]; then
            echo "Request $i: SUCCESS (HTTP $http_code)"
            echo "Response: $body"
        elif [ "$http_code" == "409" ]; then
            echo "Request $i: CONFLICT (HTTP $http_code)"
            echo "Response: $body"
        elif [ "$http_code" == "400" ]; then
            echo "Request $i: BAD REQUEST (HTTP $http_code)"
            echo "Response: $body"
        else
            echo "Request $i: ERROR (HTTP $http_code)"
            echo "Response: $body"
        fi
        echo "---"
    } &
    
    pids+=($!)
done

echo ""
echo "Waiting for all requests to complete..."
echo ""

# Wait for all background jobs to complete
failed=0
for pid in "${pids[@]}"; do
    if ! wait $pid; then
        ((failed++))
    fi
done

echo ""
echo "=========================================="
echo "Test Complete"
echo "Total Requests Sent: $REQUESTS"
if [ $failed -gt 0 ]; then
    echo "Failed Requests: $failed"
fi
echo "=========================================="
