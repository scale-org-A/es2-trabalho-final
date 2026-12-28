param(
    [string]$EurekaUrl = "http://localhost:8761/eureka",
    [string[]]$ExpectedServices = @(
        "api-gateway",
        "agent-service",
        "llm-gateway",
        "memory-service",
        "retrieval-service",
        "tool-registry"
    )
)

$headers = @{ Accept = "application/json" }
$response = Invoke-RestMethod -Method Get -Uri "$($EurekaUrl.TrimEnd('/'))/apps" -Headers $headers
$applications = @($response.applications.application)
$registered = @($applications | ForEach-Object { $_.name.ToString().ToLowerInvariant() })
$missing = @($ExpectedServices | Where-Object { $_.ToLowerInvariant() -notin $registered })

Write-Host "Registered services: $($registered -join ', ')"

if ($missing.Count -gt 0) {
    throw "Missing Eureka registrations: $($missing -join ', ')"
}

Write-Host "All expected microservices are registered in Eureka."
