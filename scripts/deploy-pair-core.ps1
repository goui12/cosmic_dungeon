# Same-directory atomic replace keeps the last durable intent readable if PowerShell exits mid-write.
function Write-CDPairJson([string]$Path, $Value) {
    $temp = $Path + '.' + [Guid]::NewGuid().ToString('N') + '.tmp'
    $prior = $temp + '.previous'
    try {
        [IO.File]::WriteAllText($temp, ($Value | ConvertTo-Json -Depth 10), [Text.UTF8Encoding]::new($false))
        if ([IO.File]::Exists($Path)) { [IO.File]::Replace($temp, $Path, $prior) }
        else { [IO.File]::Move($temp, $Path) }
    } finally {
        if ([IO.File]::Exists($temp)) { [IO.File]::Delete($temp) }
        if ([IO.File]::Exists($prior)) { [IO.File]::Delete($prior) }
    }
}

function Get-CDPairInstalled($Entries, [string]$Role) {
    $prefix = if ($Role -ceq 'main') { 'cosmicdungeon-' } else { 'CosmicDungeonMinimap-' }
    $matching = @($Entries | Where-Object { $_.Name -like ($prefix+'*.jar') })
    if ($matching.Count -eq 0 -and $Role -ceq 'minimap') { return $null }
    $pattern = '^' + [regex]::Escape($prefix) + '[0-9]+\.[0-9]+\.[0-9]+(?:-(?:alpha|beta)(?:\.[0-9]+)?)?\.jar$'
    if ($matching.Count -ne 1 -or !$matching[0].IsFile -or $matching[0].Name -cnotmatch $pattern) {
        throw "Unknown or ambiguous installed $Role inventory."
    }
    return $matching[0]
}

function New-CDPairFile([string]$Role, $Asset, $Old, [string]$Root, [string]$Id) {
    $oldName = if ($Old) { $Old.Name } else { '' }
    [pscustomobject]@{
        Role=$Role; Name=$Asset.Name; Bytes=[long]$Asset.Bytes; SHA256=$Asset.SHA256; AssetId=$Asset.AssetId
        OldName=$oldName; OldBytes=$(if ($Old) { [long]$Old.Length } else { 0 })
        OldModified=$(if ($Old) { $Old.LastWriteTime.ToString('o') } else { '' })
        OldPath=$(if ($Old) { "$Root/mods/$oldName" } else { '' })
        Backup=$(if ($Old) { "$Root/.cosmic-ai-backups/$Id-$oldName" } else { '' })
        Stage="$Root/.cosmic-ai-staging/$Id-$Role.jar.staged"; Target="$Root/mods/$($Asset.Name)"
        Staged=$false
    }
}

function Get-CDPairMoves($Pair) {
    foreach ($file in $Pair.Files) {
        if ($file.OldName) {
            [pscustomobject]@{ From=$file.OldPath; To=$file.Backup; Bytes=$file.OldBytes }
        }
    }
    foreach ($file in $Pair.Files) {
        [pscustomobject]@{ From=$file.Stage; To=$file.Target; Bytes=$file.Bytes }
    }
}

# Reconciliation inspects names and sizes only for an interrupted operation. No content readback.
function Test-CDPairShape($Pair, $Moves, [int]$Done, $Observed) {
    $expected = @{}
    foreach ($file in $Pair.Files) {
        if ($file.OldName) { $expected[$file.OldPath] = [long]$file.OldBytes }
        $expected[$file.Stage] = [long]$file.Bytes
    }
    for ($i=0; $i -lt $Done; $i++) {
        $move=$Moves[$i]
        $expected.Remove($move.From)
        $expected[$move.To]=[long]$move.Bytes
    }
    $paths = @($Moves | ForEach-Object { $_.From; $_.To } | Select-Object -Unique)
    foreach ($path in $paths) {
        if ($expected.ContainsKey($path) -ne $Observed.ContainsKey($path)) { return $false }
        if ($expected.ContainsKey($path) -and $expected[$path] -ne $Observed[$path]) { return $false }
    }
    return $true
}

function Invoke-CDPairMoves($Transport, $Pair, [scriptblock]$Save, [scriptblock]$ReadPaths, [bool]$Restore) {
    $moves = @(Get-CDPairMoves $Pair)
    if ($Pair.Intent) {
        $observed = & $ReadPaths
        $before = Test-CDPairShape $Pair $moves $Pair.Done $observed
        $after = Test-CDPairShape $Pair $moves $Pair.Intent.Next $observed
        if ($before -eq $after) { throw 'Uncertain rename cannot be uniquely reconciled from recorded remote paths. Preserve journal and files.' }
        if ($after) { $Pair.Done = $Pair.Intent.Next }
        $Pair.Intent = $null
        & $Save
    }
    $goal = if ($Restore) { 0 } else { $moves.Count }
    while ($Pair.Done -ne $goal) {
        $index = if ($Restore) { $Pair.Done - 1 } else { $Pair.Done }
        $move = $moves[$index]
        $from = if ($Restore) { $move.To } else { $move.From }
        $to = if ($Restore) { $move.From } else { $move.To }
        $next = if ($Restore) { $Pair.Done - 1 } else { $Pair.Done + 1 }
        $Pair.Intent = [pscustomobject]@{ From=$from; To=$to; Next=$next }
        & $Save
        $Transport.MoveFile($from,$to)
        $Pair.Done = $next
        $Pair.Intent = $null
        & $Save
    }
    $Pair.State = if ($Restore) { 'restored' } else { 'complete' }
    $Pair.CompletedUtc = [datetime]::UtcNow.ToString('o')
    & $Save
}
