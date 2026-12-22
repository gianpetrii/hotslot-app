//! Lo que depende de Windows: ventana destino, Ctrl+C / Ctrl+V y sonidos.

#[cfg(windows)]
mod imp {
    use windows::core::{w, PWSTR};
    use windows::Win32::Foundation::{CloseHandle, HANDLE, HWND};
    use windows::Win32::Media::Audio::{PlaySoundW, SND_ASYNC, SND_FILENAME, SND_NODEFAULT};
    use windows::Win32::Security::{GetTokenInformation, TokenElevation, TOKEN_ELEVATION, TOKEN_QUERY};
    use windows::Win32::System::Threading::*;
    use windows::Win32::UI::Input::KeyboardAndMouse::*;
    use windows::Win32::UI::WindowsAndMessaging::*;

    fn tecla(vk: VIRTUAL_KEY, arriba: bool) -> INPUT {
        INPUT {
            r#type: INPUT_KEYBOARD,
            Anonymous: INPUT_0 {
                ki: KEYBDINPUT {
                    wVk: vk,
                    wScan: 0,
                    dwFlags: if arriba { KEYEVENTF_KEYUP } else { KEYBD_EVENT_FLAGS(0) },
                    time: 0,
                    dwExtraInfo: 0,
                },
            },
        }
    }

    /// Manda Ctrl+<tecla> soltando antes los modificadores que el usuario todavía tiene apretados.
    fn ctrl_mas(vk: VIRTUAL_KEY) -> bool {
        let mut eventos: Vec<INPUT> = Vec::new();
        unsafe {
            // Alt se suelta antes que Ctrl para que no se active la barra de menú.
            for m in [VK_SHIFT, VK_MENU, VK_LWIN, VK_RWIN, VK_CONTROL] {
                if GetAsyncKeyState(m.0 as i32) < 0 {
                    eventos.push(tecla(m, true));
                }
            }
        }
        eventos.extend([tecla(VK_CONTROL, false), tecla(vk, false), tecla(vk, true), tecla(VK_CONTROL, true)]);
        let enviados = unsafe { SendInput(&eventos, std::mem::size_of::<INPUT>() as i32) };
        enviados as usize == eventos.len()
    }

    pub fn pegar() -> bool {
        ctrl_mas(VK_V)
    }
    pub fn copiar() -> bool {
        ctrl_mas(VK_C)
    }

    pub fn ventana_activa() -> isize {
        unsafe { GetForegroundWindow().0 as isize }
    }

    pub fn es_nuestra(hwnd: isize) -> bool {
        let mut pid = 0u32;
        unsafe { GetWindowThreadProcessId(HWND(hwnd as _), Some(&mut pid)) };
        pid == std::process::id()
    }

    pub fn activar(hwnd: isize) {
        if hwnd != 0 {
            unsafe {
                let _ = SetForegroundWindow(HWND(hwnd as _));
            }
        }
    }

    unsafe fn proceso(hwnd: isize) -> Option<HANDLE> {
        let mut pid = 0u32;
        GetWindowThreadProcessId(HWND(hwnd as _), Some(&mut pid));
        OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, false, pid).ok()
    }

    /// Nombre del programa dueño de la ventana ("chrome", "Code"…).
    pub fn programa(hwnd: isize) -> Option<String> {
        unsafe {
            let p = proceso(hwnd)?;
            let mut b = [0u16; 512];
            let mut n = b.len() as u32;
            let ok = QueryFullProcessImageNameW(p, PROCESS_NAME_WIN32, PWSTR(b.as_mut_ptr()), &mut n).is_ok();
            let _ = CloseHandle(p);
            if !ok {
                return None;
            }
            let ruta = String::from_utf16_lossy(&b[..n as usize]);
            std::path::Path::new(&ruta).file_stem().map(|s| s.to_string_lossy().into_owned())
        }
    }

    /// Windows descarta sin avisar lo que se manda a una ventana de administrador, así que hay que mirarlo antes.
    pub fn elevada(hwnd: isize) -> bool {
        unsafe {
            let Some(p) = proceso(hwnd) else { return false };
            let mut token = HANDLE::default();
            let elevada = if OpenProcessToken(p, TOKEN_QUERY, &mut token).is_ok() {
                let mut info = TOKEN_ELEVATION::default();
                let mut n = 0u32;
                let ok = GetTokenInformation(
                    token,
                    TokenElevation,
                    Some(&mut info as *mut _ as *mut _),
                    std::mem::size_of::<TOKEN_ELEVATION>() as u32,
                    &mut n,
                )
                .is_ok();
                let _ = CloseHandle(token);
                ok && info.TokenIsElevated != 0
            } else {
                // Si no deja ni mirar, es de un nivel más alto.
                true
            };
            let _ = CloseHandle(p);
            elevada
        }
    }

    pub fn sonar(bien: bool) {
        let archivo = if bien {
            w!("C:\\Windows\\Media\\Windows Navigation Start.wav")
        } else {
            w!("C:\\Windows\\Media\\Windows Background.wav")
        };
        unsafe {
            let _ = PlaySoundW(archivo, None, SND_FILENAME | SND_ASYNC | SND_NODEFAULT);
        }
    }

    /// Para el aviso flotante: que aparezca sin sacar el foco.
    pub fn sin_activar(hwnd: isize) {
        unsafe {
            let h = HWND(hwnd as _);
            let actual = GetWindowLongPtrW(h, GWL_EXSTYLE);
            SetWindowLongPtrW(h, GWL_EXSTYLE, actual | (WS_EX_NOACTIVATE.0 as isize) | (WS_EX_TOOLWINDOW.0 as isize));
        }
    }
}

#[cfg(windows)]
pub use imp::*;

#[cfg(not(windows))]
mod imp {
    pub fn pegar() -> bool { false }
    pub fn copiar() -> bool { false }
    pub fn ventana_activa() -> isize { 0 }
    pub fn es_nuestra(_h: isize) -> bool { false }
    pub fn activar(_h: isize) {}
    pub fn programa(_h: isize) -> Option<String> { None }
    pub fn elevada(_h: isize) -> bool { false }
    pub fn sonar(_bien: bool) {}
}
#[cfg(not(windows))]
pub use imp::*;
