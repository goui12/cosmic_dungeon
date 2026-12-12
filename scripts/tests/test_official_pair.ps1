$ErrorActionPreference='Stop'
Set-StrictMode -Version Latest
. "$PSScriptRoot\..\deploy-pair-core.ps1"
$checks=0
function Check([bool]$ok,[string]$what) { if (!$ok) { throw $what }; $script:checks++ }
function Reject([scriptblock]$run) { $failed=$false;try { & $run } catch {$failed=$true};Check $failed 'Expected operation to stop' }
function Fixture([int]$fail,[bool]$lost,[bool]$first) {
    $files=@{}
    $assets=@(foreach ($role in @('main','minimap')) {
        $old=$null
        if ($role -ceq 'main' -or !$first) { $old=[pscustomobject]@{Name="old-$role.jar";Length=7;LastWriteTime=[datetime]::UtcNow} }
        $asset=[pscustomobject]@{Name="new-$role.jar";Bytes=9;SHA256=('a'*64);AssetId=99}
        $entry=New-CDPairFile $role $asset $old '/sandbox' ('a'*32)
        $files[$entry.Stage]=9
        if ($old) { $files[$entry.OldPath]=7 }
        $entry
    })
    $t=[pscustomobject]@{Disk=$files;Fail=$fail;Lost=$lost;Calls=0}
    $t | Add-Member ScriptMethod MoveFile {
        param($from,$to)
        $this.Calls++
        if (!$this.Lost -and $this.Calls -eq $this.Fail) { throw 'Move failed before execution' }
        if (!$this.Disk.ContainsKey($from) -or $this.Disk.ContainsKey($to)) { throw 'Invalid move attempted' }
        $this.Disk[$to]=$this.Disk[$from];$this.Disk.Remove($from)
        if ($this.Lost -and $this.Calls -eq $this.Fail) { throw 'Acknowledgement lost after execution' }
    }
    [pscustomobject]@{Transport=$t;Pair=[pscustomobject]@{Files=$assets;State='activating';Done=0;Intent=$null;CompletedUtc=''}}
}
foreach($first in @($false,$true)) {
    $count=if($first){3}else{4}
    foreach ($step in 1..$count) {
        foreach ($lost in @($false,$true)) {
            foreach ($restore in @($false,$true)) {
                $f=Fixture $step $lost $first;$pair=$f.Pair;$t=$f.Transport
                $save={}; $read={return $t.Disk}
                Reject { Invoke-CDPairMoves $t $pair $save $read $false }
                Check ($null -ne $pair.Intent -and $t.Calls -eq $step) 'Intent retained and no blind retry'
                $t.Fail=0;Invoke-CDPairMoves $t $pair $save $read $restore
                Check ($pair.State -ceq $(if($restore){'restored'}else{'complete'})) 'Terminal state recorded'
                foreach($file in $pair.Files) {
                    Check ($t.Disk.ContainsKey($file.Target) -ne $restore) 'Correct active pair'
                    Check ($t.Disk.ContainsKey($file.Stage) -eq $restore) 'Stage accounted for'
                    if ($file.OldName) {
                        Check ($t.Disk.ContainsKey($file.OldPath) -eq $restore) 'Original preserved and restored'
                        Check ($t.Disk.ContainsKey($file.Backup) -ne $restore) 'Backup retained until completion'
                    }
                }
            }
        }
    }
}
$f=Fixture 1 $true $false;$t=$f.Transport;$pair=$f.Pair
Reject {Invoke-CDPairMoves $t $pair {} {return $t.Disk} $false}
$t.Disk[$pair.Files[0].OldPath]=7
$attempts=$t.Calls
Reject {Invoke-CDPairMoves $t $pair {} {return $t.Disk} $true}
Check ($t.Calls -eq $attempts) 'Ambiguous paths never cause another rename'
Check ($null -eq (Get-CDPairInstalled @() 'minimap')) 'First map installation'
Reject {Get-CDPairInstalled @() 'main'}
$bad=@([pscustomobject]@{Name='CosmicDungeonMinimap-test.jar';IsFile=$true})
Reject {Get-CDPairInstalled $bad 'minimap'}
$tmp=Join-Path ([IO.Path]::GetTempPath()) (([guid]::NewGuid().ToString())+'.json')
try {
    Write-CDPairJson $tmp @{State='first'}
    Write-CDPairJson $tmp @{State='second'}
    Check ((Get-Content -LiteralPath $tmp -Raw | ConvertFrom-Json).State -ceq 'second') 'Atomic journal replacement'
} finally {if(Test-Path -LiteralPath $tmp){[IO.File]::Delete($tmp)}}
Write-Output "$checks paired-deployment checks passed"

# Exercise the full entry with isolated release files and an in-memory official transport.
$base=Join-Path ([IO.Path]::GetTempPath()) ('pairmock-'+[guid]::NewGuid().ToString('N'))
$scripts=Join-Path $base 'scripts'
$cache=Join-Path $base 'CosmicDungeon_AI'
[void][IO.Directory]::CreateDirectory($scripts)
[void][IO.Directory]::CreateDirectory((Join-Path $cache 'BatchRunner'))
$oldLocalAppData = $env:LOCALAPPDATA
try {
    if (!$oldLocalAppData) { $env:LOCALAPPDATA = $base }
    foreach ($name in @('deploy-mod.ps1','deploy-official-pair.ps1','deploy-pair-core.ps1','cd-common.ps1','deploy-server-core.ps1')) {
        Copy-Item -LiteralPath (Join-Path (Split-Path $PSScriptRoot -Parent) $name) -Destination $scripts
    }
    @'
function Get-CDOfficialTarget { [pscustomobject]@{Name='official';HostName='test';UserName='user';RemoteRoot='/srv';Pin='pin';Site='site';ExpectedServerPort=25565} }
function Get-CDOfficialTransport { return $global:MockTransport }
function Get-CDOfficialDirectory($Transport,$Path) {
    $Transport.Disk.GetEnumerator() | Where-Object { (Split-Path $_.Key -Parent).Replace('\','/') -ceq $Path } | ForEach-Object {
        [pscustomobject]@{Name=(Split-Path $_.Key -Leaf);Length=[long]$_.Value;IsDirectory=($_.Value -eq -1);IsFile=($_.Value -ge 0);LastWriteTime=[datetime]'2026-01-01Z'}
    }
}
function Receive-CDOfficialFile($Transport,$Remote,$Local,$Limit){
    $v=if($Remote.EndsWith('.log')){'[Server thread/INFO]: Stopping the server'}else{"server-port=25565`nonline-mode=true"}
    [IO.File]::WriteAllText($Local,$v)
    [pscustomobject]@{LastWriteTime=[datetime]'2026-01-01Z'}
}
function Send-CDOfficialStage($Transport,$Source,$Destination,$Bytes){ $Transport.Disk[$Destination]=$Bytes }
'@ | Set-Content (Join-Path $scripts 'official-server-session.ps1')
    $global:MockTransport=[pscustomobject]@{Disk=@{'/srv/mods'=-1;'/srv/.cosmic-ai-staging'=-1;'/srv/.cosmic-ai-backups'=-1;'/srv/mods/cosmicdungeon-1.8.17-beta.1.jar'=4}}
    $global:MockTransport | Add-Member ScriptMethod MoveFile {param($a,$b);if(!$this.Disk.ContainsKey($a) -or $this.Disk.ContainsKey($b)){throw "bad rename $a $b"};$this.Disk[$b]=$this.Disk[$a];$this.Disk.Remove($a)}
    $version='1.8.18-beta.1';$tagName='v'+$version;$sha='a'*40;$hash='b'*64
    $receiptJson=@{version=$version;commit=$sha;main_project=1326805;status='submitted';files=@{main=@{file_id=2};loading_companion=@{file_id=3}};sha256=@{main=$hash;minimap=$hash}} | ConvertTo-Json -Depth 8
    $size=[Text.Encoding]::UTF8.GetByteCount($receiptJson)
    $global:FixtureRelease=@{draft=$false;tag_name=$tagName;assets=@(@{name='curseforge-receipt.json';id=1;size=$size;state='uploaded'},@{name="cosmicdungeon-$version.jar";id=2;size=5;digest='sha256:'+$hash;state='uploaded'},@{name="CosmicDungeonMinimap-$version.jar";id=3;size=5;digest='sha256:'+$hash;state='uploaded'})}
    $global:ReceiptText=$receiptJson
    function global:gh {
        $global:LASTEXITCODE=0
        if ($args[0] -eq 'api') {
            if ($args[-1] -match '/commits/') {return '{"sha":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}'}
            return ($global:FixtureRelease | ConvertTo-Json -Depth 9)
        }
        $name=$args[[array]::IndexOf($args,'--pattern')+1];$dest=Join-Path $args[[array]::IndexOf($args,'--dir')+1] $name
        if ($name -ceq 'curseforge-receipt.json') {[IO.File]::WriteAllText($dest,$global:ReceiptText,[Text.UTF8Encoding]::new($false))}
        else { [IO.File]::WriteAllBytes($dest,[byte[]](1,2,3,4,5)) }
    }
    $script=Join-Path $scripts 'deploy-mod.ps1'
    'param([string]$Jar,[string]$ReleaseReceipt,[switch]$Apply); return "$Jar/$ReleaseReceipt/$Apply"' |
        Set-Content (Join-Path $scripts 'deploy-mod.safe.ps1')
    Check ((& $script -Jar 'core.jar' -ReleaseReceipt 'receipt.json' -Apply) -ceq 'core.jar/receipt.json/True') 'Legacy named runtime arguments are forwarded'
    Check ((& $script 'core.jar' 'receipt.json') -ceq 'core.jar/receipt.json/False') 'Legacy positional dry run still works'
    Reject { & $script -Tag $tagName -CacheRoot $cache -Jar 'other.jar' }
    Reject { & $script -Tag $tagName -CacheRoot $cache -Reconcile Finish }
    $null=& $script -Tag $tagName -CacheRoot $cache
    $out=& $script -Tag $tagName -CacheRoot $cache -Apply
    if ($out -notmatch 'complete' -or $global:MockTransport.Disk["/srv/mods/CosmicDungeonMinimap-$version.jar"] -ne 5) {throw 'Full apply failed'}
    if ((& $script -Tag $tagName -CacheRoot $cache -Apply) -notmatch 'Previously completed') {throw 'Idempotence failed'}
    'Full entry point dry run, apply and existing receipt passed with isolated transport and GitHub fixtures.'
} finally {
    $env:LOCALAPPDATA = $oldLocalAppData
    Remove-Item -LiteralPath $base -Recurse -Force
}
