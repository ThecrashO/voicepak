; Inno Setup script - builds "Myanmar Flow Setup.exe" from "dist\Myanmar Flow.exe"
; Build: iscc /DAppVersion=1.0.0 installer.iss

#ifndef AppVersion
  #define AppVersion "1.0.0"
#endif

[Setup]
AppId={{6B2E6F0A-3C1D-4E7B-9A55-8D2F4C1B7E90}
AppName=Myanmar Flow
AppVersion={#AppVersion}
AppPublisher=ThecrashO
AppPublisherURL=https://github.com/ThecrashO/myanmar-flow
AppSupportURL=https://github.com/ThecrashO/myanmar-flow/issues
DefaultDirName={localappdata}\Programs\Myanmar Flow
DisableProgramGroupPage=yes
DisableDirPage=yes
PrivilegesRequired=lowest
OutputDir=dist
OutputBaseFilename=Myanmar Flow Setup
SetupIconFile=icon.ico
UninstallDisplayIcon={app}\Myanmar Flow.exe
CloseApplications=force
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Tasks]
Name: "autostart"; Description: "Start Myanmar Flow when Windows starts"
Name: "desktopicon"; Description: "Create a desktop shortcut"; Flags: unchecked

[InstallDelete]
; Clean up the exe and shortcuts from the previous names.
Type: files; Name: "{app}\CrashFlow.exe"
Type: files; Name: "{app}\MyanmarFlow.exe"
Type: files; Name: "{userprograms}\Crash Flow.lnk"
Type: files; Name: "{userdesktop}\Crash Flow.lnk"

[Files]
Source: "dist\Myanmar Flow.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{userprograms}\Myanmar Flow"; Filename: "{app}\Myanmar Flow.exe"
Name: "{userdesktop}\Myanmar Flow"; Filename: "{app}\Myanmar Flow.exe"; Tasks: desktopicon

[Registry]
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "Crash Flow"; Flags: deletevalue
; Same value name the app's own "start with Windows" setting uses.
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: string; ValueName: "Myanmar Flow"; \
  ValueData: """{app}\Myanmar Flow.exe"""; Tasks: autostart; Flags: uninsdeletevalue

[Run]
Filename: "{app}\Myanmar Flow.exe"; Description: "Open Myanmar Flow now"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{sys}\taskkill.exe"; Parameters: "/f /im MyanmarFlow.exe"; Flags: runhidden; RunOnceId: "StopOldApp"
Filename: "{sys}\taskkill.exe"; Parameters: "/f /im ""Myanmar Flow.exe"""; Flags: runhidden; RunOnceId: "StopApp"

[UninstallDelete]
Type: filesandordirs; Name: "{userappdata}\MyanmarFlow"
