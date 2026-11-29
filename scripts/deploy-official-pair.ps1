# Run from the exact GitHub commit in a temporary folder. All GitHub/SFTP writes go to existing release targets only.
[CmdletBinding()] param(
    [Parameter(Mandatory=$true)][ValidatePattern('^v[0-9]+\.[0-9]+\.[0-9]+(-beta(\.[0-9]+)?)?$')][string]$Tag,
    [Parameter(Mandatory=$true)][string]$CacheRoot,
    [switch]$Apply,
    [ValidateSet('None','Finish','Restore')][string]$Reconcile='None'
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\cd-common.ps1"
. "$PSScriptRoot\deploy-server-core.ps1"
. "$PSScriptRoot\official-server-session.ps1"
. "$PSScriptRoot\deploy-pair-core.ps1"

function Read-CDGitHub([string]$Endpoint) {
    $raw = & gh api --hostname github.com $Endpoint
    if ($LASTEXITCODE -ne 0) { throw "GitHub could not resolve $Endpoint." }
    return ($raw -join "`n") | ConvertFrom-Json
}
function Get-CDReleaseAsset($Release, [string]$Name) {
    $found = @($Release.assets | Where-Object { $_.name -ceq $Name })
    if ($found.Count -ne 1 -or $found[0].state -ne 'uploaded' -or [long]$found[0].size -le 0) { throw "Missing or ambiguous release asset $Name." }
    return $found[0]
}
function Receive-CDAsset($Asset, [string]$Folder) {
    $cliArguments = @('release','download',$Tag,'--repo','github.com/goui12/cosmic_dungeon','--pattern',$Asset.name,'--dir',$Folder)
    & gh @cliArguments
    if ($LASTEXITCODE -ne 0 -or (Get-Item -LiteralPath (Join-Path $Folder $Asset.name)).Length -ne $Asset.size) {
        throw "Unable to download exact GitHub release asset $($Asset.name)."
    }
}
function Read-CDPairShutdown {
    $local = Join-Path $recordDir 'server-shutdown-latest.log'
    $info = Receive-CDOfficialFile $transport ($target.RemoteRoot+'/logs/latest.log') $local 33554432
    $line = Assert-CDShutdownTail @(Get-Content -LiteralPath $local -Tail 100)
    return [pscustomobject]@{CheckedUtc=[datetime]::UtcNow.ToString('o'); LogModified=$info.LastWriteTime.ToString('o'); Indicator=$line; Evidence=$local}
}
function Get-CDPairObserved {
    $observed = @{}
    $roles = @($pair.Files | ForEach-Object { $_.Name; if ($_.OldName) { $_.OldName } })
    foreach ($dir in @('mods','.cosmic-ai-backups','.cosmic-ai-staging')) {
        $root = $target.RemoteRoot + '/' + $dir
        foreach ($entry in @(Get-CDOfficialDirectory $transport $root)) {
            if ($dir -eq 'mods' -and $entry.Name -match '^(cosmicdungeon-|CosmicDungeonMinimap-).*\.jar$' -and $roles -cnotcontains $entry.Name) {
                throw 'Unexpected gameplay JAR in the official mods directory during reconciliation.'
            }
            if ($entry.IsFile) { $observed[$root+'/'+$entry.Name] = [long]$entry.Length }
            else { $observed[$root+'/'+$entry.Name] = -1 }
        }
    }
    return $observed
}
function Prepare-CDPairDirectories {
    $entries = @(Get-CDOfficialDirectory $transport $target.RemoteRoot)
    foreach ($name in @('.cosmic-ai-staging','.cosmic-ai-backups')) {
        $path=$target.RemoteRoot+'/'+$name
        $found=@($entries | Where-Object { $_.Name -ceq $name })
        if (!$found.Count) {
            $result=Invoke-CDOfficialCommand $transport ('mkdir -- '+(ConvertTo-CDRemoteArgument $transport $path)) 'mkdir'
            if ($result.filename.value -cne $path) { throw 'Unexpected official directory creation acknowledgement.' }
        } elseif ($found.Count -ne 1 -or !$found[0].IsDirectory) { throw 'Unexpected staging or backup directory type.' }
    }
}
function Assert-CDPairSources($Pair, $Assets, $Target, $Commit) {
    if ($Pair.Schema -ne 1 -or $Pair.Kind -cne 'official-gameplay-pair' -or $Pair.Tag -cne $Tag -or $Pair.Commit -cne $Commit -or
        $Pair.Root -cne $Target.RemoteRoot -or $Pair.Host -cne $Target.HostName -or $Pair.UserName -cne $Target.UserName -or
        $Pair.Pin -cne $Target.Pin -or $Pair.Files.Count -ne 2) { throw 'Journal source or official target differs.' }
    $pattern = '^[a-f0-9]{32}$'
    if ($Pair.Id -cnotmatch $pattern) { throw 'Invalid journal transaction ID.' }
    foreach ($asset in $Assets) {
        $f=@($Pair.Files | Where-Object { $_.Role -ceq $asset.Role })
        if ($f.Count -ne 1) { throw 'Journal does not identify both roles.' }
        $f=$f[0]
        if ($f.AssetId -ne $asset.AssetId -or $f.Name -cne $asset.Name -or $f.Bytes -ne $asset.Bytes -or $f.SHA256 -cne $asset.SHA256 -or
            $f.Stage -cne ($Target.RemoteRoot+'/.cosmic-ai-staging/'+$Pair.Id+'-'+$asset.Role+'.jar.staged') -or
            $f.Target -cne ($Target.RemoteRoot+'/mods/'+$asset.Name)) { throw 'Journal artifact provenance or paths differ.' }
        if ($f.OldName) {
            $old = Get-CDPairInstalled @([pscustomobject]@{Name=$f.OldName;IsFile=$true}) $asset.Role
            if ($old.Name -ceq $f.Name -or $f.OldPath -cne ($Target.RemoteRoot+'/mods/'+$old.Name) -or
                $f.Backup -cne ($Target.RemoteRoot+'/.cosmic-ai-backups/'+$Pair.Id+'-'+$old.Name)) { throw 'Unsafe old gameplay JAR paths.' }
        } elseif ($asset.Role -ceq 'main' -or $f.OldPath -or $f.Backup) { throw 'Invalid first-install journal.' }
    }
    $count = @(Get-CDPairMoves $Pair).Count
    if ($Pair.Done -lt 0 -or $Pair.Done -gt $count -or ($Pair.Intent -and
       ([Math]::Abs($Pair.Done-$Pair.Intent.Next) -ne 1 -or $Pair.Intent.Next -lt 0 -or $Pair.Intent.Next -gt $count))) { throw 'Invalid journal progress.' }
}
if ($Reconcile -ne 'None' -and !$Apply) { throw 'Reconciliation requires -Apply.' }
$cache=(Get-Item -LiteralPath $CacheRoot).FullName
if (!(Test-Path -LiteralPath (Join-Path $cache 'BatchRunner') -PathType Container)) { throw 'Use the existing CosmicDungeon_AI cache that owns the deployment lock.' }
$target=Get-CDOfficialTarget
$version=$Tag.Substring(1)
Assert-CDServerReleaseChannel $version
$repoApi='repos/goui12/cosmic_dungeon'
$release=Read-CDGitHub "$repoApi/releases/tags/$Tag"
$commit=(Read-CDGitHub "$repoApi/commits/$Tag").sha
if ($release.draft -or $release.tag_name -cne $Tag -or $commit -cnotmatch '^[0-9a-f]{40}$') { throw 'Exact published tagged GitHub release required.' }
$receiptAsset=Get-CDReleaseAsset $release 'curseforge-receipt.json'
$recordDir=Join-Path $cache ("releases\"+$Tag+"\official")
[void][IO.Directory]::CreateDirectory($recordDir)
$pending=Join-Path $cache 'deploy-pending.json'
$receiptPath=Join-Path $recordDir 'server-installation.json'
$work=Join-Path ([IO.Path]::GetTempPath()) ('cosmic-release-'+[guid]::NewGuid().ToString('N'))
[void][IO.Directory]::CreateDirectory($work)
$locks=@()
try {
    $locks+= [IO.File]::Open((Join-Path $cache 'deployment.lock'),'OpenOrCreate','ReadWrite','None')
    Receive-CDAsset $receiptAsset $work
    $receipt=Get-Content -LiteralPath (Join-Path $work $receiptAsset.name) -Raw | ConvertFrom-Json
    Assert-CDPublishedRelease $receipt ("cosmicdungeon-"+$version+".jar") $commit
    $assets=@(foreach ($spec in @(@('main',"cosmicdungeon-$version.jar"),@('minimap',"CosmicDungeonMinimap-$version.jar"))) {
        $role=$spec[0];$asset=Get-CDReleaseAsset $release $spec[1];$hash=$receipt.sha256.$role
        if ($hash -cnotmatch '^[0-9a-f]{64}$' -or $asset.digest -cne ('sha256:'+$hash)) { throw "GitHub $role digest disagrees with the publisher." }
        [pscustomobject]@{Role=$role;Name=$asset.name;AssetId=$asset.id;Bytes=$asset.size;SHA256=$hash}
    })
    $hasPending=Test-Path -LiteralPath $pending
    if ($hasPending) {
        if ($Reconcile -eq 'None') { throw 'Existing pending deployment must be reconciled before applying again.' }
        $pair=Get-Content -LiteralPath $pending -Raw | ConvertFrom-Json
        Assert-CDPairSources $pair $assets $target $commit
    } elseif (Test-Path -LiteralPath $receiptPath) {
        $prior=Get-Content -LiteralPath $receiptPath -Raw | ConvertFrom-Json
        Assert-CDPairSources $prior $assets $target $commit
        if ($prior.State -ceq 'complete') { Write-Output "Previously completed pair: $receiptPath"; return }
        throw 'Previous installation record requires reconciliation.'
    } elseif ($Reconcile -ne 'None') { throw 'No pending pair to reconcile.' }
    $transport=Get-CDOfficialTransport
    $props=Join-Path $work 'server.properties'
    [void](Receive-CDOfficialFile $transport ($target.RemoteRoot+'/server.properties') $props 65536)
    $identity=Assert-CDServerProperties ([IO.File]::ReadAllText($props)) $target.ExpectedServerPort
    $shutdown=Read-CDPairShutdown
    if (!$hasPending) {
        $entries=@(Get-CDOfficialDirectory $transport ($target.RemoteRoot+'/mods'))
        $id=[guid]::NewGuid().ToString('N')
        $files=@(foreach ($asset in $assets) {
            $old=Get-CDPairInstalled $entries $asset.Role
            if ($old -and $old.Name -ceq $asset.Name) { throw 'Target exists without a completed matching pair receipt.' }
            New-CDPairFile $asset.Role $asset $old $target.RemoteRoot $id
        })
        $pair=[pscustomobject]@{Schema=1;Kind='official-gameplay-pair';Id=$id;Tag=$Tag;Commit=$commit;Root=$target.RemoteRoot;
            Host=$target.HostName;UserName=$target.UserName;Pin=$target.Pin;Site=$target.Site;VerifiedProperties=$identity;Shutdown=$shutdown;
            Files=$files;State='staging';Done=0;Intent=$null;CompletedUtc='';ServerRestarted=$false;ClientInstalled=$false}
    }
    if (!$Apply) { $pair | ConvertTo-Json -Depth 8; return }
    $save={Write-CDPairJson $pending $pair}
    & $save
    Prepare-CDPairDirectories
    # Stage only under this transaction's unique names. A partial upload never touches either installed JAR.
    if ($pair.State -eq 'staging') {
        $observed=Get-CDPairObserved
        foreach ($file in $pair.Files) {
            if ($observed.ContainsKey($file.Target) -or ($file.OldName -and (
                !$observed.ContainsKey($file.OldPath) -or $observed[$file.OldPath] -ne $file.OldBytes -or $observed.ContainsKey($file.Backup)))) {
                throw 'Live gameplay JARs changed before activation.'
            }
        }
        if ($Reconcile -eq 'Restore') {
            $pair.State='restored';$pair.CompletedUtc=[datetime]::UtcNow.ToString('o');& $save
        } else {
            foreach ($file in $pair.Files) {
                if ($file.Staged) {
                    if (!$observed.ContainsKey($file.Stage) -or $observed[$file.Stage] -ne $file.Bytes) { throw 'Previously acknowledged stage changed.' }
                    continue
                }
                if ($observed.ContainsKey($file.Stage)) {
                    # A lost upload ACK is indeterminate even with the expected byte count. Keep it and use a fresh transaction.
                    throw 'Unacknowledged staged file exists. Reconcile Restore to retain the old live pair, then deploy with fresh staging.'
                }
                $source=Get-CDReleaseAsset $release $file.Name
                Receive-CDAsset $source $work
                $path=Join-Path $work $file.Name
                $locks+=[IO.File]::Open($path,'Open','Read','Read')
                Send-CDOfficialStage $transport $path $file.Stage $file.Bytes
                $file.Staged=$true;& $save
            }
            $live=@(Get-CDOfficialDirectory $transport ($target.RemoteRoot+'/mods'))
            foreach ($file in $pair.Files) {
                $old=Get-CDPairInstalled $live $file.Role
                if (($file.OldName -and (!$old -or $file.OldName -cne $old.Name -or $file.OldBytes -ne $old.Length -or
                    $file.OldModified -cne $old.LastWriteTime.ToString('o'))) -or (!$file.OldName -and $old)) { throw 'Prior gameplay inventory changed during staging.' }
            }
            $pair.State='activating';& $save
        }
    }
    if ($pair.State -eq 'activating') {
        $pair.Shutdown=Read-CDPairShutdown
        if ($hasPending -and !$pair.Intent -and !(Test-CDPairShape $pair @(Get-CDPairMoves $pair) $pair.Done (Get-CDPairObserved))) {
            throw 'Current paths disagree with the saved checkpoint; preserve all files.'
        }
        Invoke-CDPairMoves $transport $pair $save {Get-CDPairObserved} ($Reconcile -eq 'Restore')
    }
    if ($pair.State -eq 'complete') {
        Write-CDPairJson $receiptPath $pair
    } elseif ($pair.State -eq 'restored') {
        Write-CDPairJson (Join-Path $recordDir ('server-restored-'+$pair.Id+'.json')) $pair
    } else { throw 'Deployment did not reach a terminal checkpoint.' }
    [IO.File]::Delete($pending)
    Write-Output ("Official gameplay pair "+$pair.State+"; server remains stopped. "+$recordDir)
} finally {
    foreach ($lock in $locks) { $lock.Dispose() }
    if ([IO.Directory]::Exists($work)) { [IO.Directory]::Delete($work,$true) }
}
