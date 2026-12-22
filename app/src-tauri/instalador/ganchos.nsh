!macro NSIS_HOOK_POSTINSTALL
  ReadRegStr $0 HKCU "Software\MeusBuds" "Instalado"
  StrCmp $0 "1" +2 0
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "Meus Buds" '"$INSTDIR\meus-buds.exe" --bandeja'
  WriteRegStr HKCU "Software\MeusBuds" "Instalado" "1"
!macroend

!macro NSIS_HOOK_POSTUNINSTALL
  nsExec::Exec 'powershell -NoProfile -Command "Get-AppxPackage MeusBuds.Integracao | Remove-AppxPackage"'
  Pop $0
  DeleteRegValue HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "Meus Buds"
  DeleteRegKey HKCU "Software\Classes\AppUserModelId\MeusBuds.App"
  DeleteRegKey HKCU "Software\MeusBuds"
!macroend
