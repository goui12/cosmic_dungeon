# Dry-run by default. Paired releases can be installed from a temporary folder without updating a checkout.
[CmdletBinding(DefaultParameterSetName='Runtime')]
param(
    [Parameter(Mandatory,ParameterSetName='Runtime',Position=0)][string]$Jar,
    [Parameter(Mandatory,ParameterSetName='Runtime',Position=1)][string]$ReleaseReceipt,
    [Parameter(Mandatory,ParameterSetName='Pair')][string]$Tag,
    [Parameter(Mandatory,ParameterSetName='Pair')][string]$CacheRoot,
    [Parameter(ParameterSetName='Pair')][ValidateSet('None','Finish','Restore')][string]$Reconcile,
    [switch]$Apply
)
if ($PSCmdlet.ParameterSetName -eq 'Pair') {
    & "$PSScriptRoot\deploy-official-pair.ps1" @PSBoundParameters
} else {
    & "$PSScriptRoot\deploy-mod.safe.ps1" @PSBoundParameters
}
