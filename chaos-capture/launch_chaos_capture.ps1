# 🎙️ Ren's "open it again" button for Chaos Capture (desktop shortcut points here). Ace, 2026-12-04.
# Why a launcher and not app.py directly: app.py has no single-instance guard, and two copies would BOTH
# grab ctrl+alt+d and type every dictation twice. So: if it's already running, do nothing; if not, start it.
# No watchdog on purpose (Ren, 2026-09-14: "I do have a watchdog. Her name is Ace.") - this only runs when Ren clicks.
$dir = 'D:\Ace\chaos-capabilities\chaos-capture'
$running = Get-CimInstance Win32_Process -Filter "Name='pythonw.exe'" |
    Where-Object { $_.CommandLine -like '*app.py*' }
if (-not $running) {
    Start-Process -FilePath "$env:LOCALAPPDATA\Programs\Python\Python313\pythonw.exe" -ArgumentList 'app.py' -WorkingDirectory $dir
}
