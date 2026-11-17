param(
  [string]$Source = "eng-rus-source.tei",
  [string]$Output = "prototype-extension/dictionary.json"
)

$ErrorActionPreference = 'Stop'
$settings = [System.Xml.XmlReaderSettings]::new()
$settings.DtdProcessing = [System.Xml.DtdProcessing]::Ignore
$settings.XmlResolver = $null
$reader = [System.Xml.XmlReader]::Create((Resolve-Path $Source).Path, $settings)
$document = [System.Xml.XmlDocument]::new()
$document.XmlResolver = $null
try { $document.Load($reader) } finally { $reader.Dispose() }
$ns = [System.Xml.XmlNamespaceManager]::new($document.NameTable)
$ns.AddNamespace('t', 'http://www.tei-c.org/ns/1.0')
$words = [System.Collections.Generic.Dictionary[string, System.Collections.Generic.List[string]]]::new([System.StringComparer]::Ordinal)
foreach ($entry in $document.SelectNodes('//t:entry', $ns)) {
  $orth = $entry.SelectSingleNode('./t:form/t:orth', $ns)
  if ($null -eq $orth) { continue }
  $word = $orth.InnerText.Trim().ToLowerInvariant()
  if ($word -notmatch '^[a-z]+$') { continue }
  $quotes = $entry.SelectNodes('.//t:cit[@type="trans"][@xml:lang="ru"]/t:quote', $ns)
  foreach ($quote in $quotes) {
    $translation = $quote.InnerText.Trim()
    if (-not $translation) { continue }
    if (-not $words.ContainsKey($word)) { $words.Add($word, [System.Collections.Generic.List[string]]::new()) }
    if (-not $words[$word].Contains($translation)) { $words[$word].Add($translation) }
  }
}
$json = [System.Text.Json.JsonSerializer]::Serialize($words, [System.Text.Json.JsonSerializerOptions]@{ Encoder = [System.Text.Encodings.Web.JavaScriptEncoder]::UnsafeRelaxedJsonEscaping })
[System.IO.File]::WriteAllText((Join-Path (Get-Location) $Output), $json, [System.Text.UTF8Encoding]::new($false))
Write-Host "Prepared $($words.Count) words in $Output"
