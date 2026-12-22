param([string]$Out)
Add-Type -AssemblyName System.Drawing
Add-Type @"
using System; using System.Runtime.InteropServices;
public class J { [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr dc, uint f);
 [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out R r); [DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
 public struct R { public int L, T, Ri, B; } }
"@
[J]::SetProcessDPIAware() | Out-Null
$p = Get-Process java,javaw -EA SilentlyContinue | ? { $_.MainWindowTitle -match '^(Soberania|Minecraft)' } | select -First 1
if (-not $p) { 'sem janela'; exit 1 }
$r = New-Object J+R; [J]::GetWindowRect($p.MainWindowHandle, [ref]$r) | Out-Null
$b = New-Object System.Drawing.Bitmap ($r.Ri-$r.L), ($r.B-$r.T); $g = [System.Drawing.Graphics]::FromImage($b); $dc = $g.GetHdc()
[J]::PrintWindow($p.MainWindowHandle, $dc, 2) | Out-Null; $g.ReleaseHdc($dc); $b.Save($Out); "$($p.MainWindowTitle) $($b.Width)x$($b.Height)"
