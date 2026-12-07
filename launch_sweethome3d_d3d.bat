@echo off
REM Launches Sweet Home 3D using Java 3D Direct3D mode (-Dj3d.rend=d3d)
REM Fixes Windows 11 OpenGL rendering issue where 3D furniture fails to appear.
set JAVA_TOOL_OPTIONS=-Dj3d.rend=d3d
start "" "C:\Program Files (x86)\Sweet Home 3D\SweetHome3D.exe"
