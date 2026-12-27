# Run the blood-bench harness on the connected device.
#
# Usage (from apps/blood-bench):
#   .\run-bench.ps1            # full run, pulls bench-*.json to .\results
#   .\run-bench.ps1 -Only hello
#
# The app writes bench-<runId>.json to
#   /sdcard/Android/data/ph.quisto.bloodlib.bench/files/bench/
# and broadcasts ph.quisto.bloodlib.bench.DONE when finished. This script
# polls for the file rather than guessing a duration: a run is ~3.5 minutes
# (47 cases x 7 blocks x 500 ms), and a gate failure stops it early.
param(
    [string]$Only = "",
    [string]$Apk = ".\app\build\outputs\apk\debug\app-debug.apk"
)

$ErrorActionPreference = "Stop"
$pkg = "ph.quisto.bloodlib.bench"
$activity = "$pkg/.MainActivity"

if (-not (Test-Path $Apk)) {
    Write-Host "APK not found: $Apk"
    Write-Host "Build first:  .\gradlew.bat :app:assembleDebug"
    exit 1
}

Write-Host "Installing $Apk ..."
adb install -r $Apk | Out-String | Write-Host
# Force-stop first: a re-launch otherwise delivers to the old instance and
# onCreate never runs again, so no new run is started.
& adb shell "am force-stop $pkg" | Out-Null

# Report lives in internal storage (see MainActivity.finishRun); adb pulls
# it through run-as, which only works for debuggable apps. The app creates
# the directory itself; the host only clears stale reports.
$remote = "/data/data/$pkg/files/bench"
& adb shell "run-as $pkg rm -f $remote/*.json 2>/dev/null"

$intent = "am start -n $activity"
if ($Only) { $intent += " --es ph.quisto.bloodlib.bench.ONLY $Only" }
Write-Host "Launching $intent"
& adb shell $intent | Out-String | Write-Host

Write-Host "Waiting for bench-*.json ..."
$deadline = (Get-Date).AddMinutes(15)
$seen = $null
# Capture what is already on the device; the poll must wait for a NEW file,
# or it pulls the previous run and reports it as this one.
$preExisting = @(& adb shell "run-as $pkg ls $remote" 2>$null | Select-String -Pattern '^bench-.*\.json$' | ForEach-Object { $_.Line.Trim() })
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 5
    # List the directory, not a glob: adb expands the shell locally before
    # the device sees it, so $remote/*.json never reaches the device.
    $found = & adb shell "run-as $pkg ls $remote" | Select-String -Pattern '^bench-.*\.json$' |
        Where-Object { $_.Line.Trim() -notin $preExisting } | Select-Object -First 1
    if ($found) { $seen = "$remote/$($found.Line.Trim())"; break }
    $log = adb logcat -d -t 200 2>$null | Select-String -Pattern "GATE FAILED|FATAL" | Select-Object -Last 1
    if ($log) { Write-Host "Device log: $log" }
}
if (-not $seen) {
    Write-Host "ERROR: no bench-*.json after 15 minutes. See: adb logcat | findstr bench"
    exit 2
}
Write-Host "Found $seen"

$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$outDir = Join-Path $here "results"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$local = Join-Path $outDir (Split-Path -Leaf $seen)
& adb shell "run-as $pkg cat $seen" > $local
# adb run-as output is UTF-8; PowerShell 5.1 writes UTF-16 by default.
# Re-encode so ConvertFrom-Json can read it.
$raw = [System.IO.File]::ReadAllText($local)
[System.IO.File]::WriteAllText($local, $raw, (New-Object System.Text.UTF8Encoding $false))
Write-Host "Pulled: $local ($((Get-Item $local).Length) bytes)"

# Summary for the terminal, without trusting the app's own status line.
$json = Get-Content $local -Raw | ConvertFrom-Json
Write-Host ""
Write-Host "Run $($json.runId) on $($json.device.model) ($($json.device.abis)) - $($json.results.Count) results, $($json.failures.Count) failures"
foreach ($r in $json.results) {
    $ref = if ($null -eq $r.reference) { "" } else { "  ref median $($r.reference.medianNs) ns" }
    $ratio = if ($null -eq $r.ratio) { "" } else { "  ratio $($r.ratio)" }
    Write-Host ("  {0,-12} {1,-24} native min {2} ns  median {3} ns{4}{5}" -f $r.libId, $r.caseId, $r.native.minNs, $r.native.medianNs, $ref, $ratio)
}
foreach ($f in $json.failures) {
    Write-Host ("  FAILURE {0}: {1}" -f $f.case, $f.error)
}
if ($json.failures.Count -gt 0) { exit 3 }
