# JPA Locking Demo - Concurrent Test Script (PowerShell)
# This script simulates concurrent order requests to test both pessimistic and optimistic locking

param(
    [Parameter(Mandatory=$true)]
    [string]$Url,
    
    [Parameter(Mandatory=$true)]
    [int]$ProductId,
    
    [Parameter(Mandatory=$true)]
    [int]$Quantity,
    
    [Parameter(Mandatory=$true)]
    [int]$Requests
)

Write-Host "==========================================" -ForegroundColor Green
Write-Host "JPA Locking Concurrency Test" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green
Write-Host "Target URL: $Url"
Write-Host "Product ID: $ProductId"
Write-Host "Quantity per request: $Quantity"
Write-Host "Number of concurrent requests: $Requests"
Write-Host "==========================================" -ForegroundColor Green

$jobs = @()
$successCount = 0
$conflictCount = 0
$outOfStockCount = 0
$errorCount = 0

# Send concurrent requests
for ($i = 1; $i -le $Requests; $i++) {
    $job = Start-Job -ScriptBlock {
        param($url, $productId, $quantity, $userId)
        
        $body = @{
            productId = $productId
            quantity = $quantity
            userId = $userId
        } | ConvertTo-Json
        
        try {
            $response = Invoke-WebRequest -Uri $url `
                -Method POST `
                -Headers @{"Content-Type"="application/json"} `
                -Body $body `
                -Parameters @{} `
                -ErrorAction Stop
            
            return @{
                Status = "Success"
                Code = $response.StatusCode
                Body = $response.Content
                RequestId = $userId
            }
        }
        catch [System.Net.Http.HttpRequestException] {
            $response = $_.Exception.Response
            return @{
                Status = "Error"
                Code = [int]$response.StatusCode
                Body = $_.Exception.Message
                RequestId = $userId
            }
        }
        catch {
            return @{
                Status = "Error"
                Code = -1
                Body = $_.Exception.Message
                RequestId = $userId
            }
        }
    } -ArgumentList $Url, $ProductId, $Quantity, $i
    
    $jobs += $job
}

Write-Host ""
Write-Host "Waiting for all requests to complete..."
Write-Host ""

# Wait for all jobs and display results
foreach ($job in $jobs) {
    $result = Receive-Job -Job $job -Wait
    
    if ($result.Code -eq 201) {
        Write-Host "Request $($result.RequestId): SUCCESS (HTTP $($result.Code))" -ForegroundColor Green
        $successCount++
    }
    elseif ($result.Code -eq 409) {
        Write-Host "Request $($result.RequestId): CONFLICT (HTTP $($result.Code))" -ForegroundColor Yellow
        $conflictCount++
    }
    elseif ($result.Code -eq 400) {
        Write-Host "Request $($result.RequestId): OUT OF STOCK (HTTP $($result.Code))" -ForegroundColor Cyan
        $outOfStockCount++
    }
    else {
        Write-Host "Request $($result.RequestId): ERROR (HTTP $($result.Code))" -ForegroundColor Red
        $errorCount++
    }
    
    # Uncomment to see response bodies:
    # Write-Host "Response: $($result.Body)"
    Write-Host "---"
    
    Remove-Job -Job $job
}

Write-Host ""
Write-Host "==========================================" -ForegroundColor Green
Write-Host "Test Complete" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green
Write-Host "Total Requests: $Requests"
Write-Host "Successful (201): $successCount" -ForegroundColor Green
Write-Host "Conflicts (409): $conflictCount" -ForegroundColor Yellow
Write-Host "Out of Stock (400): $outOfStockCount" -ForegroundColor Cyan
Write-Host "Errors: $errorCount" -ForegroundColor Red
Write-Host "==========================================" -ForegroundColor Green
