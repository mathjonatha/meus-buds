!define INICIO "Software\Microsoft\Windows\CurrentVersion\Run"

!macro NSIS_HOOK_POSTINSTALL
  ReadRegStr $0 HKCU "Software\MeusBuds" "Instalado"
  ReadRegStr $1 HKCU "Software\MeusBuds" "Inicio"
  ${If} $1 == "ligado"
  ${OrIf} $0 != "1"
    ${If} $1 != "desligado"
      WriteRegStr HKCU "${INICIO}" "Meus Buds" '"$INSTDIR\meus-buds.exe" --bandeja'
    ${EndIf}
  ${EndIf}
  DeleteRegValue HKCU "Software\MeusBuds" "Inicio"
  WriteRegStr HKCU "Software\MeusBuds" "Instalado" "1"
  WriteRegStr HKCU "${UNINSTKEY}" "UninstallString" '"$INSTDIR\meus-buds.exe" --desinstalar'
  WriteRegStr HKCU "${UNINSTKEY}" "QuietUninstallString" '"$INSTDIR\uninstall.exe" /S'
!macroend

!macro NSIS_HOOK_PREUNINSTALL
  ReadRegStr $0 HKCU "${INICIO}" "Meus Buds"
  ${If} $0 == ""
    WriteRegStr HKCU "Software\MeusBuds" "Inicio" "desligado"
  ${Else}
    WriteRegStr HKCU "Software\MeusBuds" "Inicio" "ligado"
  ${EndIf}
!macroend

!macro NSIS_HOOK_POSTUNINSTALL
  ${If} $EXEDIR != $INSTDIR
  ${AndIf} $UpdateMode <> 1
    ClearErrors
    ${GetOptions} $InstallerArgs "/SEMPACOTE" $0
    ${If} ${Errors}
      nsExec::Exec 'powershell -NoProfile -Command "Get-AppxPackage MeusBuds.Integracao | Remove-AppxPackage"'
      Pop $0
    ${EndIf}
    DeleteRegValue HKCU "${INICIO}" "Meus Buds"
    DeleteRegKey HKCU "Software\Classes\AppUserModelId\MeusBuds.App"
    DeleteRegKey HKCU "Software\Classes\meusbuds"
    DeleteRegKey HKCU "Software\MeusBuds"
  ${EndIf}
!macroend
