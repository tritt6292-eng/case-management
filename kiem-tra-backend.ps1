# kiem-tra-backend.ps1
# Kiem tra tu dong cac thay doi backend: V5, ghi chu xu ly, tai lieu, API tra cuu, phan quyen, nhat ky.
# Chay tai thu muc co docker-compose.yml, khi he thong dang chay (docker compose up -d):
#   powershell -ExecutionPolicy Bypass -File .\kiem-tra-backend.ps1
# Luu y: script them 1 ghi chu va 1 tai lieu thu vao CSDL dev (du lieu thu, khong anh huong gi).

$base = 'http://localhost:8080'
$pass = 0
$fail = 0

function Check([string]$name, [bool]$ok, [string]$detail = '') {
    if ($ok) { Write-Host "[DAT] $name" -ForegroundColor Green; $script:pass++ }
    else { Write-Host "[LOI] $name  $detail" -ForegroundColor Red; $script:fail++ }
}

function Sql([string]$q) {
    return (((docker exec casevault-db psql -U casevault -d casevault -tA -c $q) -join '')).Trim()
}

function Tok {
    $l = Get-Content cj.txt -ErrorAction SilentlyContinue | Select-String 'XSRF-TOKEN' | Select-Object -Last 1
    if ($l) { return ($l.Line -split '\s+')[-1] } else { return '' }
}

function Api([string]$method, [string]$path, [string]$json = '', [string]$file = '') {
    $a = @('-s', '-m', '60', '-b', 'cj.txt', '-c', 'cj.txt', '-X', $method, '-H', ('X-XSRF-TOKEN: ' + (Tok)), '-w', "`n%{http_code}")
    if ($json -ne '') {
        [IO.File]::WriteAllText("$PWD\tmp.json", $json)
        $a += @('-H', 'Content-Type: application/json', '-d', '@tmp.json')
    }
    if ($file -ne '') { $a += @('-F', ('files=@' + $file)) }
    $a += ($base + $path)
    $out = @(& curl.exe @a)
    $code = 0
    if ($out.Count -gt 0) { $code = [int]($out[$out.Count - 1]) }
    $body = ''
    if ($out.Count -gt 1) { $body = ($out[0..($out.Count - 2)] -join "`n") }
    return [pscustomobject]@{ Code = $code; Body = $body }
}

Write-Host ''
Write-Host '=== 1. Co so du lieu ===' -ForegroundColor Cyan
Check 'Flyway da ap dung migration V5 thanh cong' ((Sql "SELECT success FROM flyway_schema_history WHERE version = '5'") -eq 't')
Check '3 quyen moi co trong bang permissions' ((Sql "SELECT count(*) FROM permissions WHERE code IN ('ATTACHMENT_UPLOAD','ATTACHMENT_DOWNLOAD','CASE_NOTE')") -eq '3')
Check 'Bang attachments ton tai' ((Sql "SELECT count(*) FROM information_schema.tables WHERE table_name = 'attachments'") -eq '1')

Write-Host ''
Write-Host '=== 2. Dang nhap (quan ly) ===' -ForegroundColor Cyan
Remove-Item cj.txt -ErrorAction SilentlyContinue
curl.exe -s -m 30 -c cj.txt -o NUL ($base + '/api/auth/me')
Check 'Backend tra loi o cong 8080 (nhan duoc cookie CSRF)' ((Tok) -ne '') 'backend chua chay hoac chua khoi dong xong'
$r = Api 'POST' '/api/auth/login' '{"email":"quanly@casevault.vn","password":"CaseVault2026!"}'
Check 'Dang nhap quanly@casevault.vn' ($r.Code -eq 200) "ma tra ve $($r.Code)"

Write-Host ''
Write-Host '=== 3. Ghi chu xu ly va API tra cuu ===' -ForegroundColor Cyan
$r = Api 'POST' '/api/cases/1/notes' '{"content":"Ghi chu kiem tra tu dong"}'
Check 'POST /api/cases/1/notes -> 201, MSG-S04' (($r.Code -eq 201) -and ($r.Body -match 'MSG-S04')) "ma tra ve $($r.Code)"
$r = Api 'POST' '/api/cases/1/notes' '{"content":"   "}'
Check 'Ghi chu rong bi tu choi (400, MSG-E10)' (($r.Code -eq 400) -and ($r.Body -match 'MSG-E10')) "ma tra ve $($r.Code)"
$r = Api 'GET' '/api/cases/1/transitions'
Check 'GET /api/cases/1/transitions -> 200, co toStatusId' (($r.Code -eq 200) -and ($r.Body -match 'toStatusId')) "ma tra ve $($r.Code)"
$r = Api 'GET' '/api/cases/assignees'
$n = 0
try { $n = @($r.Body | ConvertFrom-Json).Count } catch { }
Check 'GET /api/cases/assignees -> 200, co tu 2 tai khoan' (($r.Code -eq 200) -and ($n -ge 2)) "ma tra ve $($r.Code)"

Write-Host ''
Write-Host '=== 4. Tai lieu ===' -ForegroundColor Cyan
[IO.File]::WriteAllText("$PWD\kt-bienban.pdf", "%PDF-1.4`nnoi dung thu kiem tra`n%%EOF")
[IO.File]::WriteAllText("$PWD\kt-gia.pdf", 'MZ day la tep exe doi ten thanh pdf')
$r = Api 'POST' '/api/cases/1/attachments' '' "$PWD\kt-bienban.pdf"
Check 'Tai tep PDF hop le len -> 201, MSG-S03' (($r.Code -eq 201) -and ($r.Body -match 'MSG-S03')) "ma tra ve $($r.Code)"
$up = $null
try { $up = $r.Body | ConvertFrom-Json } catch { }
$id = 0
if ($up -and $up.items) { $id = $up.items[0].id }
Check 'Ma bam SHA-256 co 64 ky tu' ([bool]($up -and $up.items -and ($up.items[0].fileHash.Length -eq 64)))
$r = Api 'POST' '/api/cases/1/attachments' '' "$PWD\kt-gia.pdf"
Check 'Tep exe doi ten .pdf bi tu choi (415, MSG-E08)' (($r.Code -eq 415) -and ($r.Body -match 'MSG-E08')) "ma tra ve $($r.Code)"
$r = Api 'GET' '/api/cases/1/attachments'
Check 'Danh sach tai lieu co tep vua tai' (($r.Code -eq 200) -and ($r.Body -match 'kt-bienban.pdf')) "ma tra ve $($r.Code)"
$h = & curl.exe -s -m 60 -b cj.txt -D hdr.txt -o tai-ve.pdf -w '%{http_code}' ($base + "/api/attachments/$id/download")
Check 'Tai xuong tai lieu -> 200' ($h -eq '200') "ma tra ve $h"
Check 'Header X-File-Integrity: OK (ma bam khop)' ((Get-Content hdr.txt -Raw -ErrorAction SilentlyContinue) -match 'X-File-Integrity: OK')
$same = $false
if ((Test-Path tai-ve.pdf) -and (Test-Path kt-bienban.pdf)) { $same = ((Get-FileHash tai-ve.pdf).Hash -eq (Get-FileHash kt-bienban.pdf).Hash) }
Check 'Tep tai ve giong het tep goc (SHA-256)' $same

Write-Host ''
Write-Host '=== 5. Phan quyen: nguoi xem (chi doc) ===' -ForegroundColor Cyan
Api 'POST' '/api/auth/logout' | Out-Null
Api 'GET' '/api/auth/me' | Out-Null
$r = Api 'POST' '/api/auth/login' '{"email":"xem@casevault.vn","password":"CaseVault2026!"}'
Check 'Dang nhap xem@casevault.vn' ($r.Code -eq 200) "ma tra ve $($r.Code)"
$r = Api 'POST' '/api/cases/1/attachments' '' "$PWD\kt-bienban.pdf"
Check 'Nguoi xem khong tai len duoc (403, MSG-E04)' (($r.Code -eq 403) -and ($r.Body -match 'MSG-E04')) "ma tra ve $($r.Code)"
$r = Api 'POST' '/api/cases/1/notes' '{"content":"khong duoc phep"}'
Check 'Nguoi xem khong them ghi chu duoc (403)' ($r.Code -eq 403) "ma tra ve $($r.Code)"
$r = Api 'GET' "/api/attachments/$id/download"
Check 'Nguoi xem khong tai xuong duoc (403)' ($r.Code -eq 403) "ma tra ve $($r.Code)"
$r = Api 'GET' '/api/cases/1/attachments'
Check 'Nguoi xem van xem duoc danh sach tai lieu (200)' ($r.Code -eq 200) "ma tra ve $($r.Code)"

Write-Host ''
Write-Host '=== 6. Du lieu da ghi dung cho ===' -ForegroundColor Cyan
Check 'attachments: co ban ghi cua tep hop le' ([int](Sql "SELECT count(*) FROM attachments WHERE original_name LIKE 'kt-bienban%'") -ge 1)
Check 'attachments: tep gia (exe) KHONG duoc luu' ((Sql "SELECT count(*) FROM attachments WHERE original_name LIKE 'kt-gia%'") -eq '0')
Check 'attachments: ma bam 64 ky tu hex' ((Sql "SELECT count(*) FROM attachments WHERE file_hash !~ '^[0-9a-f]{64}$'") -eq '0')
Check 'processing_history: co dong ADD_NOTE' ([int](Sql "SELECT count(*) FROM processing_history WHERE action = 'ADD_NOTE'") -ge 1)
Check 'processing_history: co dong UPLOAD_ATTACHMENT' ([int](Sql "SELECT count(*) FROM processing_history WHERE action = 'UPLOAD_ATTACHMENT'") -ge 1)
foreach ($act in @('UPLOAD_ATTACHMENT', 'DOWNLOAD_ATTACHMENT', 'VIEW_ATTACHMENTS', 'ADD_NOTE')) {
    Check "audit_logs: $act ghi nhan SUCCESS" ([int](Sql "SELECT count(*) FROM audit_logs WHERE action = '$act' AND result = 'SUCCESS'") -ge 1)
}
Check 'audit_logs: thao tac bi tu choi cua nguoi xem duoc ghi (DENIED)' ([int](Sql "SELECT count(*) FROM audit_logs WHERE action IN ('UPLOAD_ATTACHMENT','DOWNLOAD_ATTACHMENT','ADD_NOTE') AND result = 'DENIED'") -ge 1)
$files = 0
try { $files = @(docker exec casevault-backend ls /data/attachments 2>$null).Count } catch { }
Check 'Kho tep /data/attachments (volume) co tep' ($files -ge 1) 'chua them volume casevault-files vao docker-compose.yml?'

Remove-Item cj.txt, tmp.json, hdr.txt, tai-ve.pdf, kt-bienban.pdf, kt-gia.pdf -Force -ErrorAction SilentlyContinue
Write-Host ''
if ($fail -eq 0) { Write-Host ("KET QUA: $pass dat, $fail loi. Cac thay doi backend da chay dung.") -ForegroundColor Green }
else { Write-Host ("KET QUA: $pass dat, $fail loi. Gui cac dong [LOI] cho nguoi ho tro.") -ForegroundColor Yellow }
