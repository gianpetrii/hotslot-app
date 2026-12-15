//! Pegado y copiado en la app activa (solo Windows). Spike del hito 0.

#[cfg(windows)]
mod imp {
    use windows::Win32::Foundation::HWND;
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

    /// Ventana que tiene el foco ahora (la app destino).
    pub fn ventana_activa() -> isize {
        unsafe { GetForegroundWindow().0 as isize }
    }

    /// Manda Ctrl+<tecla> soltando antes los modificadores que el usuario todavía tiene apretados
    /// (el atajo global es Ctrl+Shift+...). Devuelve false si Windows bloqueó la entrada (ventana elevada).
    pub fn ctrl_mas(vk: VIRTUAL_KEY) -> bool {
        let mut eventos: Vec<INPUT> = Vec::new();
        unsafe {
            for m in [VK_SHIFT, VK_MENU, VK_LWIN, VK_RWIN, VK_CONTROL] {
                if GetAsyncKeyState(m.0 as i32) < 0 {
                    eventos.push(tecla(m, true));
                }
            }
        }
        eventos.push(tecla(VK_CONTROL, false));
        eventos.push(tecla(vk, false));
        eventos.push(tecla(vk, true));
        eventos.push(tecla(VK_CONTROL, true));
        let enviados = unsafe { SendInput(&eventos, std::mem::size_of::<INPUT>() as i32) };
        enviados as usize == eventos.len()
    }

    /// Título de una ventana (para el log).
    pub fn titulo(hwnd: isize) -> String {
        unsafe {
            let mut b = [0u16; 256];
            let n = GetWindowTextW(HWND(hwnd as _), &mut b);
            String::from_utf16_lossy(&b[..n.max(0) as usize])
        }
    }

    pub fn pegar() -> bool { ctrl_mas(VK_V) }
    pub fn copiar() -> bool { ctrl_mas(VK_C) }

    /// Evita que el panel le saque el foco a la app destino al mostrarse.
    pub fn sin_activar(hwnd: isize) {
        unsafe {
            let h = HWND(hwnd as _);
            let actual = GetWindowLongPtrW(h, GWL_EXSTYLE);
            let nuevo = actual | (WS_EX_NOACTIVATE.0 as isize) | (WS_EX_TOOLWINDOW.0 as isize);
            SetWindowLongPtrW(h, GWL_EXSTYLE, nuevo);
        }
    }
}

#[cfg(windows)]
pub use imp::*;

#[cfg(not(windows))]
pub fn ventana_activa() -> isize { 0 }
#[cfg(not(windows))]
pub fn titulo(_hwnd: isize) -> String { String::new() }
#[cfg(not(windows))]
pub fn pegar() -> bool { false }
#[cfg(not(windows))]
pub fn copiar() -> bool { false }
#[cfg(not(windows))]
pub fn sin_activar(_hwnd: isize) {}
