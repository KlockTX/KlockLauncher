; KlockLauncher Windows installer script for Inno Setup 6.
; Build with tools/installer/build-installer.ps1 (or iscc with KLOCK_VERSION/KLOCK_EXE set).

#define MyAppName "KlockLauncher"
#define MyAppVersion GetEnv("KLOCK_VERSION")
#define MyAppExe GetEnv("KLOCK_EXE")
#define MyAppPublisher "KlockLauncher Contributors"
#define MyAppUrl "https://github.com/KlockLauncher/KlockLauncher"

[Setup]
AppId={{F5D9F510-9AB3-45E3-B895-C64D1D3C811A}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppUrl}
AppSupportURL={#MyAppUrl}/issues
AppUpdatesURL={#MyAppUrl}/releases
DefaultDirName={localappdata}\Programs\KlockLauncher
DefaultGroupName=KlockLauncher
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\..\HMCL\build\installer
OutputBaseFilename=KlockLauncher-{#MyAppVersion}-setup
SetupIconFile=..\..\HMCL\image\klocklauncher.ico
UninstallDisplayIcon={app}\KlockLauncher.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"
Name: "chinesesimplified"; MessagesFile: "compiler:Languages\ChineseSimplified.isl"

[Tasks]
Name: "desktopicon"; Description: "创建桌面快捷方式"; GroupDescription: "附加任务："; Flags: unchecked

[Files]
Source: "{#MyAppExe}"; DestDir: "{app}"; DestName: "KlockLauncher.exe"; Flags: ignoreversion
Source: "..\..\README.md"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\..\NOTICE"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\..\LICENSE"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\KlockLauncher"; Filename: "{app}\KlockLauncher.exe"
Name: "{autodesktop}\KlockLauncher"; Filename: "{app}\KlockLauncher.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\KlockLauncher.exe"; Description: "启动 KlockLauncher"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
Type: filesandordirs; Name: "{app}"
