Write-Host "POST http://localhost:8080/api/coupons/validate"
Write-Host 'Body: { "code": "SAVE20", "orderAmount": 2000.00 }'
Write-Host ""
try {
  $r = Invoke-WebRequest -UseBasicParsing -Method Post -Uri "http://localhost:8080/api/coupons/validate" -ContentType "application/json" -Body '{"code":"SAVE20","orderAmount":2000.00}'
  Write-Host "Status: $($r.StatusCode)"; ($r.Content | ConvertFrom-Json | ConvertTo-Json)
} catch { Write-Host "Status: $([int]$_.Exception.Response.StatusCode)"; $_.ErrorDetails.Message }
