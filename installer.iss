; Inno Setup script - builds VoicePak-Setup.exe from dist\VoicePak.exe
; Build: iscc /DAppVersion=1.0.0 installer.iss

#ifndef AppVersion
  #define AppVersion "1.0.0"
#endif

[Setup]
AppId={{6B2E6F0A-3C1D-4E7B-9A55-8D2F4C1B7E90}
AppName=VoicePak
AppVersion={#AppVersion}
AppPublisher=ThecrashO
AppPublisherURL=https://github.com/ThecrashO/voicepak
AppSupportURL=https://github.com/ThecrashO/voicepak/issues
DefaultDirName={localappdata}\Programs\VoicePak
DisableProgramGroupPage=yes
DisableDirPage=yes
PrivilegesRequired=lowest
OutputDir=dist
OutputBaseFilename=VoicePak-Setup
SetupIconFile=icon.ico
UninstallDisplayIcon={app}\VoicePak.exe
CloseApplications=force
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Tasks]
Name: "autostart"; Description: "Start VoicePak when Windows starts"
Name: "desktopicon"; Description: "Create a desktop shortcut"; Flags: unchecked

[InstallDelete]
; From before 1.4, when the app was called Myanmar Flow / Crash Flow.
Type: files; Name: "{app}\MyanmarFlow.exe"
Type: files; Name: "{userprograms}\Myanmar Flow.lnk"
Type: files; Name: "{userdesktop}\Myanmar Flow.lnk"
Type: files; Name: "{localappdata}\Programs\CrashFlow\CrashFlow.exe"
Type: files; Name: "{userprograms}\Crash Flow.lnk"
Type: files; Name: "{userdesktop}\Crash Flow.lnk"

[Files]
Source: "dist\VoicePak.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{userprograms}\VoicePak"; Filename: "{app}\VoicePak.exe"
Name: "{userdesktop}\VoicePak"; Filename: "{app}\VoicePak.exe"; Tasks: desktopicon

[Registry]
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "Myanmar Flow"; Flags: deletevalue
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "Crash Flow"; Flags: deletevalue
; Same value name the app's own "start with Windows" setting uses.
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: string; ValueName: "VoicePak"; \
  ValueData: """{app}\VoicePak.exe"""; Tasks: autostart; Flags: uninsdeletevalue

[Run]
Filename: "{app}\VoicePak.exe"; Description: "Open VoicePak now"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{sys}\taskkill.exe"; Parameters: "/f /im VoicePak.exe"; Flags: runhidden; RunOnceId: "StopApp"

[UninstallDelete]
Type: filesandordirs; Name: "{userappdata}\VoicePak"
Type: filesandordirs; Name: "{userappdata}\CrashFlow"
Type: filesandordirs; Name: "{userappdata}\MyanmarFlow"
